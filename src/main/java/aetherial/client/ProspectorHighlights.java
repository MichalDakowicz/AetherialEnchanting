package aetherial.client;

import java.util.List;
import java.util.Optional;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;

import aetherial.AetherialEnchanting;
import aetherial.enchant.LandmarkDashes;
import aetherial.enchant.ProspectorRules;
import aetherial.network.ProspectorRevealPayload;

/** Local outlines from one expiring server snapshot; false and real ores intentionally look identical. */
public final class ProspectorHighlights {
    private static final ContextKey<List<BlockPos>> ORES = new ContextKey<>(AetherialEnchanting.id("prospector_ores"));
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
        .withLocation(AetherialEnchanting.id("pipeline/prospector_outline"))
        .withDepthStencilState(Optional.empty()).withCull(false).build();
    private static final RenderType OUTLINE = RenderType.create("aetherial_prospector_outline",
        RenderSetup.builder(PIPELINE).createRenderSetup());
    private static ClientLevel sourceLevel;
    private static ProspectorRevealPayload active;

    private ProspectorHighlights() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterRenderPipelinesEvent event) -> event.registerPipeline(PIPELINE));
        modBus.addListener((RegisterClientPayloadHandlersEvent event) -> event.register(
            ProspectorRevealPayload.TYPE, (payload, context) -> receive(payload)));
        NeoForge.EVENT_BUS.addListener(ProspectorHighlights::extract);
        NeoForge.EVENT_BUS.addListener(ProspectorHighlights::submit);
    }

    private static void receive(ProspectorRevealPayload payload) {
        sourceLevel = Minecraft.getInstance().level;
        active = payload;
    }

    private static void extract(ExtractLevelRenderStateEvent event) {
        Minecraft client = Minecraft.getInstance();
        if (active == null) return;
        if (sourceLevel != client.level || sourceLevel != event.getLevel()
                || !active.dimension().equals(event.getLevel().dimension().identifier())
                || !ProspectorRules.active(event.getLevel().getGameTime(), active.until())) {
            active = null;
            sourceLevel = null;
            return;
        }
        if (client.player != null && !client.player.isSpectator() && !client.gui.hud.isHidden()) {
            event.getRenderState().setRenderData(ORES, active.positions());
        }
    }

    private static void submit(SubmitCustomGeometryEvent event) {
        List<BlockPos> positions = event.getLevelRenderState().getRenderData(ORES);
        if (positions == null || positions.isEmpty()) return;
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        float width = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
        event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(), OUTLINE, (pose, buffer) -> {
            for (BlockPos position : positions) {
                Vec3 center = Vec3.atCenterOf(position).subtract(camera);
                LandmarkDashes.cubeEdges(.505, 1, (x1, y1, z1, x2, y2, z2) -> line(pose, buffer,
                    center.x + x1, center.y + y1, center.z + z1,
                    center.x + x2, center.y + y2, center.z + z2, width));
            }
        });
    }

    private static void line(PoseStack.Pose pose, VertexConsumer buffer, double x1, double y1, double z1,
                             double x2, double y2, double z2, float width) {
        double length = Math.sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1) + (z2 - z1) * (z2 - z1));
        float nx = (float)((x2 - x1) / length), ny = (float)((y2 - y1) / length), nz = (float)((z2 - z1) / length);
        buffer.addVertex(pose, (float)x1, (float)y1, (float)z1)
            .setColor(0xFFFFE38E).setNormal(pose, nx, ny, nz).setLineWidth(width);
        buffer.addVertex(pose, (float)x2, (float)y2, (float)z2)
            .setColor(0xFFFFE38E).setNormal(pose, nx, ny, nz).setLineWidth(width);
    }
}
