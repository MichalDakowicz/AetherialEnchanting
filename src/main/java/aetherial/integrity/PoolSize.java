package aetherial.integrity;

/**
 * How big a pool an item earns — <b>still-open 22's first half, answered.</b>
 *
 * <p>Section 8 makes integrity the budget borrowed power is spent against, and left the number open. It is
 * decided here: <b>the pool scales with how much was borrowed</b>. Each enchantment on the item that can
 * backlash contributes a floor, and each level it sits past its own vanilla cap contributes more on top.
 *
 * <p><b>Why scaling rather than one flat number.</b> The flat reading was weighed and lost, and the reason is
 * that it punishes depth twice. A deeper item already backlashes more often — that is the whole of
 * {@code BacklashChance.PER_DEPTH} — so giving it the same budget as a shallow one would mean the deepest
 * levels ran dry several times faster while also being the levels that cost the most to reach. Scaling the pool
 * with the loan keeps §8's sentence true in both directions: more borrowed power means more to spend <i>and</i>
 * a faster rate of spending, so the item lasts about as long and is simply more dangerous throughout.
 *
 * <p>Keying it to the item's own durability was the third reading and lost hardest. §8 chose a second pool
 * precisely so that Mending could not make the whole system free, and tying integrity to the bar Mending
 * repairs would invite exactly that confusion back.
 *
 * <p><b>The floor term is what makes §9's base-timed enchantments work.</b> Siphon, Echo, Arcing and Stasis are
 * dangerous at level one, where the depth past the cap is zero — so a size that was purely a multiple of depth
 * would give them a pool of nothing, which under {@code Integrity}'s clamping is an item permanently at zero
 * integrity. The same argument, and the same shape, as {@code BacklashChance.BASE_CHANCE}.
 *
 * <p><b>The numbers here are provisional and this is their only home.</b> Not spelled out at any call site, so
 * a tuning pass is an edit to this file — the rule {@code BacklashChance}, {@code NativePowers} and
 * {@code ExtractionCost} are all under.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule.
 */
public final class PoolSize {
    /**
     * What one dangerous enchantment is worth before its depth is counted.
     *
     * <p>Twelve, against a drain of one per backlash, so a backlash-native enchantment at level one has a dozen
     * firings in it. At {@code BacklashChance.BASE_CHANCE} that is a couple of hundred uses — long enough that
     * running dry is a thing that happens to an item you have used, rather than a thing that happens in an
     * afternoon.
     */
    public static final int BASE = 12;

    /**
     * What each level past the vanilla cap adds.
     *
     * <p>Chosen against {@code BacklashChance.PER_DEPTH} rather than in isolation, which is the only way either
     * number means anything: both are linear, so the <i>ratio</i> is what decides whether depth makes an item
     * shorter-lived. Eight points per level against five percentage points per level leaves a deep item lasting
     * slightly longer in absolute uses than a shallow one — deliberately, because it also had to be pushed
     * further to get there and because Unbreaking's own row drains double.
     */
    public static final int PER_DEPTH = 8;

    /**
     * The largest pool an item can be granted.
     *
     * <p>A bound rather than a tuning number, and its job is the bar: {@code AeIntegrityDisplay} draws the pool
     * in a fixed number of pixels, so a pool of thousands would be a bar that never visibly moves. It also
     * keeps the figure on the tooltip readable. Unbreaking X on a declared ceiling of ten reaches 68, so this
     * is far above anything the shipped data can ask for and exists for a datapack that asks for more.
     */
    public static final int MAX = 255;

    private PoolSize() {}

    /**
     * What one enchantment at this depth contributes.
     *
     * <p>A negative depth is treated as no depth rather than as a discount. {@code OverCap.depthPastCap} never
     * returns one, but this is arithmetic over numbers read off an item component, and a negative subtracting
     * from the floor would hand out a smaller pool for a stranger item.
     */
    public static int forDepth(int depthPastCap) {
        return BASE + PER_DEPTH * Math.max(0, depthPastCap);
    }

    /**
     * The whole pool for an item, from the depths of every enchantment on it that can backlash.
     *
     * <p><b>Summed, so an item borrowing from two enchantments gets a bigger budget than one borrowing from
     * one.</b> That mirrors the drain exactly — {@code BacklashChance.drain} charges per firing, so a sword with
     * two dangerous enchantments spends twice as fast — and the two together are what keep a heavily enchanted
     * item comparable to a lightly enchanted one in how long it lasts, while being far more dangerous per use.
     *
     * <p>An empty array answers zero, which is the signal for "this item should not have a pool at all" rather
     * than "this item has an empty pool". The two are very different: a pool of zero is §8's depleted state, and
     * an item that cannot backlash must not be put in it.
     */
    public static int forDepths(int... depthsPastCap) {
        int total = 0;
        for (int depth : depthsPastCap) {
            total += forDepth(depth);
        }
        return Math.min(MAX, total);
    }
}
