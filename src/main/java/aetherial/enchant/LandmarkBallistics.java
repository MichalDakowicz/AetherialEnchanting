package aetherial.enchant;

/**
 * Landmark's flight model: how vanilla carries an arrow or a thrown pearl from one tick to the next, with the world
 * taken out so the order of operations can be pinned by a unit test instead of by eye. {@link LandmarkPrediction}
 * drives it and answers the two questions it cannot — is the projectile touching water, and does this tick's ray
 * hit anything.
 *
 * <p><b>The order is the whole of this class, and the two projectiles disagree about it.</b>
 * {@code AbstractArrow.tick} captures its movement at the top of the tick; while in water it scales the stored
 * movement by the water inertia <i>before</i> the step, but the ray it clips and moves along is the captured,
 * undragged movement. Air drag comes after the step and only out of water, and gravity last. So an arrow always
 * travels its full velocity this tick and pays for the water on the next one. {@code ThrowableProjectile.tick} is
 * the other way round — gravity, then drag (0.8 in water, 0.99 in air), and only then the move — so a pearl pays
 * at once.
 *
 * <p>The draft this replaced gave arrows the pearl's order with the arrow's numbers, applying water drag ahead of
 * the step, so every underwater tick came up 40% short. It also stopped the flight at the build limit, so a lob
 * that arced above {@code getMaxY()} and came back down showed no marker at all. Both are fixed here, and
 * {@code LandmarkTests} flies real projectiles through real water to hold the answer to the game rather than to
 * this comment.
 *
 * <p><b>The in-water flag lags a tick, and starts false.</b> {@code Entity.isInWater()} reads a field that
 * {@code baseTick} refreshes at the <i>end</i> of each tick, so both reads inside a tick see where the projectile
 * stood when the tick began — and a projectile that has never ticked has never refreshed it, so its first tick is
 * an air tick even when it is fired from underwater. Modelling water from the block the shot starts in, as the
 * draft did, put a full tick of water drag on a shot the game flies through air. Measured against a real arrow in
 * the underwater gametest, either mistake alone lands a block short; the draft had both and landed two short.
 *
 * <p>Every drag factor is the {@code float} the game multiplies by, widened to {@code double} exactly as
 * {@code Vec3.scale(float)} widens it. Writing {@code 0.99} instead of {@code 0.99F} is a difference of one part in
 * a hundred million per tick, invisible on screen — but it would make the gametests' exact comparison against the
 * game a comparison against a slightly different game.
 */
public final class LandmarkBallistics {
    /**
     * A per-frame cost guard, <b>not a range rule</b>: Landmark follows a shot until it lands or falls out of the
     * world, and this only bounds what one frame may spend finding out.
     *
     * <p>In air the physics ends long before it. Drag caps an arrow's fall at 5 blocks a tick and a pearl's at
     * about 3, so the longest flight the game can produce — a Pullback bow firing straight up from the build limit —
     * reaches the bottom of the world in under 400 ticks. The one flight that can outlast the cap is a slow sink
     * through water, which drag holds to about an eighth of a block a tick for a plain arrow or a pearl, and which
     * would need an unbroken column deeper than 150 blocks. A frame is not worth spending on that, and the answer the
     * cap gives there is no marker, never a wrong one.
     */
    public static final int MAX_TICKS = 1200;

    /** {@code AbstractArrow.getAirDrag()} and {@code ThrowableProjectile.getAirDrag()}, both {@code 0.99F}. */
    static final double AIR_DRAG = 0.99F;

    /** {@code AbstractArrow.getWaterInertia()}. */
    static final double ARROW_WATER_INERTIA = 0.6F;

    /**
     * What {@code AbstractArrowBubblestreamMixin} returns in place of the water inertia: the air drag, so a
     * Bubblestream arrow flies through water exactly as through air.
     */
    static final double BUBBLESTREAM_WATER_INERTIA = 0.99F;

    /** The literal in {@code ThrowableProjectile.applyInertia}; pearls have no override for it. */
    static final double PEARL_WATER_INERTIA = 0.8F;

    /** {@code AbstractArrow.getDefaultGravity()}. */
    static final double ARROW_GRAVITY = 0.05;

    /** {@code ThrowableProjectile.getDefaultGravity()}, which {@code ThrownEnderpearl} does not override. */
    static final double PEARL_GRAVITY = 0.03;

    /** Which of the game's two tick orders, and which water drag, a flight uses. */
    public enum Kind {
        ARROW(ARROW_GRAVITY, ARROW_WATER_INERTIA, false),
        BUBBLESTREAM_ARROW(ARROW_GRAVITY, BUBBLESTREAM_WATER_INERTIA, false),
        PEARL(PEARL_GRAVITY, PEARL_WATER_INERTIA, true);

        private final double gravity;
        private final double waterInertia;
        private final boolean dragBeforeMove;

        Kind(double gravity, double waterInertia, boolean dragBeforeMove) {
            this.gravity = gravity;
            this.waterInertia = waterInertia;
            this.dragBeforeMove = dragBeforeMove;
        }
    }

    private final Kind kind;
    private double x;
    private double y;
    private double z;
    private double motionX;
    private double motionY;
    private double motionZ;
    private double stepX;
    private double stepY;
    private double stepZ;
    private boolean inWater;
    private int ticks;

    /** A flight at the projectile's spawn point with its launch velocity, before its first tick. */
    public LandmarkBallistics(Kind kind, double x, double y, double z, double motionX, double motionY,
                              double motionZ) {
        this.kind = kind;
        this.x = x;
        this.y = y;
        this.z = z;
        this.motionX = motionX;
        this.motionY = motionY;
        this.motionZ = motionZ;
    }

    /**
     * Opens the next tick, given whether the projectile's box touches water where it stands now.
     *
     * <p>After this, {@link #stepX()} and its siblings are the ray the game clips along this tick, and
     * {@link #motionX()} and its siblings are the projectile's stored movement at the moment it does — the two
     * differ for an arrow in water, and the game uses both: the ray for the hit, the stored movement to size the
     * box it searches for entities in.
     */
    public void beginTick(boolean touchingWater) {
        this.inWater = this.ticks > 0 && touchingWater;
        if (this.kind.dragBeforeMove) {
            this.motionY -= this.kind.gravity;
            this.scaleMotion(this.inWater ? this.kind.waterInertia : AIR_DRAG);
            this.captureStep();
        } else {
            this.captureStep();
            if (this.inWater) {
                this.scaleMotion(this.kind.waterInertia);
            }
        }
    }

    /**
     * Closes a tick whose ray hit nothing: the projectile moves the whole step, and an arrow takes the rest of its
     * tick — air drag if it was not in water, then gravity — as the game does after the step.
     */
    public void endTick() {
        this.x += this.stepX;
        this.y += this.stepY;
        this.z += this.stepZ;
        if (!this.kind.dragBeforeMove) {
            if (!this.inWater) {
                this.scaleMotion(AIR_DRAG);
            }
            this.motionY -= this.kind.gravity;
        }
        this.ticks++;
    }

    /**
     * {@code ProjectileUtil.computeMargin} for the tick being run: how far outside an entity's box the ray still
     * counts as a hit.
     *
     * <p>The game reads the projectile's {@code tickCount}, which {@code ServerLevel.tickNonPassenger} raises
     * before calling {@code tick()} — so the first tick sees 1, not 0. That is why the margin is zero for the first
     * two ticks, a shot at point blank has to strike the box itself, and only a flight of eight ticks or more gets
     * the full 0.3.
     */
    public float entityMargin() {
        int tickCount = this.ticks + 1;
        return Math.max(0.0F, Math.min(0.3F, (tickCount - 2) / 20.0F));
    }

    /**
     * Whether the flight is over without a hit: fallen below the world, or past the cost guard.
     *
     * <p><b>There is deliberately no ceiling.</b> A shot above the build limit meets no blocks and comes back
     * down, and the game keeps flying it; stopping there was the draft's bug. The world border needs no test here
     * either, because the ray is clipped against it and a border hit comes back as an ordinary block hit.
     */
    public boolean finished(double minY) {
        return this.y < minY || this.ticks >= MAX_TICKS;
    }

    public double x() {
        return this.x;
    }

    public double y() {
        return this.y;
    }

    public double z() {
        return this.z;
    }

    public double stepX() {
        return this.stepX;
    }

    public double stepY() {
        return this.stepY;
    }

    public double stepZ() {
        return this.stepZ;
    }

    public double motionX() {
        return this.motionX;
    }

    public double motionY() {
        return this.motionY;
    }

    public double motionZ() {
        return this.motionZ;
    }

    /** Whether the tick in progress is a water tick, as the game's lagging flag would say. */
    public boolean inWater() {
        return this.inWater;
    }

    public int ticks() {
        return this.ticks;
    }

    private void captureStep() {
        this.stepX = this.motionX;
        this.stepY = this.motionY;
        this.stepZ = this.motionZ;
    }

    private void scaleMotion(double factor) {
        this.motionX *= factor;
        this.motionY *= factor;
        this.motionZ *= factor;
    }
}
