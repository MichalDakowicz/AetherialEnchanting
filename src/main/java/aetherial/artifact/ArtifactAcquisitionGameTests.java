package aetherial.artifact;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

import aetherial.gametest.AeGameTest;
import aetherial.registry.AeAttachments;

/** Runtime wiring checks complement the exact game-free probability tests. */
final class ArtifactAcquisitionGameTests {
    private record MobSource(EntityType<? extends LivingEntity> type, String reward) {}

    private static final List<MobSource> MOBS = List.of(
        new MobSource(EntityTypes.SHULKER, "hunters_prism"),
        new MobSource(EntityTypes.EVOKER, "soul_anchor"),
        new MobSource(EntityTypes.BREEZE, "rebound_core"),
        new MobSource(EntityTypes.RAVAGER, "usurpers_coin"),
        new MobSource(EntityTypes.PHANTOM, "stormglass"),
        new MobSource(EntityTypes.ENDERMAN, "rift_pearl"),
        new MobSource(EntityTypes.MAGMA_CUBE, "emberheart"),
        new MobSource(EntityTypes.GUARDIAN, "abyssal_iris"),
        new MobSource(EntityTypes.BLAZE, "furnace_ember"));

    private static final List<String> CHESTS = List.of("chests/buried_treasure", "chests/woodland_mansion",
        "chests/stronghold_library", "chests/trial_chambers/reward");

    private ArtifactAcquisitionGameTests() {}

    static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "artifact_actual_death_rewards_preserve_credit_returned_and_size_filters",
            ArtifactAcquisitionGameTests::deathRewards);
        AeGameTest.register(event, "artifact_pilfer_style_entity_loot_rolls_never_award_artifacts",
            ArtifactAcquisitionGameTests::entityLoot);
        AeGameTest.register(event, "artifact_chests_generate_once_then_stay_empty_after_reopen_and_reload",
            ArtifactAcquisitionGameTests::savedChests);
        AeGameTest.register(event, "artifact_catalogue_retains_twenty_direct_finished_find_routes",
            ArtifactAcquisitionGameTests::findRoutes);
    }

    private static void deathRewards(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        LivingEntity[] active = {null};
        List<ItemStack> rewards = new ArrayList<>();
        int[] events = {0};
        long winningSeed = 0;
        while (RandomSource.create(winningSeed).nextDouble() >= .05) winningSeed++;
        long seed = winningSeed;
        // Fix only this fixture's final artifact draw, after vanilla death loot has used its own RNG.
        // Ordinary deaths and unrelated concurrent tests retain their normal randomness.
        Consumer<LivingDropsEvent> prepare = event -> {
            if (event.getEntity() == active[0]) event.getEntity().getRandom().setSeed(seed);
        };
        Consumer<LivingDropsEvent> observe = event -> {
            if (event.getEntity() != active[0]) return;
            events[0]++;
            event.getDrops().stream().map(drop -> drop.getItem()).filter(ArtifactAcquisitionGameTests::isRare)
                .forEach(stack -> rewards.add(stack.copy()));
            event.setCanceled(true);
        };
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, prepare);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, observe);
        try {
            for (MobSource source : MOBS) {
                for (int mode = 0; mode < 4; mode++) {
                    LivingEntity mob = source.type().create(level, EntitySpawnReason.COMMAND);
                    check(helper, mob != null, "could not create artifact source " + source.reward());
                    if (mob instanceof MagmaCube cube) cube.setSize(4, true);
                    if (mode == 1) mob.setLastHurtByMob(player);
                    if (mode == 3) mob.setData(AeAttachments.RISEN_RETURNED, true);
                    active[0] = mob;
                    rewards.clear();
                    events[0] = 0;
                    mob.die(mode == 0 || mode == 3 ? level.damageSources().playerAttack(player)
                        : level.damageSources().generic());
                    check(helper, events[0] == 1, "fixture did not reach actual death drops");
                    if (mode < 2) {
                        check(helper, rewards.size() == 1 && rewards.getFirst().is(AeArtifacts.item(source.reward()))
                            && rewards.getFirst().getCount() == 1, "credited death did not pay one " + source.reward());
                    } else {
                        check(helper, rewards.isEmpty(), "uncredited/returned death paid " + source.reward());
                    }
                }
            }
            for (int size : new int[] {1, 2}) {
                MagmaCube cube = EntityTypes.MAGMA_CUBE.create(level, EntitySpawnReason.COMMAND);
                cube.setSize(size, true);
                active[0] = cube;
                rewards.clear();
                cube.die(level.damageSources().playerAttack(player));
                check(helper, rewards.isEmpty(), "split descendant paid Emberheart");
            }
        } finally {
            NeoForge.EVENT_BUS.unregister(prepare);
            NeoForge.EVENT_BUS.unregister(observe);
        }
        helper.succeed();
    }

    private static void entityLoot(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        int ordinary = 0;
        for (MobSource source : MOBS) {
            LivingEntity mob = source.type().create(level, EntitySpawnReason.COMMAND);
            if (mob instanceof MagmaCube cube) cube.setSize(4, true);
            mob.setLastHurtByPlayer(player, 100);
            var captured = new ArrayList<net.minecraft.world.entity.item.ItemEntity>();
            mob.captureDrops(captured);
            try {
                // Pilfer invokes the entity loot table without die()/LivingDropsEvent. Exercise that same
                // vanilla route repeatedly rather than posting a synthetic death event for a live mob.
                for (int i = 0; i < 64; i++) {
                    mob.dropFromLootTable(level, level.damageSources().playerAttack(player), true,
                        mob.getLootTable().orElseThrow());
                }
                check(helper, captured.stream().noneMatch(drop -> isRare(drop.getItem())),
                    "pre-death entity loot awarded an artifact/ingredient");
                check(helper, !mob.isDeadOrDying(), "pre-death fixture killed its mob");
                ordinary += captured.size();
            } finally {
                mob.captureDrops(null);
            }
        }
        check(helper, ordinary > 0, "entity loot fixture never generated ordinary loot");
        helper.succeed();
    }

    private static void savedChests(GameTestHelper helper) {
        var level = helper.getLevel();
        var first = helper.makeMockPlayer(GameType.SURVIVAL);
        var second = helper.makeMockPlayer(GameType.SURVIVAL);
        var found = new HashSet<String>();
        for (String table : CHESTS) {
            ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE,
                Identifier.withDefaultNamespace(table));
            for (int seed = 1; seed <= 64; seed++) {
                ChestBlockEntity chest = new ChestBlockEntity(helper.absolutePos(new BlockPos(1, 1, 1)),
                    Blocks.CHEST.defaultBlockState());
                chest.setLevel(level);
                chest.setLootTable(key, seed);
                chest.createMenu(1, first.getInventory(), first);
                check(helper, chest.getLootTable() == null, "first opening retained its pending loot table");
                for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                    ItemStack stack = chest.getItem(slot);
                    for (String artifact : AeArtifacts.FINALS) {
                        if (stack.is(AeArtifacts.item(artifact))) found.add(artifact);
                    }
                    chest.removeItemNoUpdate(slot);
                }
                chest.createMenu(2, second.getInventory(), second);
                check(helper, chest.isEmpty(), "another player rerolled an emptied chest");
                ChestBlockEntity reloaded = new ChestBlockEntity(chest.getBlockPos(), chest.getBlockState());
                reloaded.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING,
                    level.registryAccess(), chest.saveWithoutMetadata(level.registryAccess())));
                reloaded.setLevel(level);
                reloaded.createMenu(3, first.getInventory(), first);
                check(helper, reloaded.getLootTable() == null && reloaded.isEmpty(),
                    "saved emptied chest rerolled after reload");
            }
        }
        check(helper, found.equals(java.util.Set.of("essence_vessel", "verdant_spindle", "crimson_chalice",
            "horizon_dial", "clockwork_scarab")), "first-generation chest route missing: " + found);
        helper.succeed();
    }

    private static void findRoutes(GameTestHelper helper) {
        var found = new HashSet<String>();
        for (MobSource source : MOBS) {
            String mob = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(source.type()).getPath();
            for (int i = 0; i < 1000; i++) {
                String reward = ArtifactRewardPool.reward(mob, 4, true, false, (i + .5) / 1000);
                if (reward != null) found.add(reward);
            }
        }
        for (String chest : CHESTS) {
            ArtifactChestRules.entries(chest).forEach(entry -> found.add(entry.reward()));
        }
        found.addAll(List.of(AeArtifactEncounters.REWARDS));
        found.retainAll(AeArtifacts.FINALS);
        check(helper, AeArtifacts.FINALS.size() == 20 && found.equals(new HashSet<>(AeArtifacts.FINALS)),
            "registered artifact lacks direct finished-item find route: " + found);
        check(helper, AeArtifactEncounters.REWARDS[4].equals("heartwood_resin"),
            "Ancient Root must pay its existing ingredient");
        helper.succeed();
    }

    private static boolean isRare(ItemStack stack) {
        return AeArtifacts.FINALS.stream().anyMatch(path -> stack.is(AeArtifacts.item(path)))
            || AeArtifacts.INGREDIENTS.stream().anyMatch(path -> stack.is(AeArtifacts.item(path)));
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(Component.literal(message));
    }
}
