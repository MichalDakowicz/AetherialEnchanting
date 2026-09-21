package aetherial.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import aetherial.AeColours;
import aetherial.essence.EssenceOrb;

/**
 * Draws an essence mote: vanilla's experience-orb sprite in the mod's violet.
 *
 * <p><b>Vanilla's texture rather than one of our own</b>, and that is a decision with a reason rather than
 * laziness. Essence <i>is</i> a second experience bar, so a mote should read as a sibling of an experience orb
 * at a glance and be told apart by colour, which is the same rule the tooltip already follows — the mod's
 * violet is what marks a thing as this mod's. It also means no new art has to be invented before the blocks
 * have a look, which is the trap {@code AltarScreen} avoids for the same reason.
 *
 * <p><b>Shaped after {@code ExperienceOrbRenderer}</b>, down to the sprite-sheet arithmetic: the texture is a
 * 64×64 sheet of 16×16 icons, and which icon is used is chosen from the mote's value so a big one looks big.
 * The pulse is vanilla's too — a mote breathes rather than sitting flat — but it runs between the mod's violet
 * and a <i>dimmer</i> violet, where vanilla swings its green channel. The texture is greyscale (greys from 112
 * to 255, plus three pink tones the larger icons use), so every bit of colour on a mote comes from the vertex
 * tint and nothing fights it.
 *
 * <p>Client-only by package, and reached only from {@code AetherialEnchantingClient}: a dedicated server that
 * so much as mentions this class fails to load.
 */
public class EssenceOrbRenderer extends EntityRenderer<EssenceOrb, EssenceOrbRenderer.State> {
    /**
     * <b>Note the {@code experience/} folder.</b> At 26.2 the sprite lives at
     * {@code textures/entity/experience/experience_orb.png}, not at {@code textures/entity/experience_orb.png}
     * where earlier versions kept it — and a missing texture does not throw or log, it silently draws the
     * magenta-and-black placeholder. Which is a <b>solid square</b>, and is exactly what motes looked like on
     * the first attempt. Copied from {@code ExperienceOrbRenderer.EXPERIENCE_ORB_LOCATION} rather than typed
     * from memory, which is what should have happened the first time.
     */
    private static final Identifier TEXTURE =
        Identifier.withDefaultNamespace("textures/entity/experience/experience_orb.png");

    private static final RenderType RENDER_TYPE = RenderTypes.entityTranslucentCullItemTarget(TEXTURE);

    /**
     * Smaller than an experience orb's {@code 0.3}, at the user's asking.
     *
     * <p>It also does useful work: a mote and an orb are the same sprite in different colours, and colour alone
     * is a weak distinction for something glimpsed at the edge of the screen while fighting. Being visibly
     * daintier means the two are told apart by <i>shape on screen</i> as well, which survives colourblindness
     * and a dark cave.
     */
    private static final float SCALE = 0.2F;

    /**
     * How far the pulse dims the mote at its dimmest.
     *
     * <p>A shallow swing on purpose. The mote is small and often seen against foliage or stone, and a deep
     * pulse spends half its cycle too dark to pick out — the thing it most needs to be is <i>noticed</i>.
     */
    private static final float MIN_PULSE = 0.7F;

    /** The render state. One field beyond the base: which of the sheet's icons to draw. */
    public static class State extends EntityRenderState {
        public int icon;
    }

    public EssenceOrbRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.15F;
        this.shadowStrength = 0.75F;
    }

    /**
     * Motes are lit brighter than their surroundings, exactly as experience orbs are.
     *
     * <p>Without this a scatter in a dark cave is invisible, which for a thing whose entire job is to be
     * noticed and walked into would defeat the point of having it drop at all.
     */
    @Override
    protected int getBlockLightLevel(EssenceOrb entity, BlockPos pos) {
        return Mth.clamp(super.getBlockLightLevel(entity, pos) + 7, 0, 15);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(EssenceOrb entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.icon = iconFor(entity.value());
    }

    /**
     * Which of the sheet's ten icons a mote of this size uses.
     *
     * <p>Vanilla's own thresholds, so a mote of a given worth is the same size as an experience orb of the
     * same worth and a player's existing intuition transfers.
     */
    private static int iconFor(int value) {
        if (value >= 2477) {
            return 10;
        }
        if (value >= 1237) {
            return 9;
        }
        if (value >= 617) {
            return 8;
        }
        if (value >= 307) {
            return 7;
        }
        if (value >= 149) {
            return 6;
        }
        if (value >= 73) {
            return 5;
        }
        if (value >= 37) {
            return 4;
        }
        if (value >= 17) {
            return 3;
        }
        if (value >= 7) {
            return 2;
        }
        return value >= 3 ? 1 : 0;
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();

        int icon = state.icon;
        float u0 = (icon % 4 * 16) / 64.0F;
        float u1 = (icon % 4 * 16 + 16) / 64.0F;
        float v0 = (icon / 4 * 16) / 64.0F;
        float v1 = (icon / 4 * 16 + 16) / 64.0F;

        // The pulse scales all three channels by one factor, which is the only way to breathe without moving
        // the hue. The first version claimed to do this and did the opposite: it lerped each channel towards
        // 255, which is a wash towards white -- so the bright phase of #B27BFF came out (209, 176, 255), a
        // near-grey lavender that read as vanilla's own orb rather than as this mod's violet. Desaturating and
        // dimming are not the same operation, and only one of them keeps a colour recognisable.
        float phase = state.ageInTicks / 2.0F;
        float pulse = MIN_PULSE + (1.0F - MIN_PULSE) * (Mth.sin(phase) + 1.0F) * 0.5F;
        int red = channel(AeColours.AETHERIAL >> 16, pulse);
        int green = channel(AeColours.AETHERIAL >> 8, pulse);
        int blue = channel(AeColours.AETHERIAL, pulse);

        poseStack.translate(0.0F, 0.1F, 0.0F);
        poseStack.mulPose(camera.orientation);
        poseStack.scale(SCALE, SCALE, SCALE);

        collector.submitCustomGeometry(poseStack, RENDER_TYPE, (pose, buffer) -> {
            vertex(buffer, pose, -0.5F, -0.25F, red, green, blue, u0, v1, state.lightCoords);
            vertex(buffer, pose, 0.5F, -0.25F, red, green, blue, u1, v1, state.lightCoords);
            vertex(buffer, pose, 0.5F, 0.75F, red, green, blue, u1, v0, state.lightCoords);
            vertex(buffer, pose, -0.5F, 0.75F, red, green, blue, u0, v0, state.lightCoords);
        });

        poseStack.popPose();
        super.submit(state, poseStack, collector, camera);
    }

    /**
     * One colour channel of the mod's violet, dimmed by {@code pulse}.
     *
     * <p>A plain multiply, so the ratio between the three channels never changes and the hue is therefore
     * fixed. Anything that moves the channels by different amounts — lerping towards white, adding a constant,
     * clamping one of them — changes the colour rather than its brightness, which is the mistake this replaced.
     */
    private static int channel(int shifted, float pulse) {
        return Math.clamp(Math.round((shifted & 0xFF) * pulse), 0, 255);
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, float x, float y,
                               int red, int green, int blue, float u, float v, int lightCoords) {
        buffer.addVertex(pose, x, y, 0.0F)
            .setColor(red, green, blue, 200)
            .setUv(u, v)
            .setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(lightCoords)
            .setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
