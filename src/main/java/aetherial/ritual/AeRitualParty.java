package aetherial.ritual;

import java.util.Optional;
import java.util.UUID;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import aetherial.extract.AePurse;
import aetherial.extract.Purse;

/** A real player as a {@link RitualParty}, found again by id at every checkpoint. */
public final class AeRitualParty {
    private AeRitualParty() {}

    /**
     * The player who committed a ritual.
     *
     * <p><b>By id, not by object.</b> A ritual outlives the {@code ServerPlayer} it began with whenever the player
     * dies and respawns partway through, and one held by reference would go on charging and handing books to an
     * entity that has left the world.
     */
    public static RitualParty.Resolver of(ServerPlayer player) {
        UUID id = player.getUUID();
        return level -> Optional.ofNullable(level.getServer().getPlayerList().getPlayer(id)).map(AeRitualParty::party);
    }

    public static RitualParty.Resolver forRune(ServerPlayer player) {
        UUID id = player.getUUID();
        return level -> Optional.ofNullable(level.getServer().getPlayerList().getPlayer(id))
            .map(found -> party(found, false));
    }

    private static RitualParty party(ServerPlayer player) {
        return party(player, true);
    }

    private static RitualParty party(ServerPlayer player, boolean altar) {
        return new RitualParty() {
            @Override
            public Purse purse() {
                return altar ? AePurse.forAltar(player) : AePurse.of(player);
            }

            @Override
            public void receive(ItemStack stack) {
                // Dropped at their feet when the inventory is full, which is what every vanilla surface does and
                // is the only alternative to deleting what they just paid for.
                if (!player.getInventory().add(stack)) {
                    player.drop(stack, false);
                }
            }

            @Override
            public void tell(Component message) {
                player.sendSystemMessage(message, true);
            }

            @Override
            public Optional<ServerPlayer> player() {
                return Optional.of(player);
            }
        };
    }
}
