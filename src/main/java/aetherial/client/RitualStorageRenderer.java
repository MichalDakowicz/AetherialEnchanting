package aetherial.client;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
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

import aetherial.block.RitualStorageBlockEntity;

/** Draws stocked reagents on the lid and the in-flight stacks along their light trails. */
public class RitualStorageRenderer implements BlockEntityRenderer<RitualStorageBlockEntity, RitualStorageRenderer.State> {
    public static class State extends BlockEntityRenderState {
        final List<ItemStackRenderState> stock = new ArrayList<>();
        final List<ItemStackRenderState> flying = new ArrayList<>();
        final List<Vec3> positions = new ArrayList<>();
    }

    private final ItemModelResolver items;

    public RitualStorageRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.itemModelResolver();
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
        for (int slot = 0; slot < RitualStorageBlockEntity.PHYSICAL_SLOT_COUNT; slot++) {
            ItemStackRenderState item = new ItemStackRenderState();
            var stack = storage.storedAt(slot);
            if (!stack.isEmpty()) {
                this.items.updateForTopItem(item, stack, ItemDisplayContext.FIXED,
                    storage.getLevel(), null, slot);
            }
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
        for (int slot = 0; slot < state.stock.size(); slot++) {
            int category = slot / RitualStorageBlockEntity.SLOTS_PER_CATEGORY;
            int withinCategory = slot % RitualStorageBlockEntity.SLOTS_PER_CATEGORY;
            poseStack.pushPose();
            poseStack.translate((category % 2 == 0 ? 0.27 : 0.73)
                    + (withinCategory % 2 == 0 ? -0.09 : 0.09),
                1.05,
                (category < 2 ? 0.27 : 0.73) + (withinCategory < 2 ? -0.09 : 0.09));
            poseStack.scale(0.18F, 0.18F, 0.18F);
            state.stock.get(slot).submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
        for (int index = 0; index < state.flying.size(); index++) {
            Vec3 point = state.positions.get(index);
            poseStack.pushPose();
            poseStack.translate(point.x, point.y, point.z);
            poseStack.scale(0.5F, 0.5F, 0.5F);
            state.flying.get(index).submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }
}
