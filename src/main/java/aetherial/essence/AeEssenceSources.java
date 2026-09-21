package aetherial.essence;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;

/**
 * Where essence comes from. Currently one source: <b>killing things.</b>
 *
 * <p>Section 10 says essence is renewable, is banked from world one, and must never dead-end — and never says
 * what produces it. The user named three candidates: mob kills, the magician's trades, and a ritual that
 * converts experience to essence. <b>Mob kills are first because they are the only one of the three that is not
 * behind an unbuilt subsystem</b>: the magician needs a villager profession that does not exist and whose trades
 * are still-open 1–5, and an experience ritual needs section 3's ritual staging and the altar's commit surface,
 * neither of which is built. Kills need one listener, and they make "you arrive at your first altar with a bank
 * already accumulated" literally true on the first night of a world.
 *
 * <p><b>Nothing is taken from the player.</b> The event is not cancelled and the dropped experience is not
 * reduced: essence is banked <i>beside</i> the experience, not out of it. Taking a cut would quietly tax vanilla
 * enchanting, which section 1 is explicit about not doing — and extraction already charges experience
 * separately (section 5), so experience would be paying twice.
 *
 * <p>Game bus rather than the mod bus, and registered explicitly from the mod constructor, so that the entry
 * point stays the one honest answer to what this mod listens to.
 */
public final class AeEssenceSources {
    private AeEssenceSources() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeEssenceSources::onExperienceDropped);
    }

    /**
     * Banks essence for the player who earned the kill.
     *
     * <p>{@code LivingExperienceDropEvent} is the right hook rather than {@code LivingDeathEvent}, and not only
     * for convenience: it carries both the attacking player and <i>what the kill was worth</i>, where death
     * would leave the second to be recovered from a protected method. It also already encodes the conditions
     * under which a kill counts at all — a mob that drops no experience, because nothing player-shaped killed
     * it or because the game decided otherwise, is simply not a source.
     *
     * <p><b>Players are excluded.</b> A dying player drops experience too, and banking essence for that would
     * make PvP an essence farm and put a currency on killing people — neither of which is anywhere in the spec.
     * The guard is on the victim, not the attacker.
     *
     * <p>Read-only with respect to the event. See the class javadoc: the experience is not touched.
     */
    private static void onExperienceDropped(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof Player) {
            return;
        }
        if (!(event.getAttackingPlayer() instanceof ServerPlayer player)) {
            return;
        }

        // The roll is taken here and the arithmetic is not, so that EssenceGain stays unit-testable -- the same
        // split BacklashChance uses. Level.random is protected at 26.2, so this goes through the entity.
        int gained = EssenceGain.forExperience(event.getDroppedExperience(), player.getRandom().nextDouble());
        if (gained > 0) {
            AeEssence.gain(player, gained);
        }
    }
}
