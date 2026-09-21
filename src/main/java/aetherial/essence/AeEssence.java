package aetherial.essence;

import java.util.Optional;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import aetherial.registry.AeAttachments;

/**
 * Essence as it lives on a player.
 *
 * <p>The one place that knows the attachment exists. Everything else — the altar's panel, a refill, an
 * extraction's price — asks in terms of a player and gets a number, so none of them can disagree about what an
 * absent attachment means. That is the same shape {@code AeIntegrity} has over the item component, and for the
 * same reason.
 *
 * <p><b>Absence is not meaningful here, which is the one way this differs from integrity.</b> An item either
 * has a pool or has never had one, and collapsing those is a bug. A player has always had a bank; a player who
 * has never earned any essence has a bank of zero. So the reads below default rather than returning an
 * {@link Optional}, and there is no {@code hasBank}.
 *
 * <p><b>Writes take a {@link ServerPlayer} so that a client-side write is a compile error.</b> The bank is
 * authoritative state that the server sends down on every change; a client that wrote its own copy would
 * disagree with the server until the next sync and would show the player a balance they do not have. Reads take
 * a plain {@link Player}, because the client is meant to read — that is what the sync is for.
 */
public final class AeEssence {
    private AeEssence() {}

    /** This player's bank. Never null: a player who has never earned any has {@link Essence#EMPTY}. */
    public static Essence of(Player player) {
        return player.getData(AeAttachments.ESSENCE);
    }

    /** The figure a surface shows. */
    public static int balance(Player player) {
        return of(player).amount();
    }

    /** Whether this player could pay {@code cost}. Safe on either side — a gate the GUI greys out with. */
    public static boolean canAfford(Player player, int cost) {
        return of(player).canAfford(cost);
    }

    /**
     * Banks {@code gained} more, and returns the new balance.
     *
     * <p>Nothing calls this yet, and that is the honest state of section 10 rather than an oversight: <b>where
     * essence comes from is undecided</b>. The section says only that it is renewable and bankable from world
     * one, and still-open 5 asks whether the magician is the first source or one of several. Until that is
     * answered the bank is reachable in a live game through a command and nothing else — exactly where the
     * integrity pool sat before the altar could grant one.
     */
    public static int gain(ServerPlayer player, int gained) {
        Essence banked = of(player).gain(gained);
        player.setData(AeAttachments.ESSENCE, banked);
        return banked.amount();
    }

    /**
     * Pays {@code cost} from this player's bank, or leaves it untouched.
     *
     * @return whether the payment went through. <b>False means nothing was taken</b> — {@link Essence#spend}
     *         refuses rather than clamping, so a caller that ignores this performs a free ritual rather than an
     *         underpaid one. Check it before doing the thing the player is paying for, never after.
     */
    public static boolean spend(ServerPlayer player, int cost) {
        Optional<Essence> paid = of(player).spend(cost);
        paid.ifPresent(remaining -> player.setData(AeAttachments.ESSENCE, remaining));
        return paid.isPresent();
    }
}
