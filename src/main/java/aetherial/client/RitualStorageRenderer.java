package aetherial.client;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import aetherial.block.RitualStorageBlockEntity;
import aetherial.block.RitualStorageBlock;

/** Actual item sprites and total stock on adaptive front fields; offerings depart through the open center. */
public class RitualStorageRenderer implements BlockEntityRenderer<RitualStorageBlockEntity, RitualStorageRenderer.State> {
    private static final Identifier PANEL = Identifier.fromNamespaceAndPath("aetherial",
        "textures/block/ritual_drawer_panel.png");

    public static class State extends BlockEntityRenderState {
        final List<ItemStackRenderState> stock = new ArrayList<>();
        final List<ItemStackRenderState> flying = new ArrayList<>();
        final List<Vec3> positions = new ArrayList<>();
        List<RitualDrawerLayout.Field> fields = List.of();
        Direction facing = Direction.NORTH;
    }

    private final ItemModelResolver items;
    private final Font font;

    public RitualStorageRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.itemModelResolver();
        this.font = context.font();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(RitualStorageBlockEntity storage, State state, float partialTicks,
                                   Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(storage, state, partialTicks, cameraPosition, breakProgress);
        state.stock.clear();
        state.flying.clear();
        state.positions.clear();
        state.fields = RitualDrawerLayout.fields(storage.displayStockCounts());
        state.facing = storage.getBlockState().getValue(RitualStorageBlock.FACING);
        for (var field : state.fields) {
            ItemStackRenderState item = new ItemStackRenderState();
            // Resolve the real item instead of packing miniature symbols into the block's 16px texture.
            this.items.updateForTopItem(item, storage.stored(field.category()), ItemDisplayContext.FIXED,
                storage.getLevel(), null, field.category());
            state.stock.add(item);
        }
        double time = storage.getLevel().getGameTime() + partialTicks;
        for (var flight : storage.flights()) {
            if (time < flight.startsAt() || time > flight.startsAt() + RitualStorageBlockEntity.FLIGHT_TICKS) continue;
            ItemStackRenderState item = new ItemStackRenderState();
            this.items.updateForTopItem(item,
                storage.stored(flight.slot()).copyWithCount(flight.count()),
                ItemDisplayContext.FIXED, storage.getLevel(), null, flight.slot());
            state.flying.add(item);
            state.positions.add(RitualStorageBlockEntity.flightPosition(storage.getBlockPos(), flight, time)
                .subtract(Vec3.atLowerCornerOf(storage.getBlockPos())));
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        poseStack.pushPose();
        poseStack.translate(0.5, 0, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(switch (state.facing) {
            case NORTH -> 180;
            case EAST -> 90;
            case WEST -> 270;
            default -> 0;
        }));
        poseStack.translate(-0.5, 0, 7.0 / 16.0 + 0.003);
        for (int index = 0; index < state.fields.size(); index++) {
            var field = state.fields.get(index);
            this.submitPanel(field, state.lightCoords, poseStack, collector);
            poseStack.pushPose();
            poseStack.translate(field.x() / 16.0, (field.y() + field.height() * 0.13) / 16.0, 0.014);
            float scale = (float) (Math.min(field.width() * 0.60, field.height() * 0.55) / 16.0);
            poseStack.scale(scale, scale, scale);
            state.stock.get(index).submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();

            String count = Integer.toString(field.count());
            float textScale = (float) Math.min(field.width() * 0.72 / 16.0 / this.font.width(count),
                field.height() * 0.16 / 16.0 / 9.0);
            poseStack.pushPose();
            poseStack.translate(field.x() / 16.0, (field.y() - field.height() * 0.23) / 16.0, 0.026);
            poseStack.scale(textScale, -textScale, textScale);
            collector.submitText(poseStack, -this.font.width(count) / 2.0F, 0,
                Component.literal(count).getVisualOrderText(), false, Font.DisplayMode.NORMAL,
                state.lightCoords, 0xFFE2D8F0, 0, 0);
            poseStack.popPose();
        }
        poseStack.popPose();
        for (int index = 0; index < state.flying.size(); index++) {
            Vec3 point = state.positions.get(index);
            poseStack.pushPose();
            poseStack.translate(point.x, point.y, point.z);
            poseStack.scale(0.5F, 0.5F, 0.5F);
            state.flying.get(index).submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }

    private void submitPanel(RitualDrawerLayout.Field field, int light, PoseStack poseStack,
                             SubmitNodeCollector collector) {
        float x0 = (float) ((field.x() - field.width() / 2.0 + 0.2) / 16.0);
        float x1 = (float) ((field.x() + field.width() / 2.0 - 0.2) / 16.0);
        float y0 = (float) ((field.y() - field.height() / 2.0 + 0.2) / 16.0);
        float y1 = (float) ((field.y() + field.height() / 2.0 - 0.2) / 16.0);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(PANEL), (pose, vertices) -> {
            vertex(vertices, pose, x0, y0, 0, 1, light);
            vertex(vertices, pose, x1, y0, 1, 1, light);
            vertex(vertices, pose, x1, y1, 1, 0, light);
            vertex(vertices, pose, x0, y1, 0, 0, light);
        });
    }

    private static void vertex(VertexConsumer vertices, PoseStack.Pose pose, float x, float y,
                               float u, float v, int light) {
        vertices.addVertex(pose, x, y, 0).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(light).setNormal(pose, 0, 0, 1);
    }
}
