package aetherial.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import aetherial.enchant.FrostShard;

/** Small crystalline geometry textured with vanilla ice, oriented along the actual projectile flight. */
public final class FrostShardRenderer extends EntityRenderer<FrostShard, FrostShardRenderer.State> {
    private static final Identifier ICE = Identifier.withDefaultNamespace("textures/block/ice.png");

    public static final class State extends EntityRenderState {
        float yaw;
        float pitch;
    }

    public FrostShardRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FrostShard shard, State state, float partialTick) {
        super.extractRenderState(shard, state, partialTick);
        state.yaw = Mth.rotLerp(partialTick, shard.yRotO, shard.getYRot());
        state.pitch = Mth.rotLerp(partialTick, shard.xRotO, shard.getXRot());
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(state.yaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(-state.pitch));
        poseStack.mulPose(Axis.ZP.rotationDegrees(state.ageInTicks * 19.0F));
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(ICE), (pose, vertices) -> {
            // Four joined triangular faces make a thin ice crystal, not a camera-facing particle sheet.
            // Duplicate each final corner because the native entity render type consumes quads.
            face(vertices, pose, -0.07F, 0.0F, 0.0F, 0.0F, 0.07F, 0.0F, state.lightCoords);
            face(vertices, pose, 0.0F, 0.07F, 0.0F, 0.07F, 0.0F, 0.0F, state.lightCoords);
            face(vertices, pose, 0.07F, 0.0F, 0.0F, 0.0F, -0.07F, 0.0F, state.lightCoords);
            face(vertices, pose, 0.0F, -0.07F, 0.0F, -0.07F, 0.0F, 0.0F, state.lightCoords);
        });
        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    private static void face(VertexConsumer out, PoseStack.Pose pose, float ax, float ay, float az,
                             float bx, float by, float bz, int light) {
        vertex(out, pose, ax, ay, az - 0.14F, 0.0F, 1.0F, light);
        vertex(out, pose, bx, by, bz - 0.14F, 1.0F, 1.0F, light);
        vertex(out, pose, 0.0F, 0.0F, 0.24F, 0.5F, 0.0F, light);
        vertex(out, pose, 0.0F, 0.0F, 0.24F, 0.5F, 0.0F, light);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z,
                               float u, float v, int light) {
        out.addVertex(pose, x, y, z).setColor(200, 237, 255, 255).setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
