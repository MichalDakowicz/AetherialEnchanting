package aetherial.extract;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import aetherial.essence.AeEssence;

/**
 * A real player's pockets, behind {@link Purse}.
 *
 * <p>The only class that pairs the mod's own currency with vanilla's. Keeping that pairing in one place is
 * what lets {@link AeExtraction} charge the currencies it needs without knowing that one is a data attachment
 * and the other is three fields on {@code Player} that do not agree with each other — see
 * {@link ExperiencePoints} for the second of those.
 */
public final class AePurse {
    private AePurse() {}

    /** Keep Creative's altar exemption out of unrelated spending surfaces and attachment reads. */
    public static Purse forAltar(ServerPlayer player) {
        return player.hasInfiniteMaterials() ? Purse.free() : of(player);
    }

    public static Purse readingAltar(Player player) {
        return player.hasInfiniteMaterials() ? Purse.free() : reading(player);
    }

    /**
     * The spending purse. Takes a {@link ServerPlayer} for the same reason {@code AeEssence}'s writes do: a
     * client-side spend has to be a compile error rather than a desync.
     */
    public static Purse of(ServerPlayer player) {
        return new Purse() {
            @Override
            public int essence() {
                return AeEssence.balance(player);
            }

            @Override
            public int experiencePoints() {
                return ExperiencePoints.total(player.experienceLevel, player.experienceProgress);
            }

            @Override
            public boolean take(int essence, int experiencePoints) {
                // Checked before either is touched, because only the essence half can refuse and
                // giveExperiencePoints clamps at zero rather than failing -- so charging in sequence would
                // quietly under-bill a player who was short of experience but flush with essence.
                if (this.essence() < essence || this.experiencePoints() < experiencePoints) {
                    return false;
                }
                if (!AeEssence.spend(player, essence)) {
                    return false;
                }
                player.giveExperiencePoints(-experiencePoints);
                return true;
            }
        };
    }

    /**
     * What a screen has: the same two figures, and no way to spend them.
     *
     * <p>Takes a plain {@link Player} because reading is what the sync is for, and the client is meant to
     * reach the same verdict the server will.
     */
    public static Purse reading(Player player) {
        return Purse.readOnly(
            AeEssence.balance(player),
            ExperiencePoints.total(player.experienceLevel, player.experienceProgress));
    }
}
