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
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeStasisFailure;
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
 * <p><b>The backlash is disarmed, not avoided.</b> All four of these are dangerous at base level, so the roll
 * can fire on any hit here and would make every case flaky. The seam below is the same trick the thorns tests
 * use: a listener at {@link EventPriority#LOWEST} that has the last word. What a backlash <i>does</i> when it
 * fires is section 7's business and is tested with the rest of the table.
 */
public final class NativePowerTests {
    /** Comfortably more than any weapon here deals, so the arithmetic is easy to read in a failure message. */
    private static final float BLOW = 6.0F;

    /** Enough pool for one Stasis save and not two, which is what the cooldown case needs. */
    private static final int POOL = NativePowers.STASIS_INTEGRITY_COST * 2;

    /** True while a test wants the mod's own backlash kept out of the way. */
    private static boolean disarmBacklash;

    private NativePowerTests() {}

    /**
     * Adds the seam to the game bus.
     *
     * <p>Disarms only Stasis' failure marker, which is the one that changes an outcome these tests assert on.
     * The doubling the same firing applies is left alone: it makes a fatal hit more fatal, which no case here
     * distinguishes.
     */
    public static void registerSeam(IEventBus gameBus) {
        gameBus.addListener(EventPriority.LOWEST, (LivingIncomingDamageEvent event) -> {
            if (disarmBacklash && event.getEntity().level() instanceof ServerLevel level) {
                AeStasisFailure.arm(event.getEntity(), level.getGameTime(), false);
            }
        });
    }

    /** Files every case. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "siphon_heals_the_wielder", NativePowerTests::siphonHeals);
        AeGameTest.register(event, "echo_adds_a_second_smaller_blow", NativePowerTests::echoRepeats);
        AeGameTest.register(event, "arcing_reaches_a_neighbour", NativePowerTests::arcingChains);
        AeGameTest.register(event, "stasis_saves_from_a_fatal_hit", NativePowerTests::stasisSaves);
        AeGameTest.register(event, "stasis_will_not_save_twice_inside_its_cooldown", NativePowerTests::stasisWaits);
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
        disarmBacklash = true;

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
        disarmBacklash = true;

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
