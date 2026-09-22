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
}
