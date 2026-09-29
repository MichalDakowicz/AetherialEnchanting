package aetherial.client;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ChargedProjectiles;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.common.NeoForge;

import aetherial.AeColours;
import aetherial.AetherialEnchanting;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePearlshot;
import aetherial.enchant.LandmarkPrediction;
import aetherial.enchant.PullbackPower;

/**
 * Landmark's marker: a small outline at the point {@link LandmarkPrediction} says the shot being aimed would first
 * strike, drawn for the shooter alone.
 *
 * <p><b>Worked out again every frame, and stored nowhere.</b> The prediction runs in the level's render-state
 * extraction and lives only in that frame's state, which the game wipes before the next one. So the marker follows
 * the crosshair at frame rate rather than at tick rate, grows with the draw, and is simply not there on the first
 * frame after the shot leaves — the user's rule is an aiming preview, not a mark left where the shot landed, and a
 * marker with no memory cannot linger. It also makes "shooter only" free: nothing is sent, so nothing reaches
 * anyone else's client.
 *
 * <p>The extract/submit split is the 26.2 renderer's, not a choice: {@code SubmitCustomGeometryEvent} may only read
 * what {@code ExtractLevelRenderStateEvent} put on the {@code LevelRenderState}, so the world is queried in the
 * first and only drawn in the second.
 */
public final class LandmarkPreview {
    private static final ContextKey<Vec3> MARKER = new ContextKey<>(AetherialEnchanting.id("landmark_marker"));

    /**
     * A half-block cube centred on the impact point. Centred rather than resting on the surface because the
     * prediction knows the point and not which face it is on; half of the cube stands proud of whatever was struck,
     * wall, floor or mob, which is enough to find it at a distance. Built once, since it never changes.
     */
    private static final VoxelShape MARKER_SHAPE = Shapes.box(-0.25, -0.25, -0.25, 0.25, 0.25, 0.25);

    /** {@code BowItem.releaseUsing} fires nothing below this power, which a draw reaches on its third tick. */
    private static final float MINIMUM_BOW_POWER = 0.1F;

    /** {@code CrossbowItem}'s private shot speeds; a firework anywhere in the load slows the whole volley. */
    private static final float CROSSBOW_ARROW_POWER = 3.15F;
    private static final float CROSSBOW_FIREWORK_POWER = 1.6F;

    private LandmarkPreview() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(LandmarkPreview::extract);
        NeoForge.EVENT_BUS.addListener(LandmarkPreview::submit);
    }

    private static void extract(ExtractLevelRenderStateEvent event) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        // Hidden with the HUD, as the Pullback meter is: F1 is how a player asks for an unmarked view.
        if (player == null || player.level() != event.getLevel() || player.isSpectator()
                || client.gui.hud.isHidden() || client.gui.screen() != null) {
            return;
        }
        ItemStack weapon = aimedWeapon(player);
        if (weapon.isEmpty() || level(player, weapon, AeEnchantments.LANDMARK) <= 0) {
            return;
        }
        boolean bow = weapon.getItem() instanceof BowItem;
        boolean pearl = AePearlshot.active(player, weapon);
        Float speed = bow ? bowSpeed(player, weapon, pearl) : crossbowSpeed(player, weapon);
        if (speed == null) {
            return;
        }
        // The tag as well as the level, because that is ProjectileBubblestreamMixin's own test: a weapon outside
        // the tag that carries the enchantment anyway fires ordinary arrows, and the marker must say so.
        boolean bubblestream = weapon.is(AeEnchantments.BUBBLESTREAM_ENCHANTABLE)
            && level(player, weapon, AeEnchantments.BUBBLESTREAM) > 0;
        Vec3 impact = LandmarkPrediction.firstImpact(event.getLevel(), player, speed, pearl, bubblestream, bow);
        if (impact != null) {
            event.getRenderState().setRenderData(MARKER, impact);
        }
    }

    private static void submit(SubmitCustomGeometryEvent event) {
        Vec3 impact = event.getLevelRenderState().getRenderData(MARKER);
        if (impact == null) {
            return;
        }
        // Camera-relative, as vanilla's own block outline is drawn: the pose stack here starts at the camera.
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(impact.x - camera.x, impact.y - camera.y, impact.z - camera.z);
        // The block outline's line width, so the marker reads as the same kind of line at any window size, and
        // the mod's own violet, so it cannot be mistaken for vanilla's black selection box sitting next to it.
        float width = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
        event.getSubmitNodeCollector().submitShapeOutline(pose, MARKER_SHAPE, RenderTypes.lines(),
            AeColours.opaque(AeColours.AETHERIAL), width, false);
        pose.popPose();
    }

    /**
     * The weapon a release or a click would fire now: whatever is being drawn or charged, else a loaded crossbow,
     * main hand first because that is the hand a click tries first.
     */
    private static ItemStack aimedWeapon(LocalPlayer player) {
        if (player.isUsingItem()) {
            ItemStack used = player.getUseItem();
            return used.getItem() instanceof BowItem || used.getItem() instanceof CrossbowItem
                ? used : ItemStack.EMPTY;
        }
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(main)) {
            return main;
        }
        ItemStack off = player.getOffhandItem();
        return off.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(off) ? off : ItemStack.EMPTY;
    }

    /**
     * The speed {@code BowItem.releaseUsing} would launch at if released this tick, or {@code null} if it would
     * launch nothing.
     *
     * <p>The whole held ticks, not the fractional ones the Pullback meter animates by: the release counts whole
     * ticks, and the marker is a promise about the release. Pullback is applied as its mixin applies it, to pearls
     * as well as arrows, so an overdrawn shot's marker walks outward through the extra second.
     */
    private static @Nullable Float bowSpeed(LocalPlayer player, ItemStack bow, boolean pearl) {
        if (player.getProjectile(bow).isEmpty() || pearl && !AePearlshot.hasArrow(player)) {
            return null;
        }
        int heldTicks = player.getTicksUsingItem();
        float power = BowItem.getPowerForTime(heldTicks);
        if (power < MINIMUM_BOW_POWER) {
            return null;
        }
        return power * 3.0F * PullbackPower.multiplier(level(player, bow, AeEnchantments.PULLBACK), heldTicks);
    }

    /**
     * The speed {@code CrossbowItem.use} would shoot the load at, or {@code null} when nothing on the path is ours
     * to mark.
     *
     * <p>A crossbow still charging is previewed with what it will load, which is what {@code getProjectile} hands
     * the charge. A load without an arrow in it has no marker: fireworks fly their own way, and Pearlshot adds its
     * pearl only to a volley that carries an arrow.
     */
    private static @Nullable Float crossbowSpeed(LocalPlayer player, ItemStack crossbow) {
        ChargedProjectiles charged = crossbow.getOrDefault(DataComponents.CHARGED_PROJECTILES,
            ChargedProjectiles.EMPTY);
        if (charged.isEmpty()) {
            return player.getProjectile(crossbow).is(ItemTags.ARROWS) ? CROSSBOW_ARROW_POWER : null;
        }
        if (charged.itemCopies().stream().noneMatch(stack -> stack.is(ItemTags.ARROWS))) {
            return null;
        }
        return charged.contains(Items.FIREWORK_ROCKET) ? CROSSBOW_FIREWORK_POWER : CROSSBOW_ARROW_POWER;
    }

    private static int level(LocalPlayer player, ItemStack weapon, ResourceKey<Enchantment> key) {
        return player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(key).map(weapon.getEnchantments()::getLevel).orElse(0);
    }
}
