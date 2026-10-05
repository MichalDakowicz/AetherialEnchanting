package aetherial.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.block.AltarBlockEntity;
import aetherial.block.BookStorageBlockEntity;
import aetherial.block.PedestalBlockEntity;
import aetherial.enchant.AeInscription;
import aetherial.enchant.InscriptionCost;
import aetherial.extract.AeExtraction;
import aetherial.registry.AeBlocks;
import aetherial.ritual.ExtractionRite;
import aetherial.ritual.InscriptionRite;
import aetherial.ritual.RitualCost;
import aetherial.ritual.RitualTiming;

/**
 * Section 3 in a running world: the GUI decides, the world performs.
 *
 * <p>The operations themselves are covered by their own suites through their instant {@code perform}, which is
 * the same verdict and the same {@code complete} a ritual runs. What these answer is what only time can show:
 * that the price is taken <b>as the ritual goes</b> rather than at either end, that an interruption leaves the
 * unpaid rest in the player's pockets and the item as it was, and that the result lands only at the end.
 *
 * <p><b>Every case drives a real ritual on the altar's own ticker</b>, and nothing is stepped by hand; the
 * delays are chosen against the selected {@link RitualTiming} with checkpoint slack either side, so a retune of
 * those numbers shows up here as a failure rather than as a case that quietly checks the wrong moment.
 */
public final class RitualStagingTests {
    private static final int RICH = 5000;

    /** Long enough for the slowest ritual here to finish and be looked at. */
    private static final int BUDGET = 320;

    private static final BlockPos ALTAR = new BlockPos(1, 1, 1);

    private static final BlockPos STONE = ALTAR.offset(2, 0, 0);

    private static final BlockPos BOOKS = ALTAR.offset(-2, 0, 0);

    /** The one column a gametest's entity query can trust: see {@link #altarBroken}. */
    private static final BlockPos FORCED = new BlockPos(0, 1, 0);

    private RitualStagingTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "staged_extraction_pays_as_it_goes_and_lands_at_the_end", BUDGET,
            RitualStagingTests::paysAsItGoes);
        AeGameTest.register(event, "staged_extraction_interrupted_keeps_the_unpaid_rest", BUDGET,
            RitualStagingTests::interruptionKeepsTheRest);
        AeGameTest.register(event, "staged_ritual_completes_on_an_exact_balance", BUDGET,
            RitualStagingTests::exactBalance);
        AeGameTest.register(event, "staged_ritual_stops_when_the_player_runs_short", BUDGET,
            RitualStagingTests::runsShort);
        AeGameTest.register(event, "staged_ritual_refuses_a_second_rite", BUDGET,
            RitualStagingTests::oneAtATime);
        AeGameTest.register(event, "staged_ritual_breaking_the_altar_returns_the_item", BUDGET,
            RitualStagingTests::altarBroken);
        AeGameTest.register(event, "staged_inscription_draws_offerings_as_it_goes", BUDGET,
            RitualStagingTests::drawsOfferings);
        AeGameTest.register(event, "staged_ritual_visual_snapshot_syncs_but_is_never_saved", BUDGET,
            RitualStagingTests::visualSnapshot);
        AeGameTest.register(event, "ritual_colored_particles_have_live_registry_codecs", BUDGET,
            RitualStagingTests::particleCodecs);
        AeGameTest.register(event, "ritual_finale_syncs_actual_result_and_returns_without_repeating_work", BUDGET,
            RitualStagingTests::finaleSnapshot);
        AeGameTest.register(event, "interrupted_ritual_returns_from_current_height_without_successful_infusion", BUDGET,
            RitualStagingTests::interruptedFinale);
        AeGameTest.register(event, "enchantment_bearing_rites_share_registered_timing_precedence", BUDGET,
            RitualStagingTests::timingInputs);
        AeGameTest.register(event, "selected_standard_then_core_ritual_syncs_its_own_deadline_and_price", BUDGET,
            RitualStagingTests::selectedTiming);
    }

    private static void timingInputs(GameTestHelper helper) {
        var sharpness = holder(helper, Enchantments.SHARPNESS);
        var arcing = holder(helper, aetherial.enchant.AeEnchantments.ARCING);
        var ricochet = holder(helper, aetherial.enchant.AeEnchantments.RICOCHET);
        var ordinary = new AeExtraction.Candidate(sharpness, 3, false, 0);
        var borrowed = new AeExtraction.Candidate(sharpness, 6, false, 1);
        var core = new AeExtraction.Candidate(ricochet, 1, false, 0);
        var curse = new AeExtraction.Candidate(holder(helper, Enchantments.VANISHING_CURSE), 1, true, 0);
        var price = InscriptionCost.transfer(1, 1);
        if (new ExtractionRite(List.of(ordinary)).timing() != RitualTiming.STANDARD
                || new ExtractionRite(List.of(ordinary, core)).timing() != RitualTiming.CORE
                || new InscriptionRite(arcing, 1, AeInscription.Source.CRAFT, price).timing() != RitualTiming.AETHERIAL
                || new InscriptionRite(sharpness, 6, AeInscription.Source.CRAFT, price).timing() != RitualTiming.OVER_LEVEL
                || new InscriptionRite(ricochet, 1, AeInscription.Source.LIBRARY, price).timing() != RitualTiming.CORE
                || new aetherial.ritual.OverCapRite(List.of(borrowed), 0).timing() != RitualTiming.OVER_LEVEL
                || new aetherial.ritual.CurseRite(List.of(curse), aetherial.curse.CurseFate.DESTROYED, 1).timing()
                    != RitualTiming.STANDARD
                || new aetherial.ritual.EnchantingRite(List.of(
                    new net.minecraft.world.item.enchantment.EnchantmentInstance(sharpness, 3),
                    new net.minecraft.world.item.enchantment.EnchantmentInstance(ricochet, 1)), RitualCost.FREE).timing()
                    != RitualTiming.CORE) {
            helper.fail(Component.literal("registered rite inputs lost selected-level or core timing precedence"));
            return;
        }
        helper.succeed();
    }

    private static void selectedTiming(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = extractionRoom(helper);
        var power = holder(helper, Enchantments.POWER);
        var ricochet = holder(helper, aetherial.enchant.AeEnchantments.RICOCHET);
        ItemStack bow = new ItemStack(Items.BOW);
        bow.enchant(power, 3);
        bow.enchant(ricochet, 1);
        altar.itemContainer().setItem(0, bow);
        var candidates = AeExtraction.candidates(bow);
        var standardRite = new ExtractionRite(candidates.stream().filter(c -> c.enchantment().equals(power)).toList());
        var coreRite = new ExtractionRite(candidates.stream().filter(c -> c.enchantment().equals(ricochet)).toList());
        var ordinaryParty = new TestParty(new TestPurse(standardRite.cost().essence(), standardRite.cost().experience()));
        var coreParty = new TestParty(new TestPurse(coreRite.cost().essence(), coreRite.cost().experience()));
        altar.beginRitual(level, standardRite, ordinaryParty.resolver());
        if (altar.showing().timing() != RitualTiming.STANDARD) {
            helper.fail(Component.literal("an unselected core power made the Standard ritual slow"));
            return;
        }
        int coreStart = RitualTiming.STANDARD.workTicks() + 2;
        helper.runAfterDelay(RitualTiming.STANDARD.workTicks() - 1, () -> {
            if (!altar.ritualRunning() || !ordinaryParty.received().isEmpty()) {
                helper.fail(Component.literal("Standard result landed before its selected deadline"));
            }
        });
        helper.runAfterDelay(coreStart, () -> {
            if (altar.ritualRunning() || ordinaryParty.received().size() != 1
                    || altar.item().getEnchantments().getLevel(power) != 0
                    || altar.item().getEnchantments().getLevel(ricochet) != 1
                    || ordinaryParty.wallet().essenceSpent() != standardRite.cost().essence()) {
                helper.fail(Component.literal("short Standard deadline lost exact price or selected item custody"));
                return;
            }
            if (!altar.beginRitual(level, coreRite, coreParty.resolver()) || altar.showing().timing() != RitualTiming.CORE
                    || altar.ritual().timing() != RitualTiming.CORE) {
                helper.fail(Component.literal("core ritual did not freeze its longer timing at commit"));
                return;
            }
            var loaded = new AltarBlockEntity(altar.getBlockPos(), altar.getBlockState());
            loaded.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), altar.getUpdateTag(level.registryAccess())));
            if (!altar.showing().equals(loaded.showing())) {
                helper.fail(Component.literal("late viewer lost the selected core work timing"));
            }
        });
        helper.runAfterDelay(coreStart + RitualTiming.CORE.workTicks() - 1, () -> {
            if (!altar.ritualRunning() || !coreParty.received().isEmpty()
                    || altar.item().getEnchantments().getLevel(ricochet) != 1) {
                helper.fail(Component.literal("core work ended on a shorter tier's deadline"));
            }
        });
        helper.runAfterDelay(coreStart + RitualTiming.CORE.workTicks() + 2, () -> {
            var ending = altar.ending();
            if (ending == null || ending.showing().timing() != RitualTiming.CORE || altar.ritualRunning()
                    || ending.resolvedAt() - ending.showing().startedAt() != RitualTiming.CORE.workTicks()
                    || coreParty.received().size() != 1 || coreParty.wallet().essenceSpent() != coreRite.cost().essence()
                    || coreParty.wallet().experienceSpent() != coreRite.cost().experience()) {
                helper.fail(Component.literal("core result lost its own deadline, exact price or scaled finale"));
            }
        });
        helper.runAfterDelay(coreStart + RitualTiming.CORE.totalTicks() + 3, () -> {
            if (altar.ending() != null || ordinaryParty.received().size() != 1 || coreParty.received().size() != 1) {
                helper.fail(Component.literal("core return did not settle or repeated an earlier result"));
                return;
            }
            helper.succeed();
        });
    }

    private static void finaleSnapshot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = extractionRoom(helper);
        ItemStack sword = worked(helper, altar, Enchantments.SHARPNESS, 3);
        var party = new TestParty(new TestPurse(RICH, RICH));
        altar.beginRitual(level, new ExtractionRite(AeExtraction.candidates(sword)), party.resolver());
        var work = altar.showing();
        int duration = aetherial.ritual.RitualTiming.STANDARD.workTicks();
        helper.runAfterDelay(duration + 2, () -> {
            var ending = altar.ending();
            if (ending == null || ending.resolution() != aetherial.ritual.RitualChoreography.Resolution.SUCCESS
                    || !ending.showing().equals(work) || ending.resolvedAt() != work.startedAt() + duration
                    || altar.ritualRunning() || altar.ritual() != null || party.received().size() != 1) {
                helper.fail(Component.literal("successful ritual lost its actual-result finale or repeated live work"));
                return;
            }
            var loaded = new AltarBlockEntity(altar.getBlockPos(), altar.getBlockState());
            loaded.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), altar.getUpdateTag(level.registryAccess())));
            double now = level.getGameTime() + .5;
            if (!ending.equals(loaded.ending()) || loaded.ritualRunning()
                    || !altar.presentation(now).equals(loaded.presentation(now)) || loaded.presentation(now).height() < 2.15) {
                helper.fail(Component.literal("late viewer lost infusion pose or reconstructed finale as running work"));
                return;
            }
            var saved = altar.saveCustomOnly(level.registryAccess());
            loaded.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), saved));
            if (loaded.ending() != null || saved.contains("ritual_resolution") || saved.contains("ritual_rotation")) {
                helper.fail(Component.literal("a restart replayed the unsaved infusion finale"));
            }
        });
        helper.runAfterDelay(duration + aetherial.ritual.RitualTiming.STANDARD.endingTicks() + 3, () -> {
            if (altar.ending() != null || altar.ritualRunning() || party.received().size() != 1
                    || sharpnessOn(helper, altar.item()) != 0 || altar.presentation(level.getGameTime()).height() > 1.23) {
                helper.fail(Component.literal("finale did not settle or changed completed item custody"));
                return;
            }
            helper.succeed();
        });
    }

    private static void interruptedFinale(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = extractionRoom(helper);
        ItemStack sword = worked(helper, altar, Enchantments.SHARPNESS, 3);
        var party = new TestParty(new TestPurse(RICH, RICH));
        altar.beginRitual(level, new ExtractionRite(AeExtraction.candidates(sword)), party.resolver());
        helper.runAfterDelay(12, () -> helper.setBlock(STONE, Blocks.AIR));
        helper.runAfterDelay(25, () -> {
            var ending = altar.ending();
            if (ending == null || ending.resolution() != aetherial.ritual.RitualChoreography.Resolution.INTERRUPTED
                    || altar.ritualRunning() || sharpnessOn(helper, altar.item()) != 3 || !party.received().isEmpty()) {
                helper.fail(Component.literal("interrupted ritual played a successful infusion or changed its item"));
                return;
            }
            var work = ending.showing();
            double now = level.getGameTime();
            double elapsed = now - ending.resolvedAt();
            double expectedLift = aetherial.ritual.RitualPresentation.endingLift(elapsed,
                ending.resolvedAt() - work.startedAt(), work.timing().workTicks(), work.initialLift(), false, work.timing());
            double expectedHeight = aetherial.ritual.RitualPresentation.REST_HEIGHT
                + aetherial.ritual.RitualPresentation.LIFT * expectedLift + Math.sin(now * .08) * (.045 - .02 * expectedLift);
            if (Math.abs(altar.presentation(now).height() - expectedHeight) > 1e-9) {
                helper.fail(Component.literal("interruption snapped to idle instead of returning from its current height"));
                return;
            }
            helper.succeed();
        });
    }

    private static void particleCodecs(GameTestHelper helper) {
        for (var type : List.of(aetherial.registry.AeParticles.RITUAL_SPARK.get(),
                aetherial.registry.AeParticles.RITUAL_GLYPH.get())) {
            var original = net.minecraft.core.particles.ColorParticleOption.create(type, 0xFF86CDFF);
            var json = net.minecraft.core.particles.ParticleTypes.CODEC.encodeStart(
                com.mojang.serialization.JsonOps.INSTANCE, original).getOrThrow();
            var decoded = net.minecraft.core.particles.ParticleTypes.CODEC.parse(
                com.mojang.serialization.JsonOps.INSTANCE, json).getOrThrow();
            if (!(decoded instanceof net.minecraft.core.particles.ColorParticleOption color)
                    || color.getType() != type || color.getAlpha() != 1 || color.getBlue() != 1
                    || Math.abs(color.getRed() - 134 / 255.0F) > .001 || type.getOverrideLimiter()) {
                helper.fail(Component.literal("ritual particle lost its registered type, tint or normal particle limiter"));
                return;
            }
        }
        helper.succeed();
    }

    private static void visualSnapshot(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = extractionRoom(helper);
        ItemStack sword = worked(helper, altar, Enchantments.SHARPNESS, 3);
        var party = new TestParty(new TestPurse(RICH, RICH));
        altar.beginRitual(level, new ExtractionRite(AeExtraction.candidates(sword)), party.resolver());
        var showing = altar.showing();
        if (showing == null || showing.scene() != aetherial.ritual.RitualScene.UNBINDING_THREAD
                || !showing.sources().contains(helper.absolutePos(STONE))) {
            helper.fail(Component.literal("extraction presentation lost its real source or outward scene"));
            return;
        }
        var loaded = new AltarBlockEntity(altar.getBlockPos(), altar.getBlockState());
        loaded.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(
            net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), altar.getUpdateTag(level.registryAccess())));
        if (!showing.equals(loaded.showing())) {
            helper.fail(Component.literal("a late viewer cannot reconstruct the current ritual from its update tag"));
            return;
        }
        var saved = altar.saveCustomOnly(level.registryAccess());
        loaded.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(
            net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), saved));
        if (loaded.ritualRunning() || saved.contains("ritual_scene") || saved.contains("ritual_sources")
            || saved.contains("ritual_timing")) {
            helper.fail(Component.literal("a restart replayed visual state or resumed an unsaved ritual"));
            return;
        }
        helper.succeed();
    }

    /** Halfway through, part of the price is gone and the item is untouched; at the end, all of it and the book. */
    private static void paysAsItGoes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = extractionRoom(helper);
        ItemStack sword = worked(helper, altar, Enchantments.SHARPNESS, 3);
        TestParty party = new TestParty(new TestPurse(RICH, RICH));
        ExtractionRite rite = new ExtractionRite(AeExtraction.candidates(sword));
        RitualCost price = rite.cost();
        int booksBefore = altar.blankBooks(level);

        if (!altar.beginRitual(level, rite, party.resolver())) {
            helper.fail(Component.literal("an idle altar refused to begin"));
        }

        helper.runAfterDelay(aetherial.ritual.RitualTiming.STANDARD.workTicks() / 2 + 5, () -> {
            int spent = party.wallet().essenceSpent();
            if (spent <= 0 || spent >= price.essence()) {
                helper.fail(Component.literal("halfway through, " + spent + " of " + price.essence()
                    + " essence was spent -- the price is not being taken as the ritual goes"));
            }
            if (sharpnessOn(helper, altar.item()) != 3 || !altar.ritualRunning()) {
                helper.fail(Component.literal("the result landed before the ritual ended"));
            }
        });
        helper.runAfterDelay(aetherial.ritual.RitualTiming.STANDARD.workTicks() + 15, () -> {
            if (altar.ritualRunning()) {
                helper.fail(Component.literal("the ritual never ended"));
            }
            if (sharpnessOn(helper, altar.item()) != 0) {
                helper.fail(Component.literal("the enchantment is still on the worked item"));
            }
            if (party.wallet().essenceSpent() != price.essence()) {
                helper.fail(Component.literal("a finished ritual spent " + party.wallet().essenceSpent()
                    + " rather than its price of " + price.essence()));
            }
            if (party.received().size() != 1 || storedSharpness(helper, party.received().getFirst()) != 3) {
                helper.fail(Component.literal("the player was not handed one Sharpness III book: "
                    + party.received()));
            }
            if (altar.blankBooks(level) != booksBefore - 1) {
                helper.fail(Component.literal("the finished ritual did not consume exactly one blank book"));
            }
            if (!party.wasTold("message.aetherial.extraction.succeeded")) {
                helper.fail(Component.literal("the player was not told it worked: " + party.told()));
            }
            helper.succeed();
        });
    }

    /**
     * The user's rule: a removed component stops the ritual, the item comes back unchanged, and only what was
     * already used is gone. The Unbinding Stone is pulled out partway.
     */
    private static void interruptionKeepsTheRest(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = extractionRoom(helper);
        worked(helper, altar, Enchantments.SHARPNESS, 3);
        TestParty party = new TestParty(new TestPurse(RICH, RICH));
        ExtractionRite rite = new ExtractionRite(AeExtraction.candidates(altar.item()));
        int booksBefore = altar.blankBooks(level);
        altar.beginRitual(level, rite, party.resolver());

        helper.runAfterDelay(12, () -> helper.setBlock(STONE, Blocks.AIR));
        helper.runAfterDelay(aetherial.ritual.RitualTiming.STANDARD.workTicks() + 15, () -> {
            if (altar.ritualRunning()) {
                helper.fail(Component.literal("pulling the stone out did not stop the ritual"));
            }
            if (sharpnessOn(helper, altar.item()) != 3) {
                helper.fail(Component.literal("an interrupted ritual took the enchantment anyway"));
            }
            int spent = party.wallet().essenceSpent();
            if (spent <= 0 || spent >= rite.cost().essence()) {
                helper.fail(Component.literal("an interrupted ritual spent " + spent + " of "
                    + rite.cost().essence() + " -- either nothing was ever taken, or the rest was taken too"));
            }
            if (!party.received().isEmpty() || altar.blankBooks(level) != booksBefore) {
                helper.fail(Component.literal("an interrupted ritual still made its book"));
            }
            if (!party.wasTold("message.aetherial.ritual.interrupted.room_changed")) {
                helper.fail(Component.literal("the player was not told why it stopped: " + party.told()));
            }
            helper.succeed();
        });
    }

    /**
     * A player holding exactly the price finishes the ritual.
     *
     * <p>The case the credit exists for. Halfway through, their pockets hold only the unpaid half, and a verdict
     * asked against them as they stand would say they cannot afford the operation — which is true of all of it
     * and false of what is left.
     */
    private static void exactBalance(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = extractionRoom(helper);
        worked(helper, altar, Enchantments.SHARPNESS, 3);
        ExtractionRite rite = new ExtractionRite(AeExtraction.candidates(altar.item()));
        TestParty party = new TestParty(new TestPurse(rite.cost().essence(), rite.cost().experience()));
        altar.beginRitual(level, rite, party.resolver());

        helper.runAfterDelay(aetherial.ritual.RitualTiming.STANDARD.workTicks() + 15, () -> {
            if (sharpnessOn(helper, altar.item()) != 0 || party.received().size() != 1) {
                helper.fail(Component.literal("a player with exactly the price was stopped: " + party.told()));
            }
            helper.succeed();
        });
    }

    /** The pockets empty partway — spent on something else — and the ritual stops rather than finishing free. */
    private static void runsShort(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = extractionRoom(helper);
        worked(helper, altar, Enchantments.SHARPNESS, 3);
        TestParty party = new TestParty(new TestPurse(RICH, RICH));
        altar.beginRitual(level, new ExtractionRite(AeExtraction.candidates(altar.item())), party.resolver());

        helper.runAfterDelay(12, () -> party.wallet().loseEverything());
        helper.runAfterDelay(aetherial.ritual.RitualTiming.STANDARD.workTicks() + 15, () -> {
            if (sharpnessOn(helper, altar.item()) != 3 || !party.received().isEmpty()) {
                helper.fail(Component.literal("a player who could not pay the rest got the result anyway"));
            }
            if (!party.wasTold("message.aetherial.ritual.interrupted.cannot_pay")) {
                helper.fail(Component.literal("the player was not told they ran short: " + party.told()));
            }
            helper.succeed();
        });
    }

    /** One altar, one worked item, one ritual. */
    private static void oneAtATime(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = extractionRoom(helper);
        worked(helper, altar, Enchantments.SHARPNESS, 3);
        TestParty party = new TestParty(new TestPurse(RICH, RICH));
        List<AeExtraction.Candidate> all = AeExtraction.candidates(altar.item());

        boolean first = altar.beginRitual(level, new ExtractionRite(all), party.resolver());
        boolean second = altar.beginRitual(level, new ExtractionRite(all), party.resolver());
        if (!first || second) {
            helper.fail(Component.literal("began " + first + ", then a second rite on the same item " + second));
        }
        helper.succeed();
    }

    /**
     * The user's other interruption. The item drops as the block does, unchanged, and no book is made.
     *
     * <p><b>This room sits on the structure's own column</b>, relative x = z = 0, unlike the others here. It is the
     * one case that looks for an entity, and an entity query only sees force-loaded chunks — the gametest trap in
     * {@code docs/API-NOTES-26.2.md}. The first version stood the altar at (1, 1, 1) and failed about one run in
     * three with the drop really there, which is that trap exactly. The column comes with a ring of barriers the
     * runner puts round it, which {@code extractionRoom} clears, because a barrier is a wall to the scan.
     */
    private static void altarBroken(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = extractionRoom(helper, FORCED);
        worked(helper, altar, Enchantments.SHARPNESS, 3);
        TestParty party = new TestParty(new TestPurse(RICH, RICH));
        ExtractionRite rite = new ExtractionRite(AeExtraction.candidates(altar.item()));
        altar.beginRitual(level, rite, party.resolver());

        // Looked for on the tick it drops rather than at the end. An item entity left for fifty ticks is at the
        // mercy of its own pop velocity and of the runner clearing a neighbouring case's bounds, and this case
        // once failed that way with the mechanism working.
        helper.runAfterDelay(12, () -> {
            level.destroyBlock(helper.absolutePos(FORCED), true);
            boolean dropped = helper.getEntities(EntityTypes.ITEM, FORCED, 1.5).stream()
                .map(ItemEntity::getItem)
                .anyMatch(stack -> stack.is(Items.DIAMOND_SWORD) && sharpnessOn(helper, stack) == 3);
            if (!dropped) {
                helper.fail(Component.literal("the worked sword did not drop, unchanged, with the altar"));
            }
        });
        helper.runAfterDelay(aetherial.ritual.RitualTiming.STANDARD.workTicks() + 15, () -> {
            if (!party.wasTold("message.aetherial.ritual.interrupted.altar_broken")) {
                helper.fail(Component.literal("breaking the altar did not interrupt the ritual: " + party.told()));
            }
            if (!party.received().isEmpty() || party.wallet().essenceSpent() >= rite.cost().essence()) {
                helper.fail(Component.literal("a broken altar still finished or charged in full"));
            }
            helper.succeed();
        });
    }

    /**
     * The reagents are instalments too: halfway through, the pedestal's lapis is partly gone, and it is all gone
     * only when the glyph is written.
     */
    private static void drawsOfferings(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos altarAt = new BlockPos(5, 1, 5);
        BlockPos lapisAt = altarAt.offset(2, 0, 0);
        BlockPos[] pedestals = {lapisAt, altarAt.offset(-2, 0, 0), altarAt.offset(0, 0, 2), altarAt.offset(0, 0, -2)};
        helper.setBlock(altarAt, AeBlocks.ALTAR.get());
        for (BlockPos pedestal : pedestals) {
            helper.setBlock(pedestal, AeBlocks.PEDESTAL.get());
        }
        AltarBlockEntity altar = helper.getBlockEntity(altarAt, AltarBlockEntity.class);
        altar.itemContainer().setItem(0, new ItemStack(Items.DIAMOND_SWORD));

        Holder<Enchantment> sharpness = holder(helper, Enchantments.SHARPNESS);
        InscriptionCost.Price price = AeInscription.price(altar.item(), sharpness, 3, AeInscription.Source.CRAFT);
        InscriptionCost.Ingredients needed = price.ingredients();
        helper.getBlockEntity(lapisAt, PedestalBlockEntity.class)
            .setOffering(new ItemStack(Items.LAPIS_LAZULI, needed.lapis()));
        if (needed.amethyst() > 0) {
            helper.getBlockEntity(pedestals[1], PedestalBlockEntity.class)
                .setOffering(new ItemStack(Items.AMETHYST_SHARD, needed.amethyst()));
        }
        if (needed.diamonds() > 0) {
            helper.getBlockEntity(pedestals[2], PedestalBlockEntity.class)
                .setOffering(new ItemStack(Items.DIAMOND, needed.diamonds()));
        }
        TestParty party = new TestParty(new TestPurse(1_000_000, 1_000_000));
        altar.beginRitual(level, new InscriptionRite(sharpness, 3, AeInscription.Source.CRAFT, price),
            party.resolver());

        helper.runAfterDelay(aetherial.ritual.RitualTiming.STANDARD.workTicks() / 2 + 5, () -> {
            int left = helper.getBlockEntity(lapisAt, PedestalBlockEntity.class).offering().getCount();
            if (left <= 0 || left >= needed.lapis()) {
                helper.fail(Component.literal("halfway through, " + left + " of " + needed.lapis()
                    + " lapis stood on the pedestal -- the offerings are not drawn as the ritual goes"));
            }
            if (sharpnessOn(helper, altar.item()) != 0) {
                helper.fail(Component.literal("the glyph was written before the ritual ended"));
            }
        });
        helper.runAfterDelay(aetherial.ritual.RitualTiming.STANDARD.workTicks() + 15, () -> {
            if (sharpnessOn(helper, altar.item()) != 3) {
                helper.fail(Component.literal("the finished inscription left no Sharpness III: " + party.told()));
            }
            if (!helper.getBlockEntity(lapisAt, PedestalBlockEntity.class).isEmpty()) {
                helper.fail(Component.literal("the finished inscription left lapis on the pedestal"));
            }
            if (party.wallet().essenceSpent() != price.essence()
                    || party.wallet().experienceSpent() != price.experience()) {
                helper.fail(Component.literal("the finished inscription did not charge its displayed price"));
            }
            helper.succeed();
        });
    }

    /** An altar with one Unbinding Stone and a Book Storage of sixteen. */
    private static AltarBlockEntity extractionRoom(GameTestHelper helper) {
        return extractionRoom(helper, ALTAR);
    }

    private static AltarBlockEntity extractionRoom(GameTestHelper helper, BlockPos at) {
        // The runner boxes a test's own column in barriers, and a barrier is a full cube -- so on the forced
        // column every component would be dimmed by a wall the room's builder never placed. Cleared at the
        // altar's height, which is the only height its lines to these components cross.
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if ((x != 0 || z != 0) && helper.getBlockState(at.offset(x, 0, z)).is(Blocks.BARRIER)) {
                    helper.setBlock(at.offset(x, 0, z), Blocks.AIR);
                }
            }
        }
        BlockPos books = at.offset(BOOKS.subtract(ALTAR));
        helper.setBlock(at, AeBlocks.ALTAR.get());
        helper.setBlock(at.offset(STONE.subtract(ALTAR)), AeBlocks.UNBINDING_STONE.get());
        helper.setBlock(books, AeBlocks.BOOK_STORAGE.get());
        helper.getBlockEntity(books, BookStorageBlockEntity.class).insert(new ItemStack(Items.BOOK, 16));
        return helper.getBlockEntity(at, AltarBlockEntity.class);
    }

    /** A sword carrying one enchantment, placed in the altar as the worked item. */
    private static ItemStack worked(GameTestHelper helper, AltarBlockEntity altar, ResourceKey<Enchantment> key,
                                    int level) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(holder(helper, key), level);
        altar.itemContainer().setItem(0, sword);
        return altar.item();
    }

    private static int sharpnessOn(GameTestHelper helper, ItemStack stack) {
        return stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY)
            .getLevel(holder(helper, Enchantments.SHARPNESS));
    }

    private static int storedSharpness(GameTestHelper helper, ItemStack book) {
        return EnchantmentHelper.getEnchantmentsForCrafting(book).getLevel(holder(helper, Enchantments.SHARPNESS));
    }

    private static Holder<Enchantment> holder(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }
}
