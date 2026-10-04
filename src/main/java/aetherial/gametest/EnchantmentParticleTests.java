package aetherial.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import aetherial.block.AltarBlockEntity;
import aetherial.block.BookStorageBlockEntity;
import aetherial.curse.CurseFate;
import aetherial.enchant.AeInscription;
import aetherial.enchant.InscriptionCost;
import aetherial.extract.AeExtraction;
import aetherial.registry.AeBlocks;
import aetherial.ritual.*;

/** Actual registered powers, selected rite inputs and transient late-viewer snapshots. */
public final class EnchantmentParticleTests {
    private EnchantmentParticleTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "particle_identities_cover_every_shipped_registered_enchantment", 80,
            EnchantmentParticleTests::coverage);
        AeGameTest.register(event, "particle_identities_follow_selected_inputs_for_every_rite", 80,
            EnchantmentParticleTests::riteInputs);
        AeGameTest.register(event, "mixed_particle_identities_survive_late_viewing_and_success_without_disk_replay", 100,
            EnchantmentParticleTests::mixedSnapshot);
    }

    private static void coverage(GameTestHelper helper) {
        int checked = 0;
        for (var holder : helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements().toList()) {
            String id = holder.key().identifier().toString();
            if (!id.startsWith("minecraft:") && !id.startsWith("aetherial:")) continue;
            if (RitualMotif.forEnchantment(id) == RitualMotif.NONE) {
                helper.fail("Shipped registered enchantment has no particle identity: " + id);
                return;
            }
            checked++;
        }
        if (checked != 100) { helper.fail("Particle catalogue drifted: " + checked + " registered powers"); return; }
        helper.succeed();
    }

    private static void riteInputs(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var fire = registry.getOrThrow(Enchantments.FIRE_ASPECT);
        var protection = registry.getOrThrow(Enchantments.PROTECTION);
        var curse = registry.getOrThrow(Enchantments.BINDING_CURSE);
        var chosen = List.of(new AeExtraction.Candidate(fire, 2, false, 0));
        var expected = List.of(RitualMotif.FIRE_ASPECT);
        if (!new ExtractionRite(chosen).motifs().equals(expected)
                || !new OverCapRite(chosen, 0).motifs().equals(expected)
                || !new InscriptionRite(protection, 1, AeInscription.Source.CRAFT,
                    InscriptionCost.transfer(1, 1)).motifs().equals(List.of(RitualMotif.PROTECTION))
                || !new CurseRite(List.of(new AeExtraction.Candidate(curse, 1, true, 0)),
                    CurseFate.DESTROYED, 1).motifs().equals(List.of(RitualMotif.BINDING))
                || !new EnchantingRite(List.of(new EnchantmentInstance(protection, 1),
                    new EnchantmentInstance(fire, 1)), RitualCost.FREE).motifs()
                    .equals(List.of(RitualMotif.FIRE_ASPECT, RitualMotif.PROTECTION))) {
            helper.fail("Selected enchantment identity lost on an altar rite");
            return;
        }
        helper.succeed();
    }

    private static void mixedSnapshot(GameTestHelper helper) {
        var level = helper.getLevel();
        var at = new BlockPos(1, 1, 1);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                var around = at.offset(dx, 0, dz);
                if (helper.getBlockState(around).is(net.minecraft.world.level.block.Blocks.BARRIER)) {
                    helper.setBlock(around, net.minecraft.world.level.block.Blocks.AIR);
                }
            }
        }
        helper.setBlock(at, AeBlocks.ALTAR.get());
        helper.setBlock(at.offset(2, 0, 0), AeBlocks.UNBINDING_STONE.get());
        // Two rows require four effective stones; a spare keeps fixture barrier edges from capping the batch.
        helper.setBlock(at.offset(0, 0, 2), AeBlocks.UNBINDING_STONE.get());
        helper.setBlock(at.offset(0, 0, -2), AeBlocks.UNBINDING_STONE.get());
        helper.setBlock(at.offset(2, 0, 2), AeBlocks.UNBINDING_STONE.get());
        helper.setBlock(at.offset(-2, 0, 2), AeBlocks.UNBINDING_STONE.get());
        var books = at.offset(-2, 0, 0);
        helper.setBlock(books, AeBlocks.BOOK_STORAGE.get());
        helper.getBlockEntity(books, BookStorageBlockEntity.class).insert(new ItemStack(Items.BOOK, 8));
        var altar = helper.getBlockEntity(at, AltarBlockEntity.class);
        var registry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var fire = registry.getOrThrow(Enchantments.FIRE_ASPECT);
        var sharpness = registry.getOrThrow(Enchantments.SHARPNESS);
        var unbreaking = registry.getOrThrow(Enchantments.UNBREAKING);
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(fire, 1); sword.enchant(sharpness, 2); sword.enchant(unbreaking, 1);
        altar.itemContainer().setItem(0, sword);
        var selected = AeExtraction.candidates(sword).stream().filter(c -> !c.enchantment().equals(unbreaking)).toList();
        var rite = new ExtractionRite(selected);
        var party = new TestParty(new TestPurse(5000, 5000));
        var expected = List.of(RitualMotif.FIRE_ASPECT, RitualMotif.SHARPNESS);
        var verdict = AeExtraction.verdict(level, altar, party.wallet(), sword, selected);
        if (!verdict.allowed()) {
            helper.fail("Invalid mixed extraction fixture: " + verdict + ", stones="
                + altar.survey(level).effectiveCount(aetherial.structure.ComponentRole.UNBINDING_STONE)); return;
        }
        if (!altar.beginRitual(level, rite, party.resolver()) || !altar.showing().motifs().equals(expected)) {
            helper.fail("Committed visual selection lost powers or included unselected Unbreaking"); return;
        }
        helper.runAfterDelay(12, () -> {
            var loaded = lateViewer(altar, helper);
            if (loaded.showing() == null || !loaded.showing().equals(altar.showing())
                    || !loaded.showing().motifs().equals(expected)) {
                helper.fail("Late viewer lost mixed particle identities: server=" + altar.showing()
                    + ", loaded=" + loaded.showing() + ", messages=" + party.told());
            }
        });
        helper.runAfterDelay(RitualTiming.STANDARD.workTicks() + 2, () -> {
            var loaded = lateViewer(altar, helper);
            if (loaded.ending() == null || !loaded.ending().equals(altar.ending())
                    || !loaded.ending().showing().motifs().equals(expected)
                    || loaded.ending().resolution() != RitualChoreography.Resolution.SUCCESS
                    || altar.item().getEnchantments().getLevel(unbreaking) != 1
                    || party.received().size() != 2 || party.wallet().essenceSpent() != rite.cost().essence()) {
                helper.fail("Successful mixed finale lost identity, price or selected result custody"); return;
            }
            var saved = altar.saveCustomOnly(level.registryAccess());
            if (saved.contains("ritual_motifs")) { helper.fail("Visual selection entered disk persistence"); return; }
            loaded.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(
                net.minecraft.util.ProblemReporter.DISCARDING, level.registryAccess(), saved));
            if (loaded.showing() != null || loaded.ending() != null) {
                helper.fail("Restart replayed enchantment effects"); return;
            }
            helper.succeed();
        });
    }

    private static AltarBlockEntity lateViewer(AltarBlockEntity altar, GameTestHelper helper) {
        var loaded = new AltarBlockEntity(altar.getBlockPos(), altar.getBlockState());
        loaded.loadCustomOnly(net.minecraft.world.level.storage.TagValueInput.create(
            net.minecraft.util.ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
            altar.getUpdateTag(helper.getLevel().registryAccess())));
        return loaded;
    }
}
