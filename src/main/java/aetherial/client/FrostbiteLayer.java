package aetherial.client;

import com.google.common.reflect.TypeToken;
import com.mojang.blaze3d.vertex.PoseStack;
import aetherial.AetherialEnchanting;
import aetherial.registry.AeAttachments;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/** Vanilla ice on the original animated zombie model, progressively blended from a synchronized clock. */
public final class FrostbiteLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>>
        extends RenderLayer<S, M> {
    private static final Identifier ICE = Identifier.withDefaultNamespace("textures/block/ice.png");
    private static final ContextKey<Float> COVERAGE = new ContextKey<>(AetherialEnchanting.id("frostbite_coverage"));

    private FrostbiteLayer(RenderLayerParent<S, M> parent) {
        super(parent);
    }

    public static void register(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.AddLayers event) -> addLayers(event));
        modBus.addListener((RegisterRenderStateModifiersEvent event) -> registerStates(event));
    }

    private static void registerStates(RegisterRenderStateModifiersEvent event) {
        event.registerEntityModifier(new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {},
            (entity, state) -> state.setRenderData(COVERAGE,
                entity instanceof Zombie && entity.hasData(AeAttachments.FROSTBITE_VISUAL)
                    ? entity.getData(AeAttachments.FROSTBITE_VISUAL)
                        .coverage(entity.level().getGameTime() + state.partialTick) : 0.0F));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void addLayers(EntityRenderersEvent.AddLayers event) {
        // The extraction gate limits the effect to Zombie subclasses while preserving every renderer's
        // own model (including drowned, husks, villagers, babies and third-party replacement renderers).
        for (var type : event.getEntityTypes()) {
            var renderer = event.getRenderer(type);
            if (renderer instanceof LivingEntityRenderer living) living.addLayer(new FrostbiteLayer(living));
        }
    }

    @Override
    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, S state, float yRot, float xRot) {
        Float amount = state.getRenderData(COVERAGE);
        if (amount == null || amount <= 0.0F || state.isInvisible) return;
        int tint = (Math.clamp(Math.round(amount * 255.0F), 0, 255) << 24) | 0xFFFFFF;
        poseStack.pushPose();
        poseStack.scale(1.002F, 1.002F, 1.002F);
        collector.order(2).submitModel(this.getParentModel(), state, poseStack,
            RenderTypes.entityTranslucent(ICE), light, OverlayTexture.NO_OVERLAY,
            tint, null, state.outlineColor, null);
        poseStack.popPose();
    }
}
