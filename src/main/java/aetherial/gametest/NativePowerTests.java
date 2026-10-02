package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeBacklashDice;
import aetherial.enchant.NativePowers;
import aetherial.integrity.AeIntegrity;
import aetherial.registry.AeDataComponents;

/**
 * Section 9's four powers, in a running world.
 *
 * <p>These answer two questions no unit test can. First, <b>do the enchantments exist at all</b> — they ship
 * as generated datapack JSON, and a definition the game refuses to load is a mod whose whole second half
 * quietly does nothing. Every case here looks one up by key, so a broken definition fails them all. Second,
 * <b>does the handler fire</b>: it hangs off two events chosen for what is known at each, and picking the
 * wrong one is not a compile error.
 *
 * <p><b>The blow is dealt directly rather than through {@code Player.attack}.</b> What is under test is what
 * the mod does once damage has landed, and going through the full swing would drag in attack cooldown,
 * sweeping and criticals — three sources of variance in a test about none of them. The damage still travels
 * the real path: a real damage source, real armour and effect reduction, and the same
 * {@code LivingDamageEvent} the handler listens to.
 *
 * <p>The game-test server holds backlash dice at NEVER for ordinary power cases. Focused Stasis cases switch
 * to ALWAYS and restore the previous hold so ready saves and cooldown safety can be checked deterministically.
 */
public final class NativePowerTests {
    /** Comfortably more than any weapon here deals, so the arithmetic is easy to read in a failure message. */
    private static final float BLOW = 6.0F;

    /** Enough pool for one Stasis save and not two, which is what the cooldown case needs. */
    private static final int POOL = NativePowers.STASIS_INTEGRITY_COST * 2;

    private NativePowerTests() {}

    /** Files every case. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "siphon_heals_the_wielder", NativePowerTests::siphonHeals);
        AeGameTest.register(event, "echo_adds_a_second_smaller_blow", NativePowerTests::echoRepeats);
        AeGameTest.register(event, "arcing_reaches_a_neighbour", NativePowerTests::arcingChains);
        AeGameTest.register(event, "stasis_saves_from_a_fatal_hit", NativePowerTests::stasisSaves);
        AeGameTest.register(event, "stasis_will_not_save_twice_inside_its_cooldown", NativePowerTests::stasisWaits);
        AeGameTest.register(event, "stasis_ready_save_survives_own_forced_backlash",
            NativePowerTests::stasisReadyEvenWhenDiceFire);
        AeGameTest.register(event, "stasis_insufficient_pool_does_not_spend_partial_cost",
            NativePowerTests::stasisInsufficientPool);
        AeGameTest.register(event, "stasis_cooldown_backlash_amplifies_only_safe_hits_once",
            NativePowerTests::stasisCooldownBacklash);
    }

    private static void siphonHeals(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = wielder(helper, AeEnchantments.SIPHON);
        // Hurt first: heal() on a player at full health does nothing, and a test that could not tell those
        // apart would pass with the enchantment removed.
        player.setHealth(10.0F);
        Zombie victim = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 1, 0));

        float before = player.getHealth();
        hit(level, victim, player, BLOW);

        if (player.getHealth() <= before) {
            helper.fail(Component.literal("Siphon healed nothing: still on " + player.getHealth()));
        }
        helper.succeed();
    }

    private static void echoRepeats(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player plain = wielder(helper, null);
        Player echoing = wielder(helper, AeEnchantments.ECHO);

        float plainDealt = dealtTo(helper, level, plain);
        float echoedDealt = dealtTo(helper, level, echoing);

        // Measured against an unenchanted swing rather than against a number, so the case survives the blow
        // being retuned and still says the only thing that matters: the echo landed on top.
        if (echoedDealt <= plainDealt) {
            helper.fail(Component.literal(
                "Echo added nothing: " + echoedDealt + " lost, same as the plain " + plainDealt));
        }
        helper.succeed();
    }

    private static void arcingChains(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = wielder(helper, AeEnchantments.ARCING);

        Zombie struck = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 1, 0));
        Zombie neighbour = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(1, 1, 0));

        float before = neighbour.getHealth();
        hit(level, struck, player, BLOW);

        if (neighbour.getHealth() >= before) {
            helper.fail(Component.literal("the arc did not reach the neighbour, still on " + before));
        }
        helper.succeed();
    }

    private static void stasisSaves(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack plate = stasisArmour(helper);
        player.setItemSlot(EquipmentSlot.CHEST, plate);
        player.setHealth(4.0F);

        player.hurtServer(level, level.damageSources().magic(), 100.0F);

        if (!player.isAlive() || player.getHealth() <= 0.0F) {
            helper.fail(Component.literal("Stasis did not stop a fatal hit"));
        }
        if (AeIntegrity.on(plate).orElseThrow().current() >= POOL) {
            helper.fail(Component.literal("Stasis saved for free — the pool is untouched"));
        }
        if (!plate.has(AeDataComponents.STASIS_READY_AT.get())) {
            helper.fail(Component.literal("Stasis saved without starting its cooldown"));
        }
        helper.succeed();
    }

    private static void stasisWaits(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack plate = stasisArmour(helper);
        player.setItemSlot(EquipmentSlot.CHEST, plate);
        player.setHealth(4.0F);

        player.hurtServer(level, level.damageSources().magic(), 100.0F);
        if (!player.isAlive()) {
            helper.fail(Component.literal("the first hit was not survived, so the second proves nothing"));
        }

        // The pool still has a second save in it, so anything that stops this one is the cooldown and only
        // the cooldown. That is the half of the price the user asked for on top of the integrity.
        player.setHealth(4.0F);
        player.invulnerableTime = 0;
        player.hurtServer(level, level.damageSources().magic(), 100.0F);

        if (player.getHealth() > 0.0F) {
            helper.fail(Component.literal("Stasis saved twice in a row, so the cooldown does nothing"));
        }
        helper.succeed();
    }

    private static void stasisReadyEvenWhenDiceFire(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack plate = stasisArmour(helper);
        player.setItemSlot(EquipmentSlot.CHEST, plate);
        player.setHealth(4.0F);
        var previous = AeBacklashDice.heldRolls();
        AeBacklashDice.hold(AeBacklashDice.ALWAYS);
        try {
            player.hurtServer(level, level.damageSources().magic(), 100.0F);
            if (!player.isAlive() || player.getHealth() <= 0.0F
                    || !plate.has(AeDataComponents.STASIS_READY_AT.get())) {
                helper.fail(Component.literal("ready funded Stasis was stopped by its own backlash"));
            }
        } finally {
            AeBacklashDice.hold(previous);
        }
        helper.succeed();
    }

    private static void stasisInsufficientPool(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack plate = stasisArmour(helper);
        AeIntegrity.spend(plate, POOL - NativePowers.STASIS_INTEGRITY_COST + 1);
        player.setItemSlot(EquipmentSlot.CHEST, plate);
        player.setHealth(4.0F);
        player.hurtServer(level, level.damageSources().magic(), 100.0F);
        if (AeIntegrity.on(plate).orElseThrow().current() != NativePowers.STASIS_INTEGRITY_COST - 1
                || plate.has(AeDataComponents.STASIS_READY_AT.get())) {
            helper.fail(Component.literal("unfunded Stasis consumed a partial save cost or started cooldown"));
        }
        helper.succeed();
    }

    private static void stasisCooldownBacklash(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player control = helper.makeMockPlayer(GameType.SURVIVAL);
        control.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        float controlBefore = control.getHealth();
        control.hurtServer(level, level.damageSources().magic(), 4.0F);
        float ordinaryLoss = controlBefore - control.getHealth();
        if (ordinaryLoss <= 0.0F) {
            helper.fail(Component.literal("control hit dealt no damage"));
        }

        var previous = AeBacklashDice.heldRolls();
        AeBacklashDice.hold(AeBacklashDice.ALWAYS);
        try {
            Player safe = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack safePlate = stasisArmour(helper);
            safePlate.set(AeDataComponents.STASIS_READY_AT.get(), level.getGameTime() + 1000);
            safe.setItemSlot(EquipmentSlot.CHEST, safePlate);
            float safeBefore = safe.getHealth();
            safe.hurtServer(level, level.damageSources().magic(), 4.0F);
            float amplifiedLoss = safeBefore - safe.getHealth();
            if (Math.abs(amplifiedLoss - ordinaryLoss * 1.5F) > 0.1F
                    || AeIntegrity.on(safePlate).orElseThrow().current() >= POOL) {
                helper.fail(Component.literal("cooldown Stasis failed to amplify one mitigated hit and drain"));
            }

            Player unsafe = helper.makeMockPlayer(GameType.SURVIVAL);
            ItemStack unsafePlate = stasisArmour(helper);
            unsafePlate.set(AeDataComponents.STASIS_READY_AT.get(), level.getGameTime() + 1000);
            unsafe.setItemSlot(EquipmentSlot.CHEST, unsafePlate);
            unsafe.setHealth(ordinaryLoss * 1.25F);
            float unsafeBefore = unsafe.getHealth();
            unsafe.hurtServer(level, level.damageSources().magic(), 4.0F);
            if (!unsafe.isAlive() || Math.abs((unsafeBefore - unsafe.getHealth()) - ordinaryLoss) > 0.1F
                    || AeIntegrity.on(unsafePlate).orElseThrow().current() != POOL) {
                helper.fail(Component.literal("unsafe Stasis amplification fired or spent integrity"));
            }
        } finally {
            AeBacklashDice.hold(previous);
        }
        helper.succeed();
    }

    /** A mock player holding a sword, optionally carrying one of ours at level one. */
    private static Player wielder(GameTestHelper helper, ResourceKey<Enchantment> power) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
        if (power != null) {
            sword.enchant(holder(helper, power), 1);
        }
        player.setItemSlot(EquipmentSlot.MAINHAND, sword);
        return player;
    }

    /** A chestplate with Stasis and a pool to pay with. */
    private static ItemStack stasisArmour(GameTestHelper helper) {
        ItemStack plate = new ItemStack(Items.NETHERITE_CHESTPLATE);
        plate.enchant(holder(helper, AeEnchantments.STASIS), 1);
        AeIntegrity.ensurePool(plate, POOL);
        return plate;
    }

    /** How much health one blow from this player costs a fresh zombie, powers included. */
    private static float dealtTo(GameTestHelper helper, ServerLevel level, Player player) {
        Zombie victim = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 1, 0));
        float before = victim.getHealth();
        hit(level, victim, player, BLOW);
        return before - victim.getHealth();
    }

    /** One blow, on the real damage path, credited to the player so the handler sees an attacker. */
    private static void hit(ServerLevel level, Zombie victim, Player player, float amount) {
        victim.invulnerableTime = 0;
        victim.hurtServer(level, level.damageSources().playerAttack(player), amount);
    }

    private static Holder<Enchantment> holder(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }
}
