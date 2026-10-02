package aetherial.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

import aetherial.enchant.AeBacklashRoll;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.BacklashEffects;
import aetherial.enchant.BacklashFlavour;
import aetherial.integrity.AeIntegrity;

/**
 * Do the utility powers actually reach a block in a running world?
 *
 * <p>{@code VeinFillTest} proves the walk and {@code UtilityPowersTest} proves the limit, both without a game.
 * What neither can prove is that the walk is wired to anything: whether breaking a block really takes the vein
 * with it, and whether a drop really comes out smelted. Those need a world, a player and a block.
 *
 * <h2>Each case drives the seam the mod actually listens to</h2>
 *
 * <p>Neither of the obvious routes works here, and both fail in ways worth writing down.
 * {@code level.destroyBlock} fires <b>no {@code BreakBlockEvent} at all</b>, so the mod would never hear about
 * it and the test would pass or fail for reasons unrelated to the code. And a real swing through
 * {@code ServerPlayer.gameMode.destroyBlock} needs a player the gametest framework will not give:
 * {@code makeMockServerPlayerInLevel} hardcodes {@code gameMode()} to <b>creative</b>, which takes the
 * {@code preventsBlockDrops} branch and drops nothing, and it is deprecated for removal besides.
 *
 * <p>So the vein cases post a {@code BreakBlockEvent} directly and assert on the blocks <i>the mod</i> broke —
 * which is exactly the thing under test, since the struck block is vanilla's to remove — and the auto-smelt
 * case calls {@code Block.dropResources} with the tool, which is the call that fires {@code BlockDropsEvent}.
 * Nothing is faked but the trigger.
 */
public final class UtilityPowerTests {
    /**
     * Where the vein is built, relative to the test's corner. Clear of the floor so nothing else is iron.
     *
     * <p><b>On the structure's own column — x and z are zero and must stay zero.</b> The two auto-smelt cases
     * below count <i>entities</i> in a box around this position, and an entity query only sees accessible chunks. The
     * framework guarantees that for the structure's chunk alone. The test universe's
     * origin is randomised on every run, so anything offset into the padding lands in the neighbouring chunk on
     * some runs and reports no drops at all. {@code EssenceOrbTests} carries the full write-up; this file is
     * where the same bug was waiting to be found. The vein cases are unaffected either way — they assert on
     * block states, which are not read through entity sections — but one position for all six is worth more
     * than a rule only half the file obeys.
     */
    private static final BlockPos ORIGIN = new BlockPos(0, 2, 0);

    private UtilityPowerTests() {}

    /** Files every case. Called from {@link RegisterGameTestsEvent}. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "vein_mining_takes_the_connected_vein", UtilityPowerTests::takesTheVein);
        AeGameTest.register(event, "vein_mining_leaves_a_different_block_alone", UtilityPowerTests::leavesOthersAlone);
        AeGameTest.register(event, "vein_mining_does_nothing_without_the_enchantment",
            UtilityPowerTests::doesNothingUnenchanted);
        AeGameTest.register(event, "auto_smelt_smelts_the_drop", UtilityPowerTests::smeltsTheDrop);
        AeGameTest.register(event, "auto_smelt_pays_the_smelting_experience", UtilityPowerTests::smeltsPaysXp);
        AeGameTest.register(event, "vein_mining_ignores_a_block_that_is_not_an_ore",
            UtilityPowerTests::veinIgnoresNonOre);
        AeGameTest.register(event, "auto_smelt_ignores_a_block_that_is_not_an_ore",
            UtilityPowerTests::smeltIgnoresNonOre);
        AeGameTest.register(event, "shift_suppresses_the_vein", UtilityPowerTests::shiftSuppressesTheVein);
        AeGameTest.register(event, "soulbound_backlash_returns_the_item_spent",
            UtilityPowerTests::soulboundReturnsSpent);
    }

    /** A line of three iron ore: breaking one takes the other two. */
    private static void takesTheVein(GameTestHelper helper) {
        for (int i = 0; i < 3; i++) {
            helper.setBlock(ORIGIN.offset(i, 0, 0), Blocks.IRON_ORE);
        }

        strike(helper, ORIGIN, enchanted(helper, AeEnchantments.VEIN_MINING, 1));

        // The struck block is vanilla's to remove and this test never asked it to, so only the other two are
        // asserted -- they are the ones the mod is responsible for.
        for (int i = 1; i < 3; i++) {
            BlockPos pos = ORIGIN.offset(i, 0, 0);
            if (!helper.getBlockState(pos).isAir()) {
                helper.fail(Component.literal("iron ore at " + i + " survived the vein"), pos);
            }
        }
        helper.succeed();
    }

    /**
     * The vein stops at the edge of the vein.
     *
     * <p>A block of a different kind touching the one struck must be left standing, or the enchantment is an
     * area-of-effect miner wearing a vein's name — and a player would find that out by deleting a wall.
     */
    private static void leavesOthersAlone(GameTestHelper helper) {
        helper.setBlock(ORIGIN, Blocks.IRON_ORE);
        BlockPos neighbour = ORIGIN.offset(1, 0, 0);
        helper.setBlock(neighbour, Blocks.COPPER_ORE);

        strike(helper, ORIGIN, enchanted(helper, AeEnchantments.VEIN_MINING, 3));

        if (!helper.getBlockState(neighbour).is(Blocks.COPPER_ORE)) {
            helper.fail(Component.literal("the vein took a copper ore that was not part of it"), neighbour);
        }
        helper.succeed();
    }

    /** The control. Without the enchantment nothing beyond the struck block moves. */
    private static void doesNothingUnenchanted(GameTestHelper helper) {
        for (int i = 0; i < 3; i++) {
            helper.setBlock(ORIGIN.offset(i, 0, 0), Blocks.IRON_ORE);
        }

        strike(helper, ORIGIN, new ItemStack(Items.DIAMOND_PICKAXE));

        BlockPos second = ORIGIN.offset(1, 0, 0);
        if (!helper.getBlockState(second).is(Blocks.IRON_ORE)) {
            helper.fail(Component.literal("a plain pickaxe mined the vein"), second);
        }
        helper.succeed();
    }

    /**
     * Auto-smelt turns the raw ore into an ingot on the way out.
     *
     * <p>Iron ore rather than something exotic because its smelting recipe is the one every player knows, and
     * because the drop before smelting — raw iron — is a different item from the result, so the assertion
     * cannot pass by accident.
     */
    private static void smeltsTheDrop(GameTestHelper helper) {
        BlockPos absolute = helper.absolutePos(ORIGIN);
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);

        // dropResources is the call that fires BlockDropsEvent, and the tool is what the listener reads.
        Block.dropResources(Blocks.IRON_ORE.defaultBlockState(), level, absolute, null, player,
            enchanted(helper, AeEnchantments.AUTO_SMELT, 1));

        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, dropBox(absolute));
        if (drops.isEmpty()) {
            helper.fail(Component.literal("the ore dropped nothing at all, so nothing here is a test"));
        }
        for (ItemEntity drop : drops) {
            if (!drop.getItem().is(Items.IRON_INGOT)) {
                helper.fail(Component.literal("the drop was " + drop.getItem() + " rather than an iron ingot"));
            }
        }
        helper.succeed();
    }

    /**
     * Soulbound's backlash leaves the item nearly broken and at zero integrity, and <b>still there</b>.
     *
     * <p>Drives {@code BacklashEffects.apply} with a firing rather than killing a player, because the death and
     * respawn cycle is the half a gametest cannot stage — a mock player has no client to press the respawn
     * button. What this pins is the consequence itself: that the user's rule is what the code does, and in
     * particular that the item survives it.
     */
    private static void soulboundReturnsSpent(GameTestHelper helper) {
        ItemStack pickaxe = enchanted(helper, AeEnchantments.SOULBOUND, 1);
        AeIntegrity.ensurePool(pickaxe, 40);

        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
        Holder<Enchantment> soulbound = helper.getLevel().registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(AeEnchantments.SOULBOUND);

        BacklashEffects.apply(helper.getLevel(), player,
            new AeBacklashRoll.Firing(soulbound, 1, 0, BacklashFlavour.RETURNED_SPENT), pickaxe, null);

        if (pickaxe.isEmpty()) {
            helper.fail(Component.literal("the backlash destroyed the item Soulbound promised to keep"));
        }
        if (pickaxe.getDamageValue() >= pickaxe.getMaxDamage()) {
            helper.fail(Component.literal("the item came back broken rather than damaged"));
        }
        if (pickaxe.getDamageValue() <= 0) {
            helper.fail(Component.literal("the item came back undamaged, so the backlash did nothing"));
        }
        if (AeIntegrity.on(pickaxe).orElseThrow().current() != 4) {
            helper.fail(Component.literal("the item did not return at 10% maximum integrity"));
        }
        helper.succeed();
    }

    /**
     * Auto-smelt pays the experience a furnace would have paid, which it was not doing.
     *
     * <p>Found in play rather than by a test, which is why there is now a test. <b>Ancient debris rather than
     * iron ore</b>, and that is the whole reason this case can exist: netherite scrap smelts for exactly 2.0
     * experience, so the answer is a whole number. Raw iron pays 0.7, and vanilla's own formula turns that into
     * "no orbs, or one, at seventy per cent" — a test on that would fail three times in ten for no reason.
     */
    private static void smeltsPaysXp(GameTestHelper helper) {
        BlockPos absolute = helper.absolutePos(ORIGIN);
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);

        Block.dropResources(Blocks.ANCIENT_DEBRIS.defaultBlockState(), level, absolute, null, player,
            enchanted(helper, AeEnchantments.AUTO_SMELT, 1));

        int awarded = 0;
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, dropBox(absolute))) {
            // Vanilla can merge the two one-XP awards immediately, with a random 1-in-40 match.
            // getValue() is per pickup, not the total; Count has no getter, so read its saved form.
            TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            orb.saveWithoutId(saved);
            awarded += orb.getValue() * saved.buildResult().getIntOr("Count", 1);
        }

        // Ancient debris drops no experience of its own, so every point here came from the smelt.
        if (awarded != 2) {
            helper.fail(Component.literal(
                "auto-smelt paid " + awarded + " experience rather than the 2 a furnace pays for scrap"));
        }
        helper.succeed();
    }

    /**
     * A vein-mining shovel does not take a chunk out of a gravel bank.
     *
     * <p>Gravel, because it is the case that makes the point: it is common, it comes in banks, and it is in
     * {@code MINING_ENCHANTABLE}'s reach, so before the ore gate a shovel with this enchantment would have
     * quarried it. Nothing in section 9 asks for that.
     */
    private static void veinIgnoresNonOre(GameTestHelper helper) {
        for (int i = 0; i < 3; i++) {
            helper.setBlock(ORIGIN.offset(i, 0, 0), Blocks.GRAVEL);
        }

        strike(helper, ORIGIN, enchanted(helper, AeEnchantments.VEIN_MINING, 3));

        BlockPos second = ORIGIN.offset(1, 0, 0);
        if (!helper.getBlockState(second).is(Blocks.GRAVEL)) {
            helper.fail(Component.literal("vein mining took gravel, which is not an ore"), second);
        }
        helper.succeed();
    }

    /**
     * Auto-smelt leaves cobblestone alone.
     *
     * <p>Cobble has a smelting recipe — it becomes stone — so before the ore gate every pickaxe carrying this
     * enchantment silently changed what mining stone gave you, forever, on every swing. That is the clearest
     * case of the scope the gate exists to prevent.
     */
    private static void smeltIgnoresNonOre(GameTestHelper helper) {
        BlockPos absolute = helper.absolutePos(ORIGIN);
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);

        Block.dropResources(Blocks.COBBLESTONE.defaultBlockState(), level, absolute, null, player,
            enchanted(helper, AeEnchantments.AUTO_SMELT, 1));

        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, dropBox(absolute));
        if (drops.isEmpty()) {
            helper.fail(Component.literal("the cobblestone dropped nothing, so nothing here is a test"));
        }
        for (ItemEntity drop : drops) {
            if (!drop.getItem().is(Items.COBBLESTONE)) {
                helper.fail(Component.literal("auto-smelt turned cobblestone into " + drop.getItem()));
            }
        }
        helper.succeed();
    }

    /**
     * Sneaking takes one block, not the vein.
     *
     * <p>The escape hatch. Without it there is no way to take a single ore out of a wall you are standing in,
     * and an enchantment that cannot be switched off is one a player stops wanting on their only good pickaxe.
     */
    private static void shiftSuppressesTheVein(GameTestHelper helper) {
        for (int i = 0; i < 3; i++) {
            helper.setBlock(ORIGIN.offset(i, 0, 0), Blocks.IRON_ORE);
        }

        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, enchanted(helper, AeEnchantments.VEIN_MINING, 3));
        player.setShiftKeyDown(true);

        BlockPos absolute = helper.absolutePos(ORIGIN);
        NeoForge.EVENT_BUS.post(new BreakBlockEvent(
            helper.getLevel(), absolute, helper.getLevel().getBlockState(absolute), player));

        BlockPos second = ORIGIN.offset(1, 0, 0);
        if (!helper.getBlockState(second).is(Blocks.IRON_ORE)) {
            helper.fail(Component.literal("the vein ran while the player was sneaking"), second);
        }
        helper.succeed();
    }

    /**
     * The box a broken block's own drops land in, and nothing else's.
     *
     * <p><b>Deliberately tight.</b> The gametest runner lays structures about fourteen blocks apart, so a box
     * of any generosity reaches into the test next door and starts counting its iron ingots and its experience
     * orbs. An earlier version of these cases used four and six blocks of reach and failed roughly one run in
     * ten, which is worse than failing every time — it reads as a real intermittent bug in the mod.
     *
     * <p>Drops spawn at the centre of the block with a small random offset and have not moved when a test
     * inspects them in the same tick, so one block of slack is more than enough.
     */
    private static AABB dropBox(BlockPos pos) {
        return new AABB(pos).inflate(1.0);
    }

    /** A diamond pickaxe carrying one of this mod's enchantments. */
    private static ItemStack enchanted(GameTestHelper helper, ResourceKey<Enchantment> key, int level) {
        ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
        Holder<Enchantment> enchantment = helper.getLevel().registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
        pickaxe.enchant(enchantment, level);
        return pickaxe;
    }

    /**
     * Tells the mod that a player just broke this block with this tool.
     *
     * <p>Survival, not creative: a creative player is exempt from half the block-breaking path, and several of
     * the calls the vein makes — the harvest check above all — would answer differently.
     */
    private static void strike(GameTestHelper helper, BlockPos relative, ItemStack tool) {
        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);

        BlockPos absolute = helper.absolutePos(relative);
        NeoForge.EVENT_BUS.post(new BreakBlockEvent(
            helper.getLevel(), absolute, helper.getLevel().getBlockState(absolute), player));
    }
}
