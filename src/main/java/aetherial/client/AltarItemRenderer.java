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
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import aetherial.block.AltarBlockEntity;

/**
 * The item kept in the altar floats in a slow, readable arcane orbit between visits.
 *
 * <p>The synced presentation includes the actual outcome and return, rather than resetting the pose when the
 * transaction ends. Its game-free clock also places particles, so infusion reaches the item on every client.
 */
public class AltarItemRenderer implements BlockEntityRenderer<AltarBlockEntity, AltarItemRenderer.State> {
    public static class State extends BlockEntityRenderState {
        ItemStackRenderState item = new ItemStackRenderState();
        boolean occupied;
        float phase;
        double height;
    }

    private final ItemModelResolver items;

    public AltarItemRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public AABB getRenderBoundingBox(AltarBlockEntity altar) {
        // The unit-cube default culls a raised item when the altar itself has left the camera's view.
        return new AABB(altar.getBlockPos()).expandTowards(0, 1.7, 0).inflate(.25, 0, .25);
    }

    @Override
    public void extractRenderState(AltarBlockEntity altar, State state, float partialTicks,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(altar, state, partialTicks, cameraPosition, breakProgress);
        state.occupied = !altar.item().isEmpty();
        double now = altar.getLevel().getGameTime() + partialTicks;
        var pose = altar.presentation(now);
        state.height = pose.height();
        state.phase = (float) ((now * .04 + pose.rotationOffset()) % (Math.PI * 2));
        if (state.occupied) {
            this.items.updateForTopItem(state.item, altar.item(), ItemDisplayContext.FIXED,
                altar.getLevel(), null, (int) altar.getBlockPos().asLong());
        } else {
            state.item = new ItemStackRenderState();
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.occupied) return;
        poseStack.pushPose();
        poseStack.translate(0.5, state.height, 0.5);
        poseStack.mulPose(Axis.YP.rotation(state.phase));
        poseStack.scale(0.62F, 0.62F, 0.62F);
        state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
    }
}
