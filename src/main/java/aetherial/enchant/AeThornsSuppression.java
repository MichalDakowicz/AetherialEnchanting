package aetherial.enchant;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * The one decision {@link SuppressionWindow} is carrying: <b>this armour piece's Thorns already turned
 * inward, so it must not also go outward.</b>
 *
 * <p>Section 7 says the thorns turn inward. Half of that is the wearer taking the damage, which
 * {@link AeBacklashHandler} does on the damage event. The other half is vanilla <i>not</i> firing the
 * retaliation it would otherwise fire off the same piece a moment later — without it the row reads as "thorns
 * go both ways", which is a bonus rather than a backlash.
 *
 * <p><b>Armed per piece and per enchantment, not per player.</b> The roll is per armour piece, so a player in
 * four pieces can have one backlash and three that did not. Suppressing everything would turn one unlucky
 * boot into a hit that no piece retaliated for. The enchantment is remembered alongside the stack because the
 * suppression cancels one enchantment's whole {@code post_attack}, and cancelling that for an enchantment
 * which did not backlash would silently eat another mod's effect.
 *
 * <p><b>Compared by identity on purpose.</b> Two armour pieces with the same enchantments are equal by value
 * and are not the same piece; the thing suppressed is the stack that rolled, not one that looks like it.
 * Enchantments are registry singletons, so identity is their equality too.
 */
public final class AeThornsSuppression {
    /**
     * One enchantment on one item stack, suppressed for the rest of this tick.
     *
     * @param stack       the armour piece that rolled, held for identity comparison and nothing else.
     * @param enchantment the enchantment whose backlash replaced its own effect.
     */
    public record Piece(ItemStack stack, Holder<Enchantment> enchantment) {}

    /**
     * Static because the mixin that reads it has nowhere to be handed anything: it injects into a vanilla
     * method whose arguments were fixed by Mojang. Server thread only, like the window itself.
     */
    private static final SuppressionWindow<Piece> WINDOW = new SuppressionWindow<>();

    private AeThornsSuppression() {}

    /**
     * Records what this hit decided for this victim, replacing whatever the last hit decided.
     *
     * <p>Called on <b>every</b> incoming hit the mod looks at, including the overwhelming majority that
     * decided nothing — an empty list is how the previous hit's decision stops being true. See the window's
     * javadoc for why that cannot be left to the tick check alone.
     */
    public static void arm(Entity victim, long tick, List<Piece> pieces) {
        WINDOW.arm(victim.getId(), tick, pieces);
    }

    /** Whether vanilla's own effect for this enchantment, on this piece, was replaced by a backlash this tick. */
    public static boolean suppresses(Entity victim, long tick, ItemStack stack, Enchantment enchantment) {
        return WINDOW.suppresses(victim.getId(), tick,
            piece -> piece.stack() == stack && piece.enchantment().value() == enchantment);
    }
}
