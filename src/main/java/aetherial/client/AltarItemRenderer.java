package aetherial.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import aetherial.block.AltarBlockEntity;

/**
 * The item kept in the altar floats in a slow, readable arcane orbit between visits.
 *
 * <p><b>During a ritual it rises and spins up</b>, easing towards the top of its climb as the result nears — the
 * half of section 3's "the item floating and turning" that a particle cannot carry. Driven by the ritual's synced
 * start tick and partial ticks, so it is smooth on every client and costs the server nothing per frame.
 */
public class AltarItemRenderer implements BlockEntityRenderer<AltarBlockEntity, AltarItemRenderer.State> {
    public static class State extends BlockEntityRenderState {
        ItemStackRenderState item = new ItemStackRenderState();
        boolean occupied;
        float phase;
        /** How far through a ritual the altar is, or zero when none is running. */
        float ritual;
        RitualTraceRenderer.Frames traces;
    }

    private final ItemModelResolver items;
    private final RitualTraceRenderer traces = new RitualTraceRenderer();

    public AltarItemRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(AltarBlockEntity altar, State state, float partialTicks,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(altar, state, partialTicks, cameraPosition, breakProgress);
        state.occupied = !altar.item().isEmpty();
        state.traces = this.traces.extract(altar, partialTicks);
        double now = altar.getLevel().getGameTime() + partialTicks;
        AltarBlockEntity.Showing showing = altar.showing();
        state.ritual = showing == null ? 0.0F : showing.kind().progress(now - showing.startedAt());
        // The spin accelerates with the square of progress, so the phase is its integral rather than a rate
        // times the clock -- a rate that jumped would make the item snap round when a ritual began.
        double spun = showing == null ? 0.0
            : Math.pow(state.ritual, 3) * showing.kind().durationTicks() * 0.045;
        state.phase = (float) (now * 0.04 + spun);
        if (state.occupied) {
            this.items.updateForTopItem(state.item, altar.item(), ItemDisplayContext.FIXED,
                altar.getLevel(), null, (int) altar.getBlockPos().asLong());
        } else {
            state.item = new ItemStackRenderState();
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.traces != null) {
            poseStack.pushPose();
            poseStack.translate(.5, 1.55, .5);
            this.traces.performRenderPass(state.traces.operation(), poseStack, collector, camera);
            if (state.traces.motif() != null) {
                this.traces.performRenderPass(state.traces.motif(), poseStack, collector, camera);
            }
            poseStack.popPose();
        }
        if (!state.occupied) return;
        poseStack.pushPose();
        double rise = 0.45 * Math.sin(state.ritual * Math.PI / 2);
        poseStack.translate(0.5, 1.18 + rise + Math.sin(state.phase * 2) * 0.045, 0.5);
        poseStack.mulPose(Axis.YP.rotation(state.phase));
        poseStack.scale(0.62F, 0.62F, 0.62F);
        state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
}
