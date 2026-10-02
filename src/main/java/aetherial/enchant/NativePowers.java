package aetherial.enchant;

/**
 * The arithmetic behind section 9's four backlash-native powers, and the one home for their numbers.
 *
 * <p>Siphon, Echo, Arcing and Stasis. Each was designed so that <b>the backlash is the power inverted</b>,
 * which is what earns them their place: nothing here had to have a consequence invented for it, and a player
 * who understands what the enchantment does already understands what it does wrong.
 *
 * <p><b>Everything here scales with level, not with depth past the cap</b>, and that is the difference between
 * these four and section 7's thirteen. A vanilla enchantment pushed past its cap is dangerous <i>because</i>
 * it was pushed, so its consequence is measured in how far — {@link BacklashEffects}'s strike does exactly
 * that. These are {@link BacklashTiming#BASE}: dangerous at levels the game itself would grant, where depth is
 * zero. A consequence measured in depth would be nothing at all for the levels most players will ever see.
 *
 * <p><b>The numbers are provisional</b>, in the same sense as {@link BacklashChance}'s, and gathered here
 * rather than written where they are used so that a tuning pass is one file. Nothing in the spec gives a
 * magnitude for any of these — section 9 gives four sentences and no figures.
 *
 * <p>Game-free and unit-tested, so the shape of each curve can be asserted without a world.
 */
public final class NativePowers {
    // ---- Siphon: hits heal the wielder for a fraction ----------------------------------------------------

    /**
     * Share of the damage dealt that comes back as health, per level.
     *
     * <p>Modest on purpose. Lifesteal is the kind of power that quietly removes the need to eat, and a player
     * who never disengages never meets the integrity pool — which is the thing the enchantment is supposed to
     * be spending.
     */
    public static final float SIPHON_SHARE_PER_LEVEL = 0.15F;

    /** What Siphon heals for a blow of this size. Never negative, however odd the damage figure. */
    public static float siphonHeal(int level, float damageDealt) {
        if (level <= 0 || damageDealt <= 0.0F) {
            return 0.0F;
        }
        return damageDealt * SIPHON_SHARE_PER_LEVEL * level;
    }

    // ---- Echo: the strike repeats at reduced damage -------------------------------------------------------

    /**
     * Share of the original blow the echo lands for, per level.
     *
     * <p>Kept under half at the top of the range even at the ceiling, because an echo that approaches the
     * original is not an echo — it is a second sword, and it would make Sharpness the wrong enchantment to
     * put on a weapon.
     */
    public static final float ECHO_SHARE_PER_LEVEL = 0.15F;

    /** What the echo hits for after a blow of this size. */
    public static float echoDamage(int level, float damageDealt) {
        if (level <= 0 || damageDealt <= 0.0F) {
            return 0.0F;
        }
        return damageDealt * ECHO_SHARE_PER_LEVEL * level;
    }

    // ---- Arcing: damage chains to nearby mobs --------------------------------------------------------------

    /** How far the chain reaches from the mob it is leaving, in blocks. */
    public static final double ARC_RANGE = 4.0;

    /** Share of the original blow each chained mob takes. Flat, not falling off per jump — see below. */
    public static final float ARC_SHARE = 0.35F;

    /**
     * How many further mobs the chain reaches at this level.
     *
     * <p>One per level, and <b>the count is what scales rather than the damage</b>. A falloff per jump would
     * be the more natural physics and is the wrong knob: it makes the enchantment strongest in exactly the
     * situation where it is already strongest — a crowd — while reading on the tooltip as though it were
     * weaker. A flat share and a countable number of targets is a thing a player can look at and predict.
     */
    public static int arcTargets(int level) {
        return Math.max(0, level);
    }

    /** What each chained mob takes from a blow of this size. */
    public static float arcDamage(float damageDealt) {
        return damageDealt <= 0.0F ? 0.0F : damageDealt * ARC_SHARE;
    }

    // ---- Stasis: nullifies one otherwise-fatal hit ----------------------------------------------------------

    /**
     * Integrity spent to survive a hit that would have killed you.
     *
     * <p><b>Flat, and the level does not discount it.</b> The user settled that Stasis is paid for out of the
     * pool rather than by a charge it consumes or a cooldown alone — which is the answer that keeps the mod on
     * one currency — and made the level buy a shorter wait instead. Making the level cheapen the save as well
     * would have meant a higher level is better in every direction at once, which is the shape the integrity
     * pool exists to avoid.
     */
    public static final int STASIS_INTEGRITY_COST = 8;

    /** The wait after a save at level one, in ticks. */
    public static final int STASIS_COOLDOWN_BASE_TICKS = 60 * 20;

    /** How much of that wait each level past the first takes off. */
    public static final int STASIS_COOLDOWN_PER_LEVEL_TICKS = 15 * 20;

    /** The floor the wait cannot go under, however high the level is pushed. */
    public static final int STASIS_COOLDOWN_MIN_TICKS = 10 * 20;

    /**
     * How long Stasis is spent for after a save.
     *
     * <p>A cooldown <i>as well as</i> the integrity cost, at the user's asking: the pool alone would make
     * Stasis save a player as fast as the hits arrived for as long as it held out, which turns a full pool
     * into a short spell of immortality rather than a number of second chances spread through a fight.
     */
    public static int stasisCooldownTicks(int level) {
        if (level <= 0) {
            return 0;
        }
        int scaled = STASIS_COOLDOWN_BASE_TICKS - STASIS_COOLDOWN_PER_LEVEL_TICKS * (level - 1);
        return Math.max(STASIS_COOLDOWN_MIN_TICKS, scaled);
    }

    /** Whether a save is allowed yet, given when the last one happened. */
    public static boolean stasisReady(long now, long readyAt) {
        return now >= readyAt;
    }

    /** Whether this hit is the one Stasis exists for: it would take the wearer to zero or past it. */
    public static boolean wouldBeFatal(float health, float incoming) {
        return incoming >= health;
    }

    // ---- The inverted consequences --------------------------------------------------------------------------

    /**
     * Damage the wielder takes when one of the three weapon powers turns on them.
     *
     * <p>One number for all three rather than three, because the difference between them is the <i>story</i> —
     * the heal reversing, the echo landing inward, the chain earthing through you — and not the magnitude. If
     * play shows one of them should hurt more than the others, splitting this is a one-line change; inventing
     * three numbers now would be inventing a distinction nobody has asked for.
     *
     * <p>Per level, because these are dangerous at base level and depth is zero there — see the class javadoc.
     */
    public static final float INVERTED_DAMAGE_PER_LEVEL = 2.0F;

    /** What a backlashing weapon power does to its wielder at this level. */
    public static float invertedDamage(int level) {
        return Math.max(0, level) * INVERTED_DAMAGE_PER_LEVEL;
    }

    /**
     * What a failed Stasis multiplies the incoming hit by.
     *
     * <p>The reviewed cooldown consequence raises only a surviving hit by half again.
     */
    public static final float STASIS_FAILURE_MULTIPLIER = 1.5F;

    /** Judge the amplified result after ordinary mitigation, before spending a cooldown roll. */
    public static boolean safeCooldownBacklash(float health, float mitigatedDamage) {
        return Float.isFinite(mitigatedDamage) && mitigatedDamage > 0.0F
            && !wouldBeFatal(health, mitigatedDamage * STASIS_FAILURE_MULTIPLIER);
    }

    private NativePowers() {}
}
