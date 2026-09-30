package aetherial.client;

import java.util.ArrayList;
import java.util.List;

import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.common.NeoForge;

import aetherial.AetherialEnchanting;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AePearlshot;
import aetherial.enchant.LandmarkDashes;
import aetherial.enchant.LandmarkPrediction;
import aetherial.enchant.LandmarkPrediction.Shot;
import aetherial.enchant.LandmarkPrediction.Trajectory;
import aetherial.enchant.LandmarkVolley;
import aetherial.enchant.PullbackPower;

/**
 * Landmark's preview, drawn for the shooter alone: for every projectile the shot being aimed would launch, a dashed
 * line along the path {@link LandmarkPrediction} says it would fly, and a small dashed box marking the point it
 * would first strike. A Multishot volley shows each of its arrows; a Pearlshot crossbow its arrows and its pearl.
 *
 * <p><b>Modelled on ProjectilesTrajectoryPreview</b>, which the user pointed at (2026-09-30): the line starts at the
 * weapon rather than at the eye, is dashed a tick at a time, and there is one per projectile. PTP's code was read,
 * not copied; its Multishot side arrows are a world-vertical turn of ten degrees, which is not what vanilla does, so
 * that part follows the game instead ({@link LandmarkPrediction}'s crossbow launch has the difference).
 *
 * <p><b>Leaving the weapon, in first person.</b> The shot really leaves from a tenth of a block under the eye, and a
 * line drawn from there comes out of the middle of the screen and, lying in a plane through the eye, looks straight
 * however it falls. So the drawn line starts where the weapon is rendered and eases into the true path by the
 * impact ({@link aetherial.enchant.LandmarkPath#startFrom}). It replaces a line that began two blocks out, which
 * hid the sweep up from the bottom of the screen but also hid where the shot came from. In third person the weapon
 * is out of view in the model's hands, so there is no hand offset, and the line starts at the launch point where the
 * model is drawn this frame.
 *
 * <p><b>Dashed by view angle</b>, so dashes and gaps are the same size on screen near and far;
 * {@link LandmarkDashes#byViewAngle} has the reasoning, and the history of the three patterns measured in the world
 * before it.
 *
 * <p><b>Worked out again every frame, and stored nowhere.</b> The prediction runs in the level's render-state
 * extraction and lives only in that frame's state, which the game wipes before the next one. So the lines and the
 * markers follow the crosshair at frame rate rather than at tick rate, move with the draw, and are simply not there
 * on the first frame after the shot leaves — the user's rule is an aiming preview, not a mark left where the shot
 * landed, and a preview with no memory cannot linger. It also makes "shooter only" free: nothing is sent, so
 * nothing reaches anyone else's client.
 *
 * <p><b>Each projectile's line and marker come from one flight and stand or fall together.</b> One prediction yields
 * both, so they cannot disagree about where that projectile goes; and a flight with no impact — out of the world,
 * into chunks this client does not have, past the cost guard — shows neither, since a line trailing off to nowhere
 * would claim a flight the prediction could not finish. The other projectiles of the volley still show.
 *
 * <p>The extract/submit split is the 26.2 renderer's, not a choice: {@code SubmitCustomGeometryEvent} may only read
 * what {@code ExtractLevelRenderStateEvent} put on the {@code LevelRenderState}, so the world is queried in the
 * first and only drawn in the second.
 */
public final class LandmarkPreview {
    private static final ContextKey<List<Trajectory>> SHOTS = new ContextKey<>(
        AetherialEnchanting.id("landmark_shots"));

    /**
     * Where a drawn bow sits in first person, from the eye: right (toward the hand holding it), up, and forward, in
     * blocks along the camera's own axes. ProjectilesTrajectoryPreview's values for vanilla's first-person bow,
     * taken as they are and still provisional: no one has yet looked at them against our own rendered bow, and a
     * world FOV other than the hand's fixed seventy degrees will move the rendered weapon against them.
     */
    private static final double BOW_HAND_RIGHT = 0.2;
    private static final double BOW_HAND_UP = -0.06;
    private static final double BOW_HAND_FORWARD = 0.2;

    /**
     * The same for a crossbow, which vanilla draws in front of the eye rather than to the side once charged — hence
     * no sideways offset. PTP's values, provisional for the same reasons. A crossbow still charging is drawn pulled
     * back and turned, and shares these; PTP draws both from one offset too.
     */
    private static final double CROSSBOW_HAND_RIGHT = 0.0;
    private static final double CROSSBOW_HAND_UP = -0.06;
    private static final double CROSSBOW_HAND_FORWARD = 0.03;

    /**
     * Half the side of the marker, a half-block cube centred on the impact point. Centred rather than resting on the
     * surface because the prediction knows the point and not which face it is on; half of the cube stands proud of
     * whatever was struck, wall, floor or mob, which is enough to find it at a distance.
     */
    private static final double MARKER_HALF_SIZE = 0.25;

    /**
     * Three dashes an edge: on a half-block edge, dashes and gaps of a tenth of a block each, every corner solid.
     * Provisional. Counted per edge because what makes a dashed box read as one is its corners; see
     * {@link LandmarkDashes#cubeEdges}.
     */
    private static final int MARKER_DASHES_PER_EDGE = 3;

    /**
     * Opaque white, for the lines and the markers alike, as the user asked (2026-09-30) when the line was made dashed;
     * it replaces the mod's violet, which both wore before. Kept here rather than in {@code AeColours}, which holds
     * the mod's own palette: white is not the mod's colour, only this preview's. Written with its alpha, because the
     * lines render type blends by it, and a colour written without one would be drawn fully transparent.
     */
    private static final int COLOUR = 0xFFFFFFFF;

    /**
     * The colour of a shot that would strike an entity rather than a block, for its line and its marker alike: the
     * user asked (2026-09-30) for both to turn red when the shot would hit, as ProjectilesTrajectoryPreview colours a
     * shot on target. Per projectile, so a Multishot arrow on a mob turns red while its neighbours into the ground
     * stay white. Any entity the prediction stops on counts, because those are the ones the shot really strikes;
     * friendly players the arrow would pass through are already left out of the flight. A clear red rather than the
     * pure one, which reads darker than the white beside it against the sky.
     */
    private static final int HIT_COLOUR = 0xFFFF3B3B;

    /**
     * Each dash, and each gap, spans this angle at the eye: about 13 and 32 pixels on a 1080-line screen at the
     * default field of view. Provisional. The gap is the larger because the user's two complaints were both that the
     * gaps closed up ("bigger gap, a lot bigger gap", then "larger gaps needed").
     */
    private static final double DASH_ANGLE = Math.toRadians(1.2);
    private static final double GAP_ANGLE = Math.toRadians(3.0);

    /** {@code BowItem.releaseUsing} fires nothing below this power, which a draw reaches on its third tick. */
    private static final float MINIMUM_BOW_POWER = 0.1F;

    private LandmarkPreview() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener(LandmarkPreview::extract);
        NeoForge.EVENT_BUS.addListener(LandmarkPreview::submit);
    }

    /** The weapon a release or a click would fire now, and the hand holding it. */
    private record Aim(InteractionHand hand, ItemStack weapon) {}

    private static void extract(ExtractLevelRenderStateEvent event) {
        Minecraft client = Minecraft.getInstance();
        LocalPlayer player = client.player;
        // Hidden with the HUD, as the Pullback meter is: F1 is how a player asks for an unmarked view.
        if (player == null || player.level() != event.getLevel() || player.isSpectator()
                || client.gui.hud.isHidden() || client.gui.screen() != null) {
            return;
        }
        Aim aim = aim(player);
        if (aim == null || level(player, aim.weapon(), AeEnchantments.LANDMARK) <= 0) {
            return;
        }
        boolean bow = aim.weapon().getItem() instanceof BowItem;
        List<Shot> volley;
        if (bow) {
            Float speed = bowSpeed(player, aim.weapon(), AePearlshot.active(player, aim.weapon()));
            if (speed == null) {
                return;
            }
            volley = LandmarkVolley.bow(player, aim.weapon(), speed);
        } else {
            volley = LandmarkVolley.crossbow(player, aim.weapon());
        }
        if (volley.isEmpty()) {
            return;
        }
        Vec3 start = drawnStart(event.getCamera(), event.getDeltaTracker(), player, aim.hand(), bow);
        List<Trajectory> shots = new ArrayList<>(volley.size());
        for (Shot shot : volley) {
            Trajectory flight = LandmarkPrediction.predict(event.getLevel(), player, shot);
            if (flight != null) {
                // Every projectile of a volley leaves the same weapon, so every line starts at the same place.
                flight.path().startFrom(start.x, start.y, start.z);
                shots.add(flight);
            }
        }
        if (!shots.isEmpty()) {
            event.getRenderState().setRenderData(SHOTS, shots);
        }
    }

    private static void submit(SubmitCustomGeometryEvent event) {
        List<Trajectory> shots = event.getLevelRenderState().getRenderData(SHOTS);
        if (shots == null) {
            return;
        }
        // Camera-relative, as vanilla's own block outline is drawn: the pose stack here starts at the camera.
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        // The block outline's line width, so the lines and the markers read as the same kind of line at any window
        // size. White and dashed, they cannot be mistaken for vanilla's solid black selection box beside them.
        float width = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;
        // One submission for every line and marker of the volley: they share the render type and the pose, and the
        // collector keeps a copy of the pose as it stands at this call and runs the lambda later in the frame. The
        // lambda holds the shots themselves, which nothing touches again once extraction has handed them over.
        event.getSubmitNodeCollector().submitCustomGeometry(event.getPoseStack(), RenderTypes.lines(),
            (pose, buffer) -> draw(pose, buffer, shots, camera, width));
    }

    /**
     * Writes each shot's dashes and its marker, every dash one line segment.
     *
     * <p>Custom geometry rather than {@code submitShapeOutline}, because a shape outline can only draw the whole
     * edges of boxes: it can neither follow a curve nor leave gaps in a marker's edges. The dashes are cut here,
     * inside the callback, rather than during extraction, because the sink can then write each one straight into the
     * vertex buffer: cut earlier, they would have to be kept in something between the two events, allocated anew
     * every frame for a volley that can run to hundreds of dashes. The marker is written about its impact point
     * directly rather than through a translated pose, so one submission can carry every marker of the volley.
     */
    private static void draw(PoseStack.Pose pose, VertexConsumer buffer, List<Trajectory> shots, Vec3 camera,
                             float width) {
        double cameraX = camera.x;
        double cameraY = camera.y;
        double cameraZ = camera.z;
        for (Trajectory shot : shots) {
            int colour = shot.hitsEntity() ? HIT_COLOUR : COLOUR;
            // Measured from the camera, where the view is taken, not from the player: in third person the camera
            // stands back from the player, and it is what the angle on screen is measured at.
            LandmarkDashes.byViewAngle(shot.path(), cameraX, cameraY, cameraZ, DASH_ANGLE, GAP_ANGLE,
                (fromX, fromY, fromZ, toX, toY, toZ) -> line(pose, buffer, fromX - cameraX, fromY - cameraY,
                    fromZ - cameraZ, toX - cameraX, toY - cameraY, toZ - cameraZ, width, colour));
            double impactX = shot.impact().x - cameraX;
            double impactY = shot.impact().y - cameraY;
            double impactZ = shot.impact().z - cameraZ;
            LandmarkDashes.cubeEdges(MARKER_HALF_SIZE, MARKER_DASHES_PER_EDGE, (fromX, fromY, fromZ, toX, toY, toZ) ->
                line(pose, buffer, fromX + impactX, fromY + impactY, fromZ + impactZ, toX + impactX, toY + impactY,
                    toZ + impactZ, width, colour));
        }
    }

    /**
     * Writes one dash, vertex for vertex as {@code ShapeOutlineFeatureRenderer} writes an outline's edges, so the
     * dashes of the path and of the marker are the same kind of line.
     *
     * <p>{@code RenderTypes.lines()} draws <i>pairs</i> of vertices — its topology is separate lines, not a strip — so
     * every dash writes both of its ends, and each vertex needs all four of the format's elements or
     * {@code BufferBuilder} throws: the colour, the width, and a normal that is the dash's unit direction, which is
     * what the lines shader widens the line across on screen.
     *
     * <p>A dash of no length is skipped: it has no direction to widen across, and normalising it would write NaN into
     * the normal. {@link LandmarkDashes} never hands over a dash of no length, but a very short one can round to a
     * single position once made camera-relative and narrowed to floats, and the guard is one comparison.
     */
    private static void line(PoseStack.Pose pose, VertexConsumer buffer, double fromX, double fromY, double fromZ,
                             double toX, double toY, double toZ, float width, int colour) {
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
            .setColor(colour).setNormal(pose, normalX, normalY, normalZ).setLineWidth(width);
        buffer.addVertex(pose, (float)toX, (float)toY, (float)toZ)
            .setColor(colour).setNormal(pose, normalX, normalY, normalZ).setLineWidth(width);
    }

    /**
     * Where this frame's lines start: in first person, where the weapon is drawn; in third person, the launch point
     * where the player model is drawn.
     *
     * <p><b>From the camera, in first person, not from the player's position.</b> The prediction flies from where the
     * player stands this tick, but the view — and the weapon drawn in it — is at the position interpolated for this
     * frame, which trails it by up to a tick of movement, a quarter of a block at a sprint; the camera's eye height is
     * eased as well, over the few ticks a crouch takes, and Pearlshot is aimed crouching. Offset from the tick
     * position, the start would shake against the weapon at walking pace, a finger's width from the eye. So the offset
     * is taken from the camera, along the camera's own axes, and the path eases from there into the flight the
     * prediction found.
     *
     * <p><b>Which side</b> is the side of the arm holding the aimed weapon: the main hand's arm for the main hand, the
     * other for the offhand, read from the player as {@code ItemInHandRenderer} reads it, so a left-handed setting
     * mirrors the start with the rendered weapon.
     *
     * <p><b>Third person</b> has the offset set to nothing, as PTP sets it: the weapon is in the model's hands, small
     * and to one side of a camera four blocks back, and a first-person offset there would point at nothing. The start
     * is still taken at this frame's interpolated position, a tenth under the eye where the shot leaves, so that the
     * line stays with the model while it moves rather than stepping ahead of it each tick.
     */
    private static Vec3 drawnStart(Camera camera, DeltaTracker deltaTracker, LocalPlayer player,
                                   InteractionHand hand, boolean bow) {
        if (camera.isDetached()) {
            Vec3 eye = player.getEyePosition(camera.getCameraEntityPartialTicks(deltaTracker));
            return new Vec3(eye.x, eye.y - 0.1F, eye.z);
        }
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        double side = arm == HumanoidArm.RIGHT ? 1.0 : -1.0;
        double right = side * (bow ? BOW_HAND_RIGHT : CROSSBOW_HAND_RIGHT);
        double up = bow ? BOW_HAND_UP : CROSSBOW_HAND_UP;
        double forward = bow ? BOW_HAND_FORWARD : CROSSBOW_HAND_FORWARD;
        Vec3 eye = camera.position();
        Vector3fc forwards = camera.forwardVector();
        Vector3fc ups = camera.upVector();
        // The camera keeps a left vector; right is its negation.
        Vector3fc lefts = camera.leftVector();
        return new Vec3(
            eye.x - lefts.x() * right + ups.x() * up + forwards.x() * forward,
            eye.y - lefts.y() * right + ups.y() * up + forwards.y() * forward,
            eye.z - lefts.z() * right + ups.z() * up + forwards.z() * forward);
    }

    /**
     * The weapon a release or a click would fire now, and its hand: whatever is being drawn or charged, else a loaded
     * crossbow, main hand first because that is the hand a click tries first.
     */
    private static @Nullable Aim aim(LocalPlayer player) {
        if (player.isUsingItem()) {
            ItemStack used = player.getUseItem();
            return bowLike(used.getItem()) ? new Aim(player.getUsedItemHand(), used) : null;
        }
        ItemStack main = player.getMainHandItem();
        if (main.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(main)) {
            return new Aim(InteractionHand.MAIN_HAND, main);
        }
        ItemStack off = player.getOffhandItem();
        return off.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(off)
            ? new Aim(InteractionHand.OFF_HAND, off) : null;
    }

    private static boolean bowLike(Item item) {
        return item instanceof BowItem || item instanceof CrossbowItem;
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

    private static int level(LocalPlayer player, ItemStack weapon, ResourceKey<Enchantment> key) {
        return player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(key).map(weapon.getEnchantments()::getLevel).orElse(0);
    }
}
