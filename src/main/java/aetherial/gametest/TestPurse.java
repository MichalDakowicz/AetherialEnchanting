package aetherial.gametest;

import aetherial.extract.Purse;

/**
 * A player's pockets, faked, and recording what it was asked for.
 *
 * <p><b>Faked because the real thing cannot be reached from a gametest</b>, not because it is convenient.
 * Essence lives in a synced data attachment, and at 26.2 merely reading one on a mock server player throws —
 * the trap written up in {@code docs/API-NOTES-26.2.md} that already cost {@code RenewalTests} a case. That is
 * why {@code AeExtraction} and {@code AeOverCapExtraction} take a {@link Purse} at all, and this is the only
 * step any case here fakes: the item, the room, the shelves, the library and the whole decision are real.
 *
 * <p><b>Not an empty stub.</b> It refuses what it cannot afford exactly as the real one does, because several
 * cases are about what happens when a payment fails — and a stub that always said yes would make the most
 * important assertion in either suite, <i>a refusal costs nothing</i>, pass for the wrong reason.
 *
 * <p>Shared by {@code ExtractionTests} and {@code OverCapRitualTests}. It started private to the first and was
 * lifted out when the second wanted the same recording behaviour; two copies would have drifted the first time
 * either suite learned something about how payment fails.
 */
final class TestPurse implements Purse {
    private int essence;

    private int experience;

    private int essenceSpent;

    private int experienceSpent;

    TestPurse(int essence, int experience) {
        this.essence = essence;
        this.experience = experience;
    }

    @Override
    public int essence() {
        return this.essence;
    }

    @Override
    public int experiencePoints() {
        return this.experience;
    }

    @Override
    public boolean take(int essence, int experiencePoints) {
        if (this.essence < essence || this.experience < experiencePoints) {
            return false;
        }
        this.essence -= essence;
        this.experience -= experiencePoints;
        this.essenceSpent += essence;
        this.experienceSpent += experiencePoints;
        return true;
    }

    /**
     * Empties the pockets without it counting as spending — the player paid for something else meanwhile.
     *
     * <p>For section 3's staging, where a ritual takes its price in instalments and the case worth having is the
     * one where the money runs out halfway.
     */
    void loseEverything() {
        this.essence = 0;
        this.experience = 0;
    }

    int essenceSpent() {
        return this.essenceSpent;
    }

    int experienceSpent() {
        return this.experienceSpent;
    }

    boolean spentNothing() {
        return this.essenceSpent == 0 && this.experienceSpent == 0;
    }
}
