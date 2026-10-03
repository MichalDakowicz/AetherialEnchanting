package aetherial.artifact;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.gametest.AeGameTest;
import aetherial.block.AltarBlockEntity;
import aetherial.block.PedestalBlockEntity;
import aetherial.registry.AeBlocks;

/** A saved relic is still empty and refuses a second player. */
public final class ArtifactGameTests {
    private ArtifactGameTests() {}

    public static void register(RegisterGameTestsEvent event) {
        ArtifactAcquisitionGameTests.register(event);
        AeGameTest.register(event, "artifact_relic_claim_survives_save_and_refuses_second_claim",
            ArtifactGameTests::persistentClaim);
        AeGameTest.register(event, "artifact_altar_recipes_refuse_without_payment_and_consume_exactly",
            ArtifactGameTests::altarRecipes);
        AeGameTest.register(event, "artifact_chest_modifier_rewards_real_generated_loot",
            ArtifactGameTests::chestLoot);
    }

    private static void persistentClaim(GameTestHelper helper) {
        var level = helper.getLevel();
        var first = helper.makeMockPlayer(GameType.SURVIVAL);
        var second = helper.makeMockPlayer(GameType.SURVIVAL);
        for (int kind = 0; kind < AeArtifactEncounters.REWARDS.length; kind++) {
            String reward = AeArtifactEncounters.REWARDS[kind];
            AeRelicEntity relic = new AeRelicEntity(AeArtifactEncounters.RELIC.get(), level);
            relic.setKind(kind);
            TagValueOutput unclaimed = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
                level.registryAccess());
            relic.saveWithoutId(unclaimed);
            relic.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(),
                unclaimed.buildResult()));
            if (relic.claimed() || relic.kind() != kind
                    || relic.hurtServer(level, level.damageSources().playerAttack(first), 100)) {
                helper.fail(Component.literal("unclaimed relic reload or damage changed its claim: " + reward));
            }
            relic.interact(first, InteractionHand.MAIN_HAND, Vec3.ZERO);
            relic.interact(first, InteractionHand.OFF_HAND, Vec3.ZERO);
            relic.interact(second, InteractionHand.MAIN_HAND, Vec3.ZERO);
            if (!relic.claimed() || first.getInventory().countItem(AeArtifacts.item(reward)) != 1) {
                helper.fail(Component.literal("first relic claim did not award exactly one " + reward));
            }
            TagValueOutput saved = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
            relic.saveWithoutId(saved);
            AeRelicEntity reloaded = new AeRelicEntity(AeArtifactEncounters.RELIC.get(), level);
            reloaded.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), saved.buildResult()));
            reloaded.interact(second, InteractionHand.MAIN_HAND, Vec3.ZERO);
            reloaded.hurtServer(level, level.damageSources().playerAttack(first), 100);
            reloaded.interact(first, InteractionHand.MAIN_HAND, Vec3.ZERO);
            if (!reloaded.claimed() || reloaded.kind() != kind
                    || reloaded.isRemoved() || reloaded.getCustomName() == null
                    || !reloaded.getCustomName().getString().equals(AeArtifactEncounters.NAMES[kind] + " (Depleted)")
                    || first.getInventory().countItem(AeArtifacts.item(reward)) != 1
                    || second.getInventory().countItem(AeArtifacts.item(reward)) != 0) {
                helper.fail(Component.literal("saved relic paid another player after reload: " + reward));
            }
        }
        helper.succeed();
    }

    private static void altarRecipes(GameTestHelper helper) {
        BlockPos at = new BlockPos(5, 1, 5);
        BlockPos[] positions = {at.offset(2, 0, 0), at.offset(-2, 0, 0),
            at.offset(0, 0, 2), at.offset(0, 0, -2)};
        helper.setBlock(at, AeBlocks.ALTAR.get());
        PedestalBlockEntity[] pedestals = new PedestalBlockEntity[4];
        for (int i = 0; i < 4; i++) {
            helper.setBlock(positions[i], AeBlocks.PEDESTAL.get());
            pedestals[i] = helper.getBlockEntity(positions[i], PedestalBlockEntity.class);
        }
        AltarBlockEntity altar = helper.getBlockEntity(at, AltarBlockEntity.class);
        for (AeArtifactCrafting.Recipe recipe : AeArtifactCrafting.recipes()) {
            for (PedestalBlockEntity pedestal : pedestals) pedestal.setOffering(ItemStack.EMPTY);
            var parts = recipe.ingredients();
            for (int i = 0; i < 2; i++) {
                pedestals[i].setOffering(new ItemStack(parts.get(i).item(), parts.get(i).count()));
            }
            if (AeArtifactCrafting.craft(helper.getLevel(), altar, recipe.id()).succeeded()
                    || pedestals[0].offering().getCount() != parts.get(0).count()
                    || pedestals[1].offering().getCount() != parts.get(1).count()) {
                helper.fail(Component.literal(recipe.id() + " consumed materials on refusal"));
            }
            int last = parts.get(2).count();
            boolean split = recipe.id().equals("soul_anchor");
            pedestals[2].setOffering(new ItemStack(parts.get(2).item(), split ? 2 : last));
            if (split) pedestals[3].setOffering(new ItemStack(parts.get(2).item(), last - 2));
            AeArtifactCrafting.Result crafted = AeArtifactCrafting.craft(helper.getLevel(), altar, recipe.id());
            if (!crafted.succeeded() || !crafted.output().is(AeArtifacts.item(recipe.id()))
                    || crafted.output().getCount() != 1) {
                helper.fail(Component.literal(recipe.id() + " did not produce one artifact"));
            }
            for (PedestalBlockEntity pedestal : pedestals) {
                if (!pedestal.offering().isEmpty()) {
                    helper.fail(Component.literal(recipe.id() + " left paid offerings behind"));
                }
            }
        }
        helper.succeed();
    }

    private static void chestLoot(GameTestHelper helper) {
        LootParams params = new LootParams.Builder(helper.getLevel())
            .withParameter(LootContextParams.ORIGIN,
                Vec3.atCenterOf(helper.absolutePos(new BlockPos(0, 1, 0))))
            .create(LootContextParamSets.CHEST);
        for (String[] route : new String[][] {
                {"chests/buried_treasure", "essence_vessel"},
                {"chests/woodland_mansion", "verdant_spindle"},
                {"chests/woodland_mansion", "crimson_chalice"},
                {"chests/stronghold_library", "horizon_dial"},
                {"chests/trial_chambers/reward", "clockwork_scarab"}}) {
            if (count(helper, params, route[0], route[1]) <= 0) {
                helper.fail(Component.literal("real chest loot modifier missing: " + route[1]));
            }
        }
        int unrelated = count(helper, params, "chests/village/village_fisher", "essence_vessel");
        if (unrelated != 0) {
            helper.fail(Component.literal("real chest loot modifier leaked into unrelated chest"));
        }
        helper.succeed();
    }

    private static int count(GameTestHelper helper, LootParams params, String tablePath, String artifactPath) {
        ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE,
            Identifier.withDefaultNamespace(tablePath));
        LootTable table = helper.getLevel().getServer().reloadableRegistries().getLootTable(key);
        int count = 0;
        for (int seed = 1; seed <= 128; seed++) {
            count += table.getRandomItems(params, RandomSource.create(seed)).stream()
                .filter(stack -> stack.is(AeArtifacts.item(artifactPath)))
                .mapToInt(ItemStack::getCount).sum();
        }
        return count;
    }
}
