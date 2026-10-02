package aetherial.artifact.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import aetherial.artifact.AeArtifactEncounters;
import aetherial.artifact.AeArtifacts;
import aetherial.artifact.AeRelicEntity;

/** A floating reward silhouette that becomes a dim empty shell after the shared claim. */
public final class AeRelicRenderer extends EntityRenderer<AeRelicEntity, AeRelicRenderer.State> {
    public static final class State extends EntityRenderState {
        ItemStackRenderState item = new ItemStackRenderState();
        ItemStackRenderState mote = new ItemStackRenderState();
        boolean claimed;
        boolean quiet;
        float motePhase;
    }

    private final ItemModelResolver items;

    public AeRelicRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemModelResolver();
        this.shadowRadius = 0.35F;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(AeRelicEntity relic, State state, float partialTicks) {
        super.extractRenderState(relic, state, partialTicks);
        state.claimed = relic.claimed();
        state.quiet = relic.kind() == 2;
        state.motePhase = relic.motePhase();
        this.items.updateForTopItem(state.item,
            new ItemStack(state.claimed ? Items.CRACKED_STONE_BRICKS
                : AeArtifacts.item(AeArtifactEncounters.REWARDS[relic.kind()])),
            ItemDisplayContext.FIXED, relic.level(), null, relic.getId());
        if (state.quiet) this.items.updateForTopItem(state.mote, new ItemStack(Items.AMETHYST_SHARD),
            ItemDisplayContext.FIXED, relic.level(), null, relic.getId() + 1);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0, .65 + Math.sin(state.ageInTicks * .09) * .08, 0);
        poseStack.mulPose(camera.orientation);
        poseStack.scale(state.claimed ? .45F : .8F, state.claimed ? .45F : .8F,
            state.claimed ? .45F : .8F);
        state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
        poseStack.popPose();
        if (state.quiet && !state.claimed) {
            for (int i = 0; i < 3; i++) {
                double angle = state.motePhase + i * Math.PI * 2 / 3;
                poseStack.pushPose();
                poseStack.translate(Math.cos(angle) * .62, .52 + Math.sin(state.motePhase + i) * .09,
                    Math.sin(angle) * .62);
                poseStack.mulPose(camera.orientation);
                poseStack.scale(.18F, .18F, .18F);
                state.mote.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
                poseStack.popPose();
            }
        }
        super.submit(state, poseStack, collector, camera);
    }
}
