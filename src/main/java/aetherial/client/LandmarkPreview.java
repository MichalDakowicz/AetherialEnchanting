package aetherial.client;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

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
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.common.NeoForge;

import aetherial.AetherialEnchanting;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePearlshot;
import aetherial.enchant.LandmarkDashes;
import aetherial.enchant.LandmarkPath;
import aetherial.enchant.LandmarkPrediction;
import aetherial.enchant.PullbackPower;

/**
 * Landmark's preview, drawn for the shooter alone: a dashed line along the path {@link LandmarkPrediction} says the
 * shot being aimed would fly, and a small dashed box marking the point it would first strike, where the line ends.
 *
 * <p><b>Dashed, and dashed in the world.</b> Seen from the eye it leaves beside, the arc lies in a plane through the
 * eye and projects to a straight line however it curves; a solid line read as exactly that. Dashes of one length in
 * blocks shrink with distance and give the line back its depth — {@link LandmarkDashes} has the full reasoning.
 *
 * <p><b>Worked out again every frame, and stored nowhere.</b> The prediction runs in the level's render-state
 * extraction and lives only in that frame's state, which the game wipes before the next one. So the line and the
 * marker follow the crosshair at frame rate rather than at tick rate, move with the draw, and are simply not there
 * on the first frame after the shot leaves — the user's rule is an aiming preview, not a mark left where the shot
 * landed, and a preview with no memory cannot linger. It also makes "shooter only" free: nothing is sent, so
 * nothing reaches anyone else's client.
 *
 * <p><b>The line and the marker come from one flight and stand or fall together.</b> One prediction yields both,
 * so they cannot disagree about where the shot goes; and a flight with no impact — out of the world, into chunks
 * this client does not have, past the cost guard — shows neither, since a line trailing off to nowhere would claim a
 * flight the prediction could not finish.
 *
 * <p>The extract/submit split is the 26.2 renderer's, not a choice: {@code SubmitCustomGeometryEvent} may only read
 * what {@code ExtractLevelRenderStateEvent} put on the {@code LevelRenderState}, so the world is queried in the
 * first and only drawn in the second.
 */
public final class LandmarkPreview {
    private static final ContextKey<Vec3> MARKER = new ContextKey<>(AetherialEnchanting.id("landmark_marker"));
    private static final ContextKey<LandmarkPath> PATH = new ContextKey<>(AetherialEnchanting.id("landmark_path"));

    /**
     * How far from the launch point the path line begins, in blocks.
     *
     * <p>The shot leaves from a tenth of a block under the eye, straight along the crosshair, so the first stretch
     * of its path is seen from a few centimetres away: drawn in full, the line would sweep up from the bottom edge of
     * the screen into the crosshair and lie across the very thing being aimed at. Two blocks out it begins just
     * below the crosshair, past the arms and the drawn bow, and still close enough to read as leaving the shooter.
     * Trimmed by distance rather than by ticks, because a full draw covers three blocks in its first tick and the
     * weakest draw a tenth of that, and the line should start at one steady place whatever the draw.
     */
    private static final double PATH_START_DISTANCE = 2.0;

    /**
     * The path's dash and the gap after it, in blocks along the path. Still provisional tuning.
     *
     * <p>The gap was first 0.3, chosen before anyone had looked, on the idea that a gap short against the dash would
     * keep the whole reading as one line rather than as scattered marks. In a live client it read as nearly solid:
     * in the user's screenshot (2026-09-30) the path looked almost like a solid dotted line, and they asked for "bigger
     * gap, a lot bigger gap". So the gap is now three times the dash. The likely reason the short gap failed is the
     * very shrinking the dashes exist for: distance and the path's recession from the eye narrow every gap on screen,
     * so a gap that is merely visible two blocks out has closed a few blocks farther on, and only a generous one
     * survives far enough down the line to show the pattern at all. The dash keeps its half block, long enough that
     * the nearest ones read as dashes and not as dots.
     *
     * <p>Measured in the world because a screen-constant pattern would carry no depth at all.
     */
    private static final double PATH_DASH = 0.5;
    private static final double PATH_GAP = 1.5;

    /**
     * Half the side of the marker, a half-block cube centred on the impact point. Centred rather than resting on the
     * surface because the prediction knows the point and not which face it is on; half of the cube stands proud of
     * whatever was struck, wall, floor or mob, which is enough to find it at a distance.
     */
    private static final double MARKER_HALF_SIZE = 0.25;

    /**
     * Three dashes an edge: on a half-block edge, dashes and gaps of a tenth of a block each, every corner solid.
     * Provisional, like the path's pattern. Counted per edge rather than cut with the path's own dash, because the
     * path's half-block dash would draw a half-block edge whole; see {@link LandmarkDashes#cubeEdges}.
     */
    private static final int MARKER_DASHES_PER_EDGE = 3;

    /**
     * Opaque white, for the line and the marker alike, as the user asked (2026-09-30) when the line was made dashed;
     * it replaces the mod's violet, which both wore before. Kept here rather than in {@code AeColours}, which holds
     * the mod's own palette: white is not the mod's colour, only this preview's. Written with its alpha, because the
     * lines render type blends by it, and a colour written without one would be drawn fully transparent.
     */
    private static final int COLOUR = 0xFFFFFFFF;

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
        LandmarkPrediction.Trajectory shot = LandmarkPrediction.predict(event.getLevel(), player, speed, pearl,
            bubblestream, bow);
        if (shot == null) {
            return;
        }
        event.getRenderState().setRenderData(MARKER, shot.impact());
        // A shot that strikes within the trimmed stretch has nothing left to draw a line along; its marker, right
        // in front of the shooter, says all there is to say.
        LandmarkPath line = shot.path().beyond(PATH_START_DISTANCE);
        if (line != null) {
            event.getRenderState().setRenderData(PATH, line);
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
        // The block outline's line width, so the line and the marker read as the same kind of line at any window
        // size. White and dashed, they cannot be mistaken for vanilla's solid black selection box beside them.
        float width = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
        LandmarkPath path = event.getLevelRenderState().getRenderData(PATH);
        if (path != null) {
            // Submitted before the marker's translation, because the collector keeps a copy of the pose as it stands
            // at this call and runs the lambda later in the frame; the path's points are world positions, made
            // camera-relative one at a time as they are written. The lambda holds the path itself, which nothing
            // touches again once extraction has handed it over.
            event.getSubmitNodeCollector().submitCustomGeometry(pose, RenderTypes.lines(),
                (last, buffer) -> drawPath(last, buffer, path, camera, width));
        }
        pose.pushPose();
        pose.translate(impact.x - camera.x, impact.y - camera.y, impact.z - camera.z);
        // Custom lines like the path's, where this was a submitShapeOutline of the cube before the marker was dashed:
        // a shape outline draws a shape's edges whole and has no way to leave gaps in them. The translation is
        // copied with the pose at this call, as for the path, so the cube is written about the origin.
        event.getSubmitNodeCollector().submitCustomGeometry(pose, RenderTypes.lines(),
            (last, buffer) -> LandmarkDashes.cubeEdges(MARKER_HALF_SIZE, MARKER_DASHES_PER_EDGE,
                (fromX, fromY, fromZ, toX, toY, toZ) -> line(last, buffer, fromX, fromY, fromZ, toX, toY, toZ,
                    width)));
        pose.popPose();
    }

    /**
     * Writes the path's dashes, each piece of each dash as one line segment, cut by {@link LandmarkDashes#along} from
     * the start of the trimmed line so that the near dashes hold still while the player aims.
     *
     * <p>Custom geometry rather than {@code submitShapeOutline}, because a shape outline can only draw the edges of
     * boxes and a flight path is a curve. The dashes are cut here, inside the callback, rather than during
     * extraction, because the sink can then write each piece straight into the vertex buffer: cut earlier, they would
     * have to be kept in something between the two events, allocated anew every frame for a path that can run to
     * hundreds of dashes.
     */
    private static void drawPath(PoseStack.Pose pose, VertexConsumer buffer, LandmarkPath path, Vec3 camera,
                                 float width) {
        double cameraX = camera.x;
        double cameraY = camera.y;
        double cameraZ = camera.z;
        LandmarkDashes.along(path, PATH_DASH, PATH_GAP, (fromX, fromY, fromZ, toX, toY, toZ) ->
            line(pose, buffer, fromX - cameraX, fromY - cameraY, fromZ - cameraZ, toX - cameraX, toY - cameraY,
                toZ - cameraZ, width));
    }

    /**
     * Writes one straight piece of a dash, vertex for vertex as {@code ShapeOutlineFeatureRenderer} writes an
     * outline's edges, so the dashes of the path and of the marker are the same kind of line.
     *
     * <p>{@code RenderTypes.lines()} draws <i>pairs</i> of vertices — its topology is separate lines, not a strip — so
     * every piece writes both of its ends, and each vertex needs all four of the format's elements or
     * {@code BufferBuilder} throws: the colour, the width, and a normal that is the piece's unit direction, which is
     * what the lines shader widens the line across on screen.
     *
     * <p>A piece of no length is skipped: it has no direction to widen across, and normalising it would write NaN into
     * the normal. {@link LandmarkDashes} never cuts a piece of no length along the path, but a dash ending a rounding
     * error past one of the path's points leaves a sliver whose two ends can land on one position once made
     * camera-relative, and the guard is one comparison.
     */
    private static void line(PoseStack.Pose pose, VertexConsumer buffer, double fromX, double fromY, double fromZ,
                             double toX, double toY, double toZ, float width) {
        double stepX = toX - fromX;
        double stepY = toY - fromY;
        double stepZ = toZ - fromZ;
        double length = Math.sqrt(stepX * stepX + stepY * stepY + stepZ * stepZ);
        if (length == 0.0) {
            return;
        }
        float normalX = (float)(stepX / length);
        float normalY = (float)(stepY / length);
        float normalZ = (float)(stepZ / length);
        buffer.addVertex(pose, (float)fromX, (float)fromY, (float)fromZ)
            .setColor(COLOUR).setNormal(pose, normalX, normalY, normalZ).setLineWidth(width);
        buffer.addVertex(pose, (float)toX, (float)toY, (float)toZ)
            .setColor(COLOUR).setNormal(pose, normalX, normalY, normalZ).setLineWidth(width);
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
