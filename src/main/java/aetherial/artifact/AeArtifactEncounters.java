package aetherial.artifact;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Rare deterministic searches of newly generated chunks, followed by saved one-claim relic entities. */
public final class AeArtifactEncounters {
    public static final String[] REWARDS = {
        "skybound_heart", "still_hourglass", "nullstone", "deepcore_geode",
        "heartwood_resin", "echo_bell"};
    public static final String[] NAMES = {
        "Drifting Reliquary", "Silent Reliquary", "Quiet Monolith", "Buried Reliquary",
        "Ancient Root", "Resonant Chime"};
    public static final DeferredRegister<EntityType<?>> ENTITIES =
        DeferredRegister.create(Registries.ENTITY_TYPE, "aetherial");
    public static final DeferredHolder<EntityType<?>, EntityType<AeRelicEntity>> RELIC =
        ENTITIES.register("artifact_relic", () -> EntityType.Builder
            .<AeRelicEntity>of(AeRelicEntity::new, MobCategory.MISC)
            .noLootTable().sized(0.9F, 1.2F).clientTrackingRange(8).updateInterval(20)
            .build(ResourceKey.create(Registries.ENTITY_TYPE,
                net.minecraft.resources.Identifier.fromNamespaceAndPath("aetherial", "artifact_relic"))));

    private record Pending(ServerLevel level, int chunkX, int chunkZ, long earliestTick) {}
    private static final Queue<Pending> PENDING = new ConcurrentLinkedQueue<>();

    private AeArtifactEncounters() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeArtifactEncounters::onChunk);
        gameBus.addListener(AeArtifactEncounters::onServerTick);
        gameBus.addListener(AeArtifactEncounters::onServerStopped);
    }

    private static void onChunk(ChunkEvent.Load event) {
        if (event.isNewChunk() && event.getLevel() instanceof ServerLevel level) {
            // The load event fires before FULL promotion. World reads and entity additions wait for the
            // following server tick, avoiding a recursive chunk load while generation is still running.
            PENDING.add(new Pending(level, event.getChunk().getPos().x(), event.getChunk().getPos().z(),
                level.getGameTime() + 1));
        }
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        int budget = Math.min(PENDING.size(), 16);
        for (int i = 0; i < budget; i++) {
            Pending pending = PENDING.poll();
            if (pending == null) return;
            if (pending.level.getServer() != event.getServer()) continue;
            if (pending.level.getGameTime() < pending.earliestTick) {
                PENDING.add(pending);
                continue;
            }
            discover(pending.level, pending.chunkX, pending.chunkZ);
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        PENDING.clear();
    }

    private static void discover(ServerLevel level, int chunkX, int chunkZ) {
        if (level.dimension().equals(Level.END) && Math.max(Math.abs(chunkX), Math.abs(chunkZ)) >= 64) {
            if (selected(level.getSeed(), chunkX, chunkZ, 0, 128)) {
                int x = chunkX * 16 + 8, z = chunkZ * 16 + 8;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
                if (y > 45) spawn(level, 0, new BlockPos(x, y + 7, z));
            }
            return;
        }
        if (!level.dimension().equals(Level.OVERWORLD)) return;
        int x = chunkX * 16 + 8, z = chunkZ * 16 + 8;
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        BlockPos surface = new BlockPos(x, top, z);
        String biome = level.getBiome(surface).unwrapKey().map(key -> key.identifier().getPath()).orElse("");
        if (biome.startsWith("old_growth_") && selected(level.getSeed(), chunkX, chunkZ, 4, 96)) {
            spawn(level, 4, surface);
        }
        if (selected(level.getSeed(), chunkX, chunkZ, 1, 24)) {
            searchFor(level, chunkX, chunkZ, 1, -54, -22);
        }
        if (selected(level.getSeed(), chunkX, chunkZ, 2, 1024)) {
            searchFor(level, chunkX, chunkZ, 2, -48, -18);
        }
        if (selected(level.getSeed(), chunkX, chunkZ, 3, 32)) {
            searchFor(level, chunkX, chunkZ, 3, -48, 48);
        }
        if (selected(level.getSeed(), chunkX, chunkZ, 5, 32)) {
            searchFor(level, chunkX, chunkZ, 5, -48, 48);
        }
    }

    private static boolean selected(long seed, int x, int z, int kind, int denominator) {
        long mixed = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL)
            ^ (kind * 0x165667B19E3779F9L);
        mixed ^= mixed >>> 33;
        mixed *= 0xff51afd7ed558ccdL;
        mixed ^= mixed >>> 33;
        return Long.remainderUnsigned(mixed, denominator) == 0;
    }

    private static void searchFor(ServerLevel level, int chunkX, int chunkZ, int kind, int minY, int maxY) {
        for (int y = minY; y <= maxY; y++) {
            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    BlockPos source = new BlockPos(chunkX * 16 + dx, y, chunkZ * 16 + dz);
                    BlockState state = level.getBlockState(source);
                    if (!matches(kind, state)) continue;
                    if (kind == 1 && !inside(level, source, BuiltinStructures.ANCIENT_CITY)) continue;
                    if (kind == 3 && !inside(level, source, BuiltinStructures.MINESHAFT)
                            && !inside(level, source, BuiltinStructures.MINESHAFT_MESA)) continue;
                    for (int oy = 1; oy <= 3; oy++) {
                        BlockPos place = source.above(oy);
                        if (level.getBlockState(place).isAir() && level.getBlockState(place.above()).isAir()) {
                            spawn(level, kind, place);
                            return;
                        }
                    }
                }
            }
        }
    }

    private static boolean inside(ServerLevel level, BlockPos pos, ResourceKey<Structure> key) {
        Structure structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(key).value();
        return level.structureManager().getStructureAt(pos, structure).isValid();
    }

    private static boolean matches(int kind, BlockState state) {
        return switch (kind) {
            case 1 -> state.is(Blocks.SCULK) || state.is(Blocks.SCULK_CATALYST);
            case 2 -> state.is(Blocks.DEEPSLATE) || state.is(Blocks.TUFF);
            case 3 -> state.is(Blocks.RAIL) || state.is(Blocks.OAK_FENCE);
            case 5 -> state.is(Blocks.BUDDING_AMETHYST) || state.is(Blocks.AMETHYST_BLOCK);
            default -> false;
        };
    }

    private static void spawn(ServerLevel level, int kind, BlockPos pos) {
        AeRelicEntity relic = new AeRelicEntity(RELIC.get(), level);
        relic.setKind(kind);
        relic.setCustomName(Component.literal(NAMES[kind]));
        relic.setCustomNameVisible(true);
        relic.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        level.addFreshEntity(relic);
    }
}
