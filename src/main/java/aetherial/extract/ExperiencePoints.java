package aetherial.extract;

/**
 * A player's experience as a number of <b>points</b>, rather than as a number of levels.
 *
 * <p>The user's decision, and it is a balance one rather than a convenience one. Vanilla charges enchanting and
 * anvil work in <i>levels</i>, and a level is not a fixed amount of experience: the bar from 29 to 30 is 109
 * points and the bar from 0 to 1 is 7. A price of "five levels" therefore costs a late-game player something
 * like eight times what it costs a new one, for the same service. Charging points makes the altar's price the
 * same wherever a player is on the curve, which is what "more balanced for higher player levels" asks for.
 *
 * <p><b>This class exists because the game will not answer the question.</b> {@code Player.totalExperience}
 * looks like the balance and is not: {@code giveExperienceLevels} — which is what the enchanting table, the
 * anvil and {@code /xp levels} all go through — moves {@code experienceLevel} without touching it, so the
 * field drifts from the truth the moment a player touches a vanilla surface. The only trustworthy reading is
 * derived from {@code experienceLevel} and {@code experienceProgress}, and that needs the size of every bar
 * below the current one, which {@code Player.getXpNeededForNextLevel} cannot give because it only ever answers
 * for the level the player is standing on.
 *
 * <p>So {@link #barSize} <b>mirrors vanilla's curve</b>, which is a duplication and is called out as one. It
 * is checked against the decompiled 26.2 {@code Player.getXpNeededForNextLevel} and pinned by a unit test that
 * asserts the three well-known totals; if a future version changes the curve, that test is what notices.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule.
 */
public final class ExperiencePoints {
    /** Where vanilla's curve changes slope the first time. */
    private static final int FIRST_BEND = 15;

    /** And the second. Past here every bar is nine points wider than the last. */
    private static final int SECOND_BEND = 30;

    private ExperiencePoints() {}

    /**
     * How many points the bar at {@code level} holds — the cost of going from {@code level} to {@code level+1}.
     *
     * <p>A negative level answers with the level-zero bar rather than throwing. Nothing in the mod can produce
     * one, but this is arithmetic a GUI may call while a player is mid-respawn, and a crash there would be a
     * worse bug than a wrong number by seven.
     */
    public static int barSize(int level) {
        if (level >= SECOND_BEND) {
            return 112 + (level - SECOND_BEND) * 9;
        }
        if (level >= FIRST_BEND) {
            return 37 + (level - FIRST_BEND) * 5;
        }
        return 7 + Math.max(0, level) * 2;
    }

    /**
     * Everything the player has, in points.
     *
     * <p>{@code progress} is vanilla's {@code experienceProgress}, the {@code [0, 1)} fraction of the current
     * bar. It is <b>floored</b> rather than rounded, because rounding up would let a player buy something they
     * cannot pay for by up to half a point and leave the charge to clamp — and a charge that clamps is a
     * purchase that silently cost less than it said.
     */
    public static int total(int level, float progress) {
        int whole = 0;
        for (int below = 0; below < Math.max(0, level); below++) {
            whole += barSize(below);
        }
        return whole + (int) Math.floor(Math.max(0.0F, progress) * barSize(level));
    }

    /**
     * The inverse of {@link #total}: which level a number of points puts a player on.
     *
     * <p>Walked rather than solved, because the curve is three straight lines and the closed form is three
     * quadratics with two boundary cases — arithmetic that is easy to get subtly wrong and impossible to read.
     * The loop runs once per level and is called from a GUI at most a handful of times a frame.
     */
    public static int levelFor(int points) {
        int level = 0;
        int remaining = Math.max(0, points);
        while (remaining >= barSize(level)) {
            remaining -= barSize(level);
            level++;
        }
        return level;
    }

    /**
     * The first whole level whose starting balance can pay {@code cost} points.
     *
     * <p>This is the fallback for a player who cannot currently afford a displayed price. {@link #levelFor}
     * rounds down because it answers where a point total lands; a requirement must round the other way, or a
     * cost eight points deep would claim level one is enough even though level one starts with only seven.
     */
    public static int levelRequiredFor(int cost) {
        int points = Math.max(0, cost);
        int level = levelFor(points);
        return total(level, 0.0F) < points ? level + 1 : level;
    }

    /**
     * How many whole levels a price in points would cost <b>this</b> player, from where they are standing.
     *
     * <p><b>A display conversion, and nothing charges through it.</b> The mod's prices are and stay points —
     * that is the decision this class exists for, and the class javadoc argues it at length: a price in levels
     * costs a late-game player something like eight times what it costs a new one for the same service. What
     * the user asked for is the other half of that, which is not a contradiction: <i>charge the flat thing, and
     * show the player what it means to them</i>. A veteran sees a smaller number than a novice for the same
     * price, because for them it genuinely is smaller — that is the balance decision becoming visible rather
     * than being undone by the display.
     *
     * <p>Measured as the drop in the player's own level, not as {@code levelFor(cost)}. Those differ and only
     * the first is true: the bars are not the same size, so what a price costs depends on which bars it eats,
     * which depends on where the player is. {@code levelFor(850)} is a fact about 850 points; this is a fact
     * about this player paying it.
     *
     * <p>Clamps at zero rather than going negative, so a price the player cannot afford reads as "all of them"
     * instead of as a nonsense. That case is unreachable from the price line — the verdict refuses first — but
     * it is reachable from a row, which is priced whether or not it can be paid for.
     */
    public static int levelsToSpend(int currentPoints, int cost) {
        return levelFor(currentPoints) - levelFor(Math.max(0, currentPoints - Math.max(0, cost)));
    }
}
