package aetherial.enchant;

import java.util.function.DoubleSupplier;

import net.minecraft.server.level.ServerLevel;

/**
 * The rolls a backlash is decided by, and the one place a test can hold them still.
 *
 * <p>{@link AeBacklashRoll#roll} has taken its rolls as a parameter since it was written, and its javadoc has
 * always said why: <i>so a gametest can make a backlash certain instead of swinging until one happens</i>.
 * Every caller then handed it the level's own random, which left the promise unreachable — and that was not a
 * missed opportunity, it was a defect that cost real test runs.
 *
 * <p><b>What it cost, written out because the shape of the failure is the lesson.</b> Section 9's enchantments
 * are dangerous from level one, so a vein-mining pickaxe rolls {@code BacklashChance.BASE_CHANCE} — five per
 * cent — on <i>every</i> strike. Across the half-dozen strikes the utility gametests make between them that
 * fires about one run in three. A fired backlash cancels the {@code BreakBlockEvent} the case is asserting on,
 * so whichever case the coin happened to land on is the one that failed; the next run landed elsewhere or
 * nowhere. The result was a suite that failed intermittently, never in the same place, and never on a rerun —
 * which reads as a flaky test harness rather than as a mod rolling dice inside somebody else's test.
 *
 * <p><b>The seam is a {@link DoubleSupplier}, not a {@code RandomSource}</b>, because a roll in {@code [0, 1)}
 * is the whole of what the backlash ever asks for. Holding a {@code RandomSource} still would mean stubbing
 * thirty methods nothing calls; holding this one is {@code () -> 1.0}. It also makes the roll's dependency
 * honest at the signature: {@code AeBacklashRoll} does not want randomness, it wants one number per
 * enchantment.
 *
 * <p><b>Held for the whole gametest server rather than per test.</b> The default under
 * {@code runGameTestServer} is {@link #NEVER}, because no case wants to be ambushed by a coin flip and a case
 * that genuinely wants a backlash is the one that should have to say so. {@code AeGameTests.onRegisterTests}
 * installs it, behind the same {@code isGameTestServer()} guard everything else there sits behind.
 * <b>Nothing installs anything in production</b>, where the field stays null for the life of the process and
 * {@link #of} is one null check per swing.
 */
public final class AeBacklashDice {
    /**
     * Rolls so high that nothing ever fires.
     *
     * <p>Safe whatever {@code BacklashChance.MAX_CHANCE} is ever tuned to, one included:
     * {@link BacklashChance#fires} compares strictly less-than, so a roll of 1.0 loses even against a
     * certainty. That is worth relying on rather than re-deriving, because a "never" that quietly started
     * firing would put this bug back in a form nobody would look for twice.
     */
    public static final DoubleSupplier NEVER = () -> 1.0;

    /**
     * Rolls so low that everything which <i>can</i> fire does.
     *
     * <p>Not the same as "every enchantment backlashes". The two gates in {@link AeBacklashRoll} still apply,
     * so an at-cap Sharpness V is still left alone and an enchantment with no row in section 7's table is
     * still skipped. This forces the coin, never the rules — a test that wants to know whether an enchantment
     * is dangerous at all still has to ask the real question.
     */
    public static final DoubleSupplier ALWAYS = () -> 0.0;

    /** Null in production and in a dev client. Written once from the mod bus, read from the server thread. */
    private static volatile DoubleSupplier held;

    private AeBacklashDice() {}

    /** The rolls this level's backlashes are decided by: its own random, unless something is holding them. */
    public static DoubleSupplier of(ServerLevel level) {
        DoubleSupplier fixed = held;
        return fixed != null ? fixed : level.getRandom()::nextDouble;
    }

    /**
     * Holds every backlash roll to one value, or releases them with null. <b>Gametests only.</b>
     *
     * <p>Null rather than a separate {@code release()} so that a caller forcing a backlash for one assertion
     * can restore <i>whatever was there before</i> in a finally block, without having to know that the
     * gametest server holds {@link #NEVER} underneath it. A test that released instead would hand the cases
     * after it back to the live random, which is the bug this class exists for.
     */
    public static void hold(DoubleSupplier rolls) {
        held = rolls;
    }

    /** What is being held, or null if the rolls are the level's own. For a test restoring what it replaced. */
    public static DoubleSupplier heldRolls() {
        return held;
    }
}
