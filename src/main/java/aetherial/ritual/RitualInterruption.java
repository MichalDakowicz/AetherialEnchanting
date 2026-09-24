package aetherial.ritual;

/**
 * Why a ritual stopped before its result.
 *
 * <p><b>The user chose the list</b> (2026-09-24): a ritual is interrupted when the altar is broken or a component
 * it needs is removed — and deliberately <i>not</i> when the player walks away or takes a hit, which were both
 * offered and turned down. The wait is part of the cost; being made to stand guard over it was not wanted.
 *
 * <p>Three more are here because they are forced rather than chosen, and none of them punishes anything the
 * player did not do to themselves:
 *
 * <ul>
 *   <li>{@link #CANNOT_PAY} — the price is paid in instalments, so a player can run short partway through. The
 *       only alternatives are finishing the ritual unpaid, which is a free ritual, or stopping it.
 *   <li>{@link #ITEM_CHANGED} — the altar will not open while it works, so this is a backstop against another mod
 *       reaching into the block rather than a thing a player can cause.
 *   <li>{@link #PAYER_GONE} — the player logged out. Their pockets cannot be charged while they are not in the
 *       world, so the ritual cannot keep taking its instalments.
 * </ul>
 *
 * <p>Every one of them ends the ritual the same way: the item stays as it was, and nothing more is taken.
 * {@link RitualCost} carries why that needs no refund.
 */
public enum RitualInterruption {
    /** The altar was broken. Its worked item drops as the block does, unchanged. */
    ALTAR_BROKEN,

    /** A component the operation needed is gone: a Brazier, a stone, an offering, a shelf's room, a blank book. */
    ROOM_CHANGED,

    /** The player can no longer afford the rest of the price. */
    CANNOT_PAY,

    /** The worked item is not the one the ritual began on. */
    ITEM_CHANGED,

    /** The player who committed the ritual is no longer in the world. */
    PAYER_GONE;

    /** The action-bar line a player is told, where there is still a player to tell. */
    public String messageKey() {
        return "message.aetherial.ritual.interrupted." + this.name().toLowerCase(java.util.Locale.ROOT);
    }
}
