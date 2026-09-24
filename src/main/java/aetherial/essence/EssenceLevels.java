package aetherial.essence;

/**
 * Essence as <b>levels</b>, which is the unit a player deals in (settled 2026-09-21).
 *
 * <p>Essence is a second experience bar: it is earned in points, but it is <i>read</i>, spent and lost in
 * levels, and the bar that shows it fills and empties the way the vanilla one does. Points are storage; levels
 * are the interface.
 *
 * <p><b>Only the total is stored.</b> Level and progress are derived here, every time they are asked for.
 * Vanilla keeps all three on the player — {@code totalExperience}, {@code experienceLevel},
 * {@code experienceProgress} — and they are famously able to disagree, because three fields updated by
 * different code paths eventually will. One number that everything else is computed from cannot.
 *
 * <p><b>The curve is vanilla's own.</b> Mirroring it is the decision rather than a shortcut: the brief is that
 * essence behaves like a second experience bar, and a player already knows in their hands how fast that one
 * moves — early levels arriving quickly and later ones dragging. A curve of our own would have to be learned
 * for no gain. The rate essence is <i>earned</i> at is what makes it a different resource, and that lives in
 * {@link EssenceGain}.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule. All of it is arithmetic, and
 * every number here is provisional (still-open 5) in the sense that the curve could be retuned — but it is one
 * of the few sets of numbers in this mod that is not arbitrary, because it is copied from somewhere a player
 * has already internalised.
 */
public final class EssenceLevels {
    /**
     * The two points where vanilla's curve changes gear, and the reason this class is piecewise at all.
     *
     * <p>Levels below {@link #FIRST_BREAK} cost {@code 2L + 7} each, then {@code 5L - 38}, then
     * {@code 9L - 158}. Those are vanilla's own constants.
     */
    public static final int FIRST_BREAK = 16;
    public static final int SECOND_BREAK = 31;

    /**
     * How many points a death scatters, at most.
     *
     * <p>Vanilla's own rule, for the same reason the curve is: seven points per level, capped. The cap is what
     * stops a deep death from being unrecoverable — without it a player who had banked for hours would lose a
     * pile they could never chase down before it despawned, and section 10 requires essence never to dead-end.
     */
    public static final int DROP_PER_LEVEL = 7;
    public static final int MAX_DROP = 100;

    private EssenceLevels() {}

    /**
     * How many points it costs to go from {@code level} to the next one.
     *
     * <p>Vanilla's {@code Player.getXpNeededForNextLevel}, kept in the same shape so that a reader who knows
     * that method recognises this one.
     */
    public static int pointsToNext(int level) {
        if (level < 0) {
            return 7;
        }
        if (level >= SECOND_BREAK) {
            return 112 + (level - 30) * 9;
        }
        if (level >= FIRST_BREAK - 1) {
            return 37 + (level - 15) * 5;
        }
        return 7 + level * 2;
    }

    /**
     * The running total needed to <b>reach</b> {@code level}.
     *
     * <p>Closed form rather than a loop, and that is worth the three cases: this is asked for on every frame the
     * bar is drawn, and a player with a very large bank would otherwise pay a loop of thousands of iterations
     * per frame for a number that has an exact expression.
     *
     * <p>Each branch is written over a common denominator of two so that it stays <b>integer arithmetic</b> —
     * the halves in the usual form of these formulas are exact (every numerator below is even), but writing them
     * as {@code 2.5 * level * level} would introduce floating point into a value that indexes a bar and would
     * eventually be off by one at some level nobody tests.
     */
    public static long pointsForLevel(int level) {
        if (level <= 0) {
            return 0;
        }
        long l = level;
        if (level <= FIRST_BREAK) {
            return l * l + 6 * l;
        }
        if (level <= SECOND_BREAK) {
            return (5 * l * l - 81 * l + 720) / 2;
        }
        return (9 * l * l - 325 * l + 4440) / 2;
    }

    /**
     * The level a bank of {@code totalPoints} has reached.
     *
     * <p>Estimated from the inverse of the curve and then corrected, rather than counted up from zero. The
     * correction is the part that matters: the inverse involves a square root, and trusting a {@code double}
     * to land on the right side of an exact integer boundary is how a bar reads one level too high at precisely
     * the moment a player fills it. The loops below are bounded by a step or two in practice and settle the
     * answer against {@link #pointsForLevel}, which is exact.
     */
    public static int levelFor(long totalPoints) {
        if (totalPoints <= 0) {
            return 0;
        }

        int level = (int) Math.max(0, Math.sqrt(Math.max(0.0, (double) totalPoints)) - 3);

        while (pointsForLevel(level + 1) <= totalPoints) {
            level++;
        }
        while (level > 0 && pointsForLevel(level) > totalPoints) {
            level--;
        }
        return level;
    }

    /**
     * The first whole essence level whose starting balance can pay {@code cost} points.
     *
     * <p>The inverse above deliberately floors because it locates a balance inside a level. A requirement is a
     * ceiling: when the cost lies partway through a level, the player needs to reach the next whole one before
     * the altar may honestly say that level is enough.
     */
    public static int levelRequiredFor(int cost) {
        long points = Math.max(0, cost);
        int level = levelFor(points);
        return pointsForLevel(level) < points ? level + 1 : level;
    }

    /**
     * How far into the current level a bank sits, in {@code [0, 1)}.
     *
     * <p>Never reaches one: a bank exactly on a boundary has <i>started</i> the next level rather than finished
     * the last, which is what keeps a full bar from ever sitting there unmoving after a gain.
     */
    public static float progress(long totalPoints) {
        if (totalPoints <= 0) {
            return 0.0F;
        }
        int level = levelFor(totalPoints);
        long into = totalPoints - pointsForLevel(level);
        int span = pointsToNext(level);
        if (span <= 0) {
            return 0.0F;
        }
        return Math.clamp((float) into / (float) span, 0.0F, 0.999F);
    }

    /**
     * How many whole levels a price in points would cost <b>this</b> player, from where they are standing.
     *
     * <p>The twin of {@code ExperiencePoints.levelsToSpend}, and it exists for the same reason: the altar
     * charges in points so its price is the same wherever a player sits on the curve, and the panel says what
     * that flat price costs <i>them</i>. Essence wants it slightly more than experience does — this class's own
     * first sentence is that essence is <b>read, spent and lost in levels</b>, so a price quoted in points was
     * the one figure on the altar in a unit the player never otherwise meets.
     *
     * <p>Measured as the drop in the player's own level rather than {@link #levelFor} of the cost. Those differ
     * and only the first is true, because the levels are not the same size — which is the whole reason this
     * curve was copied from vanilla's in the first place.
     *
     * <p>Clamps at zero rather than going negative, so a price the player cannot afford reads as "all of them"
     * instead of as a nonsense. Reachable from a candidate row, which is priced whether or not it can be paid.
     */
    public static int levelsToSpend(long currentPoints, int cost) {
        long after = Math.max(0L, currentPoints - Math.max(0, cost));
        return levelFor(Math.max(0L, currentPoints)) - levelFor(after);
    }

    /**
     * How many points a player carrying {@code totalPoints} scatters when they die.
     *
     * <p>Vanilla's rule: seven a level, capped, and never more than they actually have. The last clause is not
     * in vanilla's version and has to be here, because vanilla computes from a level it is about to clear while
     * this computes from a total that must not be allowed to go negative.
     */
    public static int dropOnDeath(long totalPoints) {
        if (totalPoints <= 0) {
            return 0;
        }
        long scattered = Math.min((long) levelFor(totalPoints) * DROP_PER_LEVEL, MAX_DROP);
        return (int) Math.min(scattered, totalPoints);
    }

    /**
     * The total a bank becomes when {@code levels} whole levels are added to or taken from it.
     *
     * <p><b>Progress through the level is kept</b>, which is vanilla's behaviour for
     * {@code giveExperienceLevels} and the only version that does not surprise: a player halfway through a
     * level who is granted one should land halfway through the next, not back at its start. Taking levels away
     * works the same way round, so adding one and removing one returns a bank to roughly where it was rather
     * than shaving the remainder off each time.
     *
     * <p>Clamped at zero rather than allowed to go negative, because a negative bank is not a state anything
     * else here can read — {@link Essence}'s own constructor would clamp it anyway, and doing it here means the
     * level asked for and the level arrived at agree.
     */
    public static long withLevelsAdded(long totalPoints, int levels) {
        int target = levelFor(totalPoints) + levels;
        if (target <= 0) {
            return 0;
        }
        float keptProgress = progress(totalPoints);
        return pointsForLevel(target) + Math.round(keptProgress * pointsToNext(target));
    }

    /**
     * The total a bank becomes when it is set to exactly {@code level}, at the start of it.
     *
     * <p>No progress is kept, unlike {@link #withLevelsAdded}: "set to level seven" names a place, and a
     * command that put the player a little past it would be answering a different question.
     */
    public static long atLevel(int level) {
        return pointsForLevel(Math.max(0, level));
    }
}
