package aetherial.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.material.FogType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Vector3f;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.VisionSight;
import aetherial.registry.AeDataComponents;

/** Client-only rendering changes driven by Vision's worn helmet and its synced blackout expiry. */
public final class VisionClientEffects {
    /** Positive but below lightmap precision; zero would make vanilla's gamma helper divide by zero. */
    private static final Vector3f BLACKOUT_AMBIENT = new Vector3f(0.000_001F, 0.000_001F, 0.000_001F);

    private VisionClientEffects() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(VisionClientEffects::onRenderFog);
        gameBus.addListener(VisionClientEffects::onComputeFogColor);
    }

    private static void onRenderFog(ViewportEvent.RenderFog event) {
        Sight sight = currentSight();
        if (sight.blackout()) {
            // A short black environmental range makes the consequence readable even when the wearer is in water.
            event.setNearPlaneDistance(0.0F);
            event.setFarPlaneDistance(0.1F);
            return;
        }

        if (sight.level() > 0 && event.getType() == FogType.WATER) {
            // Copying the render-distance end erased the underwater depth cue; extend only the environmental far
            // plane by its own range and cap it there, leaving vanilla's near plane, water color and ambience alone.
            var fog = event.getFogData();
            event.setFarPlaneDistance(VisionSight.underwaterFarPlane(fog.environmentalEnd, fog.renderDistanceEnd));
        }
    }

    private static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        if (currentSight().blackout()) {
            event.setRed(0.0F);
            event.setGreen(0.0F);
            event.setBlue(0.0F);
        }
    }

    /** Called by the client-only mixin after vanilla has built its lightmap state. */
    public static void applyLightmap(LightmapRenderState state) {
        Sight sight = currentSight();
        if (sight.blackout()) {
            // The blackout must beat both the enchantment and any night-vision potion the player already had.
            // Vanilla's lightmap shader's brightness field is a gamma blend, not an exposure multiplier. Zero
            // the actual light contributions instead; keep ambient a tiny positive value for its gamma helper.
            state.blockFactor = 0.0F;
            state.skyFactor = 0.0F;
            state.nightVisionEffectIntensity = 0.0F;
            state.darknessEffectScale = 0.0F;
            state.ambientColor = BLACKOUT_AMBIENT;
        } else if (VisionSight.hasDarkVision(sight.level())) {
            // Keep the existing blend when a potion or conduit already gives stronger sight; Vision contributes
            // only its floor rather than replacing a vanilla benefit.
            state.nightVisionEffectIntensity = VisionSight.darkVisionIntensity(state.nightVisionEffectIntensity);
        }
    }

    private static Sight currentSight() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return Sight.NONE;
        }

        ItemStack helmet = minecraft.player.getItemBySlot(EquipmentSlot.HEAD);
        ItemEnchantments enchantments = helmet.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        int level = 0;
        for (Holder<Enchantment> enchantment : enchantments.keySet()) {
            if (enchantment.is(AeEnchantments.VISION)) {
                level = enchantments.getLevel(enchantment);
                break;
            }
        }

        long expiry = helmet.getOrDefault(AeDataComponents.VISION_BLACKOUT_UNTIL.get(), Long.MIN_VALUE);
        return new Sight(level, VisionSight.blackoutActive(expiry, minecraft.level.getGameTime()));
    }

    private record Sight(int level, boolean blackout) {
        private static final Sight NONE = new Sight(0, false);
    }
}
