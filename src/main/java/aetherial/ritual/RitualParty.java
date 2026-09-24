package aetherial.ritual;

import java.util.Optional;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import aetherial.extract.Purse;

/**
 * The player a ritual is being performed for: who pays, who receives what it makes, who is told how it went.
 *
 * <p><b>A seam, for the reason {@link Purse} is one.</b> A ritual takes its instalments over several seconds, so
 * it has to find its payer again at every checkpoint rather than hold on to one player object — a player who died
 * and respawned is a different {@code ServerPlayer}. And the only server player a gametest can build throws the
 * moment its essence is read (the synced-attachment trap in {@code docs/API-NOTES-26.2.md}), so a ritual typed on
 * {@code ServerPlayer} could never be run by a test at all. {@code AeRitualParty} is the real implementation.
 */
public interface RitualParty {
    /** What the ritual charges its instalments to. */
    Purse purse();

    /** Hands over something the ritual made — a book, most often. Never deletes it. */
    void receive(ItemStack stack);

    /** One line on the action bar. */
    void tell(Component message);

    /**
     * The player behind the party, for what only a player has — an enchantment seed to move on, a stat to count, an
     * advancement to trigger. Empty for a test's party, which is why a rite treats these as extras.
     */
    default Optional<ServerPlayer> player() {
        return Optional.empty();
    }

    /** Finds the party again, at every checkpoint. Empty means they have left the world. */
    @FunctionalInterface
    interface Resolver {
        Optional<RitualParty> resolve(ServerLevel level);
    }
}
