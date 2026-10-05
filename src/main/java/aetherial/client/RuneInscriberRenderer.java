package aetherial.client;

import aetherial.block.RuneInscriberBlockEntity;
import aetherial.ritual.RitualChoreography;
import aetherial.ritual.RunePresentation;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The physical carrier circles the raised target, then shrinks into its successfully infused result. */
public final class RuneInscriberRenderer implements BlockEntityRenderer<RuneInscriberBlockEntity, RuneInscriberRenderer.State> {
    public static final class State extends BlockEntityRenderState {
        final ItemStackRenderState item = new ItemStackRenderState();
        final ItemStackRenderState rune = new ItemStackRenderState();
        boolean occupied;
        boolean hasRune;
        float phase;
        double height;
        RunePresentation.Orbit orbit = new RunePresentation.Orbit(.45, -.12, 0, 1);
    }
    private final ItemModelResolver items;
    public RuneInscriberRenderer(BlockEntityRendererProvider.Context context) { this.items = context.itemModelResolver(); }

    @Override public State createRenderState() { return new State(); }
    @Override public AABB getRenderBoundingBox(RuneInscriberBlockEntity entity) {
        return new AABB(entity.getBlockPos()).expandTowards(0, 2, 0).inflate(1.4, 0, 1.4);
    }

    @Override public void extractRenderState(RuneInscriberBlockEntity entity, State state, float partialTicks,
            Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(entity, state, partialTicks, cameraPosition, breakProgress);
        double now = entity.getLevel().getGameTime() + partialTicks;
        var pose = entity.presentation(now);
        state.height = pose.height();
        state.phase = (float) ((now * .04 + pose.rotationOffset()) % (Math.PI * 2));
        state.occupied = !entity.item().isEmpty();
        if (state.occupied) this.items.updateForTopItem(state.item, entity.item(), ItemDisplayContext.FIXED,
            entity.getLevel(), null, (int) entity.getBlockPos().asLong());
        var work = entity.showing();
        var ending = entity.ending();
        var rune = work == null ? entity.inputs().getItem(1) : work.rune();
        state.orbit = work == null ? new RunePresentation.Orbit(.45, -.12, 0, 1)
            : RunePresentation.orbit(ending == null ? now - work.startedAt() : ending.resolvedAt() - work.startedAt(),
                ending == null ? -1 : now - ending.resolvedAt(), work.timing(),
                ending != null && ending.resolution() == RitualChoreography.Resolution.SUCCESS);
        state.hasRune = !rune.isEmpty() && state.orbit.scale() > .001;
        if (state.hasRune) this.items.updateForTopItem(state.rune, rune, ItemDisplayContext.FIXED,
            entity.getLevel(), null, (int) entity.getBlockPos().asLong() + 1);
    }

    @Override public void submit(State state, PoseStack stack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.occupied) {
            stack.pushPose();
            stack.translate(.5, state.height, .5);
            stack.mulPose(Axis.YP.rotation(state.phase));
            stack.scale(.62F, .62F, .62F);
            state.item.submit(stack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            stack.popPose();
        }
        if (state.hasRune) {
            stack.pushPose();
            stack.translate(.5 + state.orbit.x(), state.height + state.orbit.y(), .5 + state.orbit.z());
            stack.mulPose(Axis.YP.rotation(-state.phase));
            float scale = (float) (.38 * state.orbit.scale());
            stack.scale(scale, scale, scale);
            state.rune.submit(stack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            stack.popPose();
        }
    }
}
