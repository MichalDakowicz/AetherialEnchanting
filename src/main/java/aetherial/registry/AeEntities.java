package aetherial.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import aetherial.AetherialEnchanting;
import aetherial.essence.EssenceOrb;
import aetherial.essence.ThrownEssenceBottle;

/**
 * The mod's motes and throwable bottle.
 *
 * <p>{@link MobCategory#MISC} because a mote is not a creature: it must never count towards a mob cap, never be
 * spawned by natural spawning, and never be culled as though it were wildlife.
 */
public final class AeEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
        DeferredRegister.create(Registries.ENTITY_TYPE, AetherialEnchanting.MOD_ID);

    /**
     * Section 10's essence, as something you can see and walk into.
     *
     * <p>The size is vanilla's experience orb's, because it is the thing a player will read this as — a mote
     * that was bigger or smaller than an orb would feel like a different kind of object and invite the question
     * of what the difference means.
     *
     * <p><b>{@code clientTrackingRange} of 6 chunks and an update interval of 20</b>, both vanilla's orb
     * values. The interval is deliberately slack: a mote's position is smoothed on the client and nothing about
     * it is competitive, so sending it four times a second would be bandwidth spent on a decoration.
     */
    public static final DeferredHolder<EntityType<?>, EntityType<EssenceOrb>> ESSENCE_ORB =
        ENTITIES.register("essence_orb", () -> EntityType.Builder
            .<EssenceOrb>of(EssenceOrb::new, MobCategory.MISC)
            .sized(0.5F, 0.5F)
            .clientTrackingRange(6)
            .updateInterval(20)
            // 26.2 takes the entity's own ResourceKey, not the registry key plus an id.
            .build(ResourceKey.create(Registries.ENTITY_TYPE, AetherialEnchanting.id("essence_orb"))));

    /** Vanilla bottle dimensions and tracking so the thrown item follows the familiar arc. */
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownEssenceBottle>> THROWN_ESSENCE_BOTTLE =
        ENTITIES.register("thrown_essence_bottle", () -> EntityType.Builder
            .<ThrownEssenceBottle>of(ThrownEssenceBottle::new, MobCategory.MISC)
            .noLootTable()
            .sized(0.25F, 0.25F)
            .clientTrackingRange(4)
            .updateInterval(10)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, AetherialEnchanting.id("thrown_essence_bottle"))));

    public static final DeferredHolder<EntityType<?>, EntityType<aetherial.enchant.FrostShard>> FROST_SHARD =
        ENTITIES.register("frost_shard", () -> EntityType.Builder
            .<aetherial.enchant.FrostShard>of(aetherial.enchant.FrostShard::new, MobCategory.MISC)
            .noLootTable().sized(0.15F, 0.15F).clientTrackingRange(4).updateInterval(1)
            .build(ResourceKey.create(Registries.ENTITY_TYPE, AetherialEnchanting.id("frost_shard"))));

    private AeEntities() {}

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
    }
}
