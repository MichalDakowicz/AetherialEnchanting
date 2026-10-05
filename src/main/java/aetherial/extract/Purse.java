package aetherial.extract;

/**
 * What a ritual can see of a player's pockets, and the one way it is allowed to reach into them.
 *
 * <p><b>An interface rather than a {@code ServerPlayer} parameter, and the reason is a trap rather than a
 * taste.</b> Essence lives in a <i>synced</i> data attachment, and at 26.2 the first {@code getData} on a
 * holder that has no value materialises the default <i>and syncs it</i> — through
 * {@code AttachmentSync.syncUpdate}, which dereferences {@code player.connection} with no null check. A mock
 * server player has no connection, so <b>merely asking a mock what its balance is throws</b>. That is written
 * up in {@code docs/API-NOTES-26.2.md} under <i>the trap this leaves in gametests</i>, and it already cost
 * {@code RenewalTests} a case that was dropped rather than worked around.
 *
 * <p>Dropping a case is the right answer when the untestable part is the whole feature. It is the wrong answer
 * here: extraction's most important property is that <b>a refusal costs nothing</b>, and that is a statement
 * about the pockets. So the pockets get a seam. This is the same move {@code AeBacklashDice} made for the
 * backlash coin, for the same reason — a gametest cannot control the real thing, and the thing under test is
 * what the code does with it.
 *
 * <p><b>Taking is one call, not two.</b> Essence and experience are separate currencies with separate stores
 * and only one of them can refuse, so a caller charging them in sequence has a window where the first is gone
 * and the second cannot be paid. Making the pair atomic puts that window inside one implementation instead of
 * inside every caller.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule. {@code AePurse} is the
 * implementation that knows what a player is.
 */
public interface Purse {
    /** What is banked. Zero for a player who has never earned any — there is no "no bank" state. */
    int essence();

    /**
     * Experience in <b>points</b>, not levels.
     *
     * <p>The unit is the user's decision about pricing and is argued in {@link ExperiencePoints}; it is named
     * in the method rather than left to a comment because a purse that answered in levels would still compile
     * against every caller here and would be wrong by a factor that grows with the player.
     */
    int experiencePoints();

    /**
     * Pays both, or pays neither.
     *
     * @return whether the payment went through. <b>False means nothing was taken</b>, so a caller that ignores
     *         it performs a free ritual rather than an underpaid one.
     */
    boolean take(int essence, int experiencePoints);

    /** Altar resource exemption; a large balance alone must never waive physical ingredients. */
    default boolean isFree() {
        return false;
    }

    static Purse free() {
        return new Purse() {
            @Override
            public int essence() { return Integer.MAX_VALUE; }

            @Override
            public int experiencePoints() { return Integer.MAX_VALUE; }

            @Override
            public boolean isFree() { return true; }

            @Override
            public boolean take(int essence, int experiencePoints) {
                return essence >= 0 && experiencePoints >= 0;
            }
        };
    }

    /**
     * A purse that can be read and never spent — what a screen drawing a price has.
     *
     * <p>Exists so that the client can reach the same verdict the server will without being handed anything it
     * could spend. {@link #take} returning false rather than throwing is deliberate: a client that somehow
     * reached it should refuse the ritual, not crash the player out of the game.
     */
    static Purse readOnly(int essence, int experiencePoints) {
        return new Purse() {
            @Override
            public int essence() {
                return essence;
            }

            @Override
            public int experiencePoints() {
                return experiencePoints;
            }

            @Override
            public boolean take(int spentEssence, int spentExperience) {
                return false;
            }
        };
    }
}
