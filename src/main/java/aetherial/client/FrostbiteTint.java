package aetherial.client;

import com.google.common.reflect.TypeToken;
import aetherial.AetherialEnchanting;
import aetherial.enchant.FrostbiteColors;
import aetherial.registry.AeAttachments;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** Tint native model submissions without adding geometry or replacing the mob's texture. */
public final class FrostbiteTint {
    private static final ContextKey<Float> COVERAGE = new ContextKey<>(AetherialEnchanting.id("frostbite_coverage"));

    private FrostbiteTint() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(FrostbiteTint::registerStates);
    }

    private static void registerStates(RegisterRenderStateModifiersEvent event) {
        // EntityRenderer also covers special mob renderers such as the dragon, which bypass the living
        // renderer base class. The server only attaches this clock after a real Frostbite hit.
        event.registerEntityModifier(new TypeToken<EntityRenderer<Entity, EntityRenderState>>() {},
            (entity, state) -> state.setRenderData(COVERAGE,
                entity.hasData(AeAttachments.FROSTBITE_VISUAL)
                    ? entity.getData(AeAttachments.FROSTBITE_VISUAL)
                        .coverage(entity.level().getGameTime() + state.partialTick) : 0.0F));
    }

    public static int overlay(int original, Object modelState) {
        if (!(modelState instanceof EntityRenderState state)) return original;
        Float coverage = state.getRenderData(COVERAGE);
        return coverage == null ? original : FrostbiteColors.coordinates(original, coverage);
    }
}
