package aetherial.enchant;

import java.util.Collection;
import java.util.Comparator;
import java.util.function.Predicate;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import aetherial.enchant.LandmarkBallistics.Kind;

/**
 * Where a shot fired this instant would fly and what it would first strike: {@link LandmarkBallistics} flown through
 * the world with the game's own collision calls, without creating a projectile or sending a packet.
 *
 * <p><b>Mirroring the game's calls rather than approximating them</b> is the design, because Landmark is only worth
 * its slot if the marker is where the arrow goes. Each tick asks what the real projectile asks, in its order: the
 * same {@code clipIncludingBorder} ray, the same entity search box and margin, the same first-hit rule. The
 * gametests fly a real projectile beside every prediction and find the two landings identical to the last bit, which
 * is only possible because nothing here is a lookalike.
 *
 * <p>It lives here rather than under {@code client/} because nothing in it is client-only, and the gametests have to
 * run it on the server to compare it against a real shot. Only {@code LandmarkPreview} calls it in play.
 *
 * <p>One call flies one projectile. A Multishot volley, or a Pearlshot crossbow's arrows and pearl, is one call per
 * projectile, each with its own {@link Shot}; {@link LandmarkVolley} works out which projectiles a weapon would
 * launch and at what angles.
 *
 * <p><b>What it does not model</b>, each deliberately: the shot's random spread (the marker is the centre of the
 * cone, and a spread marker would jitter every frame); Aim Assist's homing and Ricochet's redirects, which depend on
 * targets and impacts the preview would have to invent; flowing-water currents and bubble columns, which push a
 * projectile in ways a still-world preview cannot hold steady; and Piercing, since the first thing an arrow strikes
 * is the landing the player aims at.
 */
public final class LandmarkPrediction {
    private LandmarkPrediction() {}

    /**
     * How the weapon points the projectile it launches. Three ways rather than a bow flag, because a crossbow points
     * its arrows and Pearlshot's pearl differently, and the difference is visible once Multishot turns the arrows.
     */
    public enum Launch {
        /**
         * {@code BowItem.shootProjectile}: {@code shootFromRotation} at the shooter's yaw plus the shot's angle, and
         * the shooter's known movement added.
         */
        BOW,
        /**
         * {@code CrossbowItem.shootProjectile} with no target: the view vector turned by the shot's angle about the
         * shooter's own up vector, through JOML floats, and no known movement.
         */
        CROSSBOW,
        /**
         * {@code AePearlshot.shootCrossbow}: the bare view vector, in doubles, never turned — the pearl flies along
         * the crosshair whatever Multishot does to the arrows beside it. The shot's angle is not read.
         */
        CROSSBOW_PEARL
    }

    /**
     * One projectile a weapon would launch.
     *
     * @param launch how the weapon points it
     * @param kind   what flies: an arrow, one with Bubblestream's mark, or a pearl
     * @param speed  the launch speed the weapon passes to the projectile, draw and Pullback included
     * @param angle  the Multishot angle in degrees that {@code ProjectileWeaponItem.shoot} hands this projectile, as
     *               {@link LandmarkSpread#angle} gives it; zero for a lone shot
     */
    public record Shot(Launch launch, Kind kind, float speed, float angle) {}

    /**
     * A predicted shot: the path it flies and the first thing it strikes.
     *
     * <p><b>One record from one flight</b> rather than a second call for the path, because the flight is the
     * expensive part — a world ray and an entity search every tick, every frame — and flying it twice to get two
     * answers out of it would double the preview's cost for nothing. The impact is also the path's last point; it is
     * kept apart because the marker and the gametests' landing checks want exactly that point, as a {@code Vec3}.
     *
     * @param path       where the projectile stands at launch and at the end of each tick it flies clear, then the
     *                   impact
     * @param impact     the point where it first strikes a block or an entity
     * @param hitsEntity whether what it strikes first is an entity rather than a block, which the preview draws in
     *                   red: the user asked (2026-09-30) for the line and box to say when a shot would hit
     */
    public record Trajectory(LandmarkPath path, Vec3 impact, boolean hitsEntity) {}

    /**
     * The path a shot fired this instant would fly and the first block or entity it would strike, or {@code null}
     * if it leaves the world, the client's loaded chunks, or {@link LandmarkBallistics#MAX_TICKS} without striking
     * anything. There is no path without an impact: a line that trails off into unloaded chunks, or ends where the
     * cost guard gave up, would promise a flight the preview cannot vouch for — the same reason there is then no
     * marker.
     */
    public static @Nullable Trajectory predict(Level level, Player shooter, Shot shot) {
        Vec3 launch = switch (shot.launch()) {
            case BOW -> bowLaunch(shooter, shot.speed(), shot.angle());
            case CROSSBOW -> crossbowLaunch(shooter, shot.speed(), shot.angle());
            case CROSSBOW_PEARL -> shooter.getViewVector(1.0F).normalize().scale(shot.speed());
        };
        Kind kind = shot.kind();
        boolean pearl = kind == Kind.PEARL;
        // Both projectiles spawn at the owner's eye less 0.1F -- a float in both constructors, kept as one here.
        LandmarkBallistics flight = new LandmarkBallistics(kind, shooter.getX(), shooter.getEyeY() - 0.1F,
            shooter.getZ(), launch.x, launch.y, launch.z);
        EntityDimensions size = (pearl ? EntityTypes.ENDER_PEARL : EntityTypes.ARROW).getDimensions();
        Predicate<Entity> hittable = hittable(shooter, pearl);
        LandmarkPath path = new LandmarkPath();
        path.add(flight.x(), flight.y(), flight.z());

        while (!flight.finished(level.getMinY())) {
            // Past the chunks this client has, the world reads as air: the flight could never strike anything
            // there, only spend the rest of the cost guard falling. The server would load them; the client never
            // will, so no marker is the only honest answer, and it is found here without the wasted ticks. Asked
            // of the chunk source, not the level: ClientLevel.hasChunk answers true for every chunk there is.
            if (!level.getChunkSource().hasChunk(SectionPos.blockToSectionCoord(Mth.floor(flight.x())),
                    SectionPos.blockToSectionCoord(Mth.floor(flight.z())))) {
                return null;
            }
            Vec3 from = new Vec3(flight.x(), flight.y(), flight.z());
            AABB box = size.makeBoundingBox(from);
            flight.beginTick(touchingWater(level, box));
            Vec3 step = new Vec3(flight.stepX(), flight.stepY(), flight.stepZ());

            // A position context rather than the shooter's: the game clips with the projectile's own entity
            // context, and for a projectile that reduces to "what height is it at" -- which is what decides
            // scaffolding's top, while powder snow stays empty because no projectile can stand on it. The
            // shooter's context would get both wrong: a sneaking player descends scaffolding, and one in leather
            // boots stands on powder snow the arrow passes through.
            BlockHitResult block = level.clipIncludingBorder(new ClipContext(from, from.add(step),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.positionContext(from.y)));
            AABB search = box.expandTowards(flight.motionX(), flight.motionY(), flight.motionZ()).inflate(1.0);
            Vec3 entity = pearl
                ? pearlEntityHit(level, shooter, from, block.getLocation(), search, hittable, flight)
                : arrowEntityHit(level, shooter, from, block.getLocation(), search, hittable, flight);
            if (entity != null) {
                return strike(path, entity, true);
            }
            if (block.getType() != HitResult.Type.MISS) {
                return strike(path, block.getLocation(), false);
            }
            flight.endTick();
            path.add(flight.x(), flight.y(), flight.z());
        }
        return null;
    }

    /**
     * Ends the path at the impact. The impact, not the whole step: the projectile is moved to the point it struck,
     * where the marker sits, so the line ends inside the marker rather than running on past it through the wall.
     */
    private static Trajectory strike(LandmarkPath path, Vec3 impact, boolean hitsEntity) {
        path.add(impact.x, impact.y, impact.z);
        return new Trajectory(path, impact, hitsEntity);
    }

    /**
     * {@code Projectile.shootFromRotation} with no spread: the same {@code Mth} table trigonometry the bow uses,
     * then the shooter's known movement, minus its vertical part on the ground.
     *
     * <p>A bow's Multishot angle is a turn of the <i>yaw</i>, added before the trigonometry exactly as
     * {@code BowItem.shootProjectile} adds it: every arrow keeps the shooter's pitch, so side arrows fired upward
     * still leave at that pitch, and they fan out round the world's vertical, not round the shooter's up vector as
     * a crossbow's do.
     */
    private static Vec3 bowLaunch(Player shooter, float speed, float angle) {
        float xRot = shooter.getXRot();
        float yRot = shooter.getYRot() + angle;
        float xd = -Mth.sin(yRot * (float)(Math.PI / 180.0)) * Mth.cos(xRot * (float)(Math.PI / 180.0));
        float yd = -Mth.sin(xRot * (float)(Math.PI / 180.0));
        float zd = Mth.cos(yRot * (float)(Math.PI / 180.0)) * Mth.cos(xRot * (float)(Math.PI / 180.0));
        Vec3 known = shooter.getKnownMovement();
        return new Vec3(xd, yd, zd).normalize().scale(speed)
            .add(known.x, shooter.onGround() ? 0.0 : known.y, known.z);
    }

    /**
     * {@code CrossbowItem.shootProjectile} with no target and no spread, expression for expression: the view vector
     * as a JOML float vector, turned by the angle about the shooter's own up vector, then {@code shoot}'s normalise
     * and scale.
     *
     * <p><b>About the up vector, not the world's vertical.</b> {@code getUpVector} is the view turned ninety degrees
     * up, so it tilts with the pitch, and turning the view about it keeps the side arrows on the great circle through
     * the crosshair. Aimed level the two are the same turn; aimed up or down they are not, and the side arrows land
     * lower and wider than a turn of the yaw would put them — ProjectilesTrajectoryPreview approximates them with a
     * world-vertical turn of ten degrees and is off by exactly that. The gametest fires a real Multishot crossbow 25
     * degrees up to hold this to the game.
     *
     * <p><b>Through JOML floats, as the game goes</b>, not in doubles. The centre arrow used to be launched along the
     * view vector in doubles, which the gametests' tolerance absorbed; turned side arrows are only the same vector as
     * the game's if they are rounded the same way, so every crossbow arrow now takes the game's route, the centre one
     * with a zero turn — which JOML leaves the vector exactly as it was.
     */
    private static Vec3 crossbowLaunch(Player shooter, float speed, float angle) {
        Vec3 upVector = shooter.getUpVector(1.0F);
        Quaternionf upQuaternion = new Quaternionf().setAngleAxis(angle * (float)(Math.PI / 180.0), upVector.x,
            upVector.y, upVector.z);
        Vector3f shotVector = shooter.getViewVector(1.0F).toVector3f().rotate(upQuaternion);
        return new Vec3(shotVector.x(), shotVector.y(), shotVector.z()).normalize().scale(speed);
    }

    /**
     * The projectiles' own {@code canHitEntity}, as far as the client can know it.
     *
     * <p>{@code canBeHitByProjectile} is the game's own gate — alive and pickable — rather than the draft's bare
     * {@code isPickable}, which let a dying mob stop the marker. It also refuses spectators, through
     * {@code Player.isPickable}, so they need no test of their own.
     *
     * <p>The shooter and everything riding with it are skipped because {@code Projectile.canHitEntity} skips the
     * owner's vehicle stack until the projectile has left it, and at launch it is always inside. The game lifts that
     * once the projectile is clear, so a shot straight up can come down on its own archer, and a real arrow can strike
     * the archer's horse on the way back; the preview never shows either. Tracking when a projectile leaves its owner
     * needs where the owner will be then, which a preview cannot know, and a marker on one's own head would say
     * nothing a player needs told.
     *
     * <p>Arrows, and only arrows, also pass through players their owner cannot harm — {@code AbstractArrow} adds
     * that test for friendly fire off, and a thrown pearl does not have it.
     */
    private static Predicate<Entity> hittable(Player shooter, boolean pearl) {
        return candidate -> candidate.canBeHitByProjectile()
            && !shooter.isPassengerOfSameVehicle(candidate)
            && (pearl || !(candidate instanceof Player target) || shooter.canHarmPlayer(target));
    }

    /**
     * {@code AbstractArrow.stepMoveAndHit}'s first choice: every entity the ray reaches, the one whose position is
     * nearest the ray's start, and the point where the ray met it.
     *
     * <p>Nearest by position rather than by hit point is the game's rule, odd as it is, so it is kept: where two
     * boxes overlap on the ray, the mob whose feet stand nearer is the one struck, even if the ray meets the other
     * mob's larger box first.
     */
    private static @Nullable Vec3 arrowEntityHit(Level level, Player shooter, Vec3 from, Vec3 to, AABB search,
                                                 Predicate<Entity> hittable, LandmarkBallistics flight) {
        Collection<EntityHitResult> hits = ProjectileUtil.getManyEntityHitResult(level, shooter, from, to, search,
            hittable, flight.entityMargin(), ClipContext.Block.COLLIDER, false);
        return hits.stream()
            .min(Comparator.comparingDouble(hit -> from.distanceToSqr(hit.getEntity().position())))
            .map(EntityHitResult::getLocation)
            .orElse(null);
    }

    /** {@code ProjectileUtil.getHitResultOnMoveVector}'s entity half, which is what a thrown pearl asks. */
    private static @Nullable Vec3 pearlEntityHit(Level level, Player shooter, Vec3 from, Vec3 to, AABB search,
                                                 Predicate<Entity> hittable, LandmarkBallistics flight) {
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(level, shooter, from, to, search, hittable,
            flight.entityMargin());
        return hit == null ? null : hit.getLocation();
    }

    /**
     * {@code EntityFluidInteraction.update} reduced to its answer: does any water-like fluid in the blocks the
     * projectile's box (less a thousandth) overlaps reach at least as high as the box's bottom.
     *
     * <p>The box and not the block at the projectile's position, which is what the draft read: an arrow's point
     * sits at the bottom of a half-block box, so an arrow skimming just under the surface, or just over it with its
     * box in the water, reads the other way from the game.
     */
    private static boolean touchingWater(Level level, AABB box) {
        AABB fluidBox = box.deflate(0.001);
        int x0 = Mth.floor(fluidBox.minX);
        int y0 = Mth.floor(fluidBox.minY);
        int z0 = Mth.floor(fluidBox.minZ);
        int x1 = Mth.ceil(fluidBox.maxX) - 1;
        int y1 = Mth.ceil(fluidBox.maxY) - 1;
        int z1 = Mth.ceil(fluidBox.maxZ) - 1;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    FluidState fluid = level.getFluidState(cursor.set(x, y, z));
                    if (!fluid.isEmpty() && fluid.getFluidType().getIsWaterLike()
                            && y + fluid.getHeight(level, cursor) >= fluidBox.minY) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
