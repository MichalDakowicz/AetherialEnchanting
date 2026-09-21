package aetherial.essence;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import aetherial.registry.AeAttachments;

/**
 * Where essence comes from, and what happens to it when you die.
 *
 * <p>Section 10 says essence is renewable, is banked from world one, and must never dead-end — and never says
 * what produces it. The user named three candidates: mob kills, the magician's trades, and a ritual that
 * converts experience to essence. <b>Mob kills are first because they are the only one of the three that is not
 * behind an unbuilt subsystem</b>: the magician needs a villager profession that does not exist and whose trades
 * are still-open 1–5, and an experience ritual needs section 3's ritual staging and the altar's commit surface.
 *
 * <p><b>Essence behaves like a second experience bar</b> (settled 2026-09-21), and that shapes both halves of
 * this class. A kill does not put essence into the bank — it <b>scatters motes on the ground</b> that a player
 * walks over, the same way experience arrives. And a death does not keep the bank — it scatters part of it and
 * loses the rest, the same way experience leaves.
 *
 * <p><b>Nothing is taken from the player's experience.</b> The drop event is not cancelled and the dropped
 * experience is not reduced: essence is scattered <i>beside</i> the experience, not out of it. Taking a cut
 * would quietly tax vanilla enchanting, which section 1 is explicit about not doing — and extraction already
 * charges experience separately (section 5), so experience would be paying twice.
 *
 * <p>Game bus rather than the mod bus, and registered explicitly from the mod constructor, so that the entry
 * point stays the one honest answer to what this mod listens to.
 */
public final class AeEssenceSources {
    private AeEssenceSources() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeEssenceSources::onExperienceDropped);
        gameBus.addListener(AeEssenceSources::onDeath);
        gameBus.addListener(AeEssenceSources::onClone);
    }

    /**
     * Scatters essence where a mob died.
     *
     * <p>{@code LivingExperienceDropEvent} is the right hook rather than {@code LivingDeathEvent}, and not only
     * for convenience: it carries both the attacking player and <i>what the kill was worth</i>, where death
     * would leave the second to be recovered from a protected method. It also already encodes the conditions
     * under which a kill counts at all — a mob that drops no experience, because nothing player-shaped killed
     * it or because the game decided otherwise, is simply not a source.
     *
     * <p><b>Motes on the ground rather than a number in the bank.</b> That is the visible half of essence being
     * a second experience bar: a kill you did not see pay out is a kill that taught the player nothing about
     * where essence comes from.
     *
     * <p><b>Players are excluded.</b> A dying player drops experience too, and scattering essence for that
     * would make PvP an essence farm and put a currency on killing people — neither of which is anywhere in the
     * spec. The guard is on the victim, not the attacker. It also keeps this listener from firing on the death
     * handled below, which would double the scatter.
     */
    private static void onExperienceDropped(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof Player) {
            return;
        }
        if (!(event.getAttackingPlayer() instanceof ServerPlayer player)
                || !(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }

        // The roll is taken here and the arithmetic is not, so that EssenceGain stays unit-testable -- the same
        // split BacklashChance uses. Level.random is protected at 26.2, so this goes through the entity.
        int scattered = EssenceGain.forExperience(event.getDroppedExperience(), player.getRandom().nextDouble());
        if (scattered > 0) {
            EssenceOrb.award(level, event.getEntity().position(), scattered);
        }
    }

    /**
     * Scatters part of a dead player's bank, exactly as vanilla scatters experience.
     *
     * <p>Seven points a level, capped at a hundred — {@link EssenceLevels#dropOnDeath}. <b>The rest is not
     * dropped and is not kept</b>: it is gone, which is what makes the bar a real thing to protect rather than
     * a number that only ever grows. The losing half is not done here but by <i>omission</i>: the attachment is
     * deliberately not {@code copyOnDeath}, so the respawned player starts from nothing unless
     * {@link #onClone} decides otherwise.
     *
     * <p>Nothing is scattered when {@code keepInventory} is on, for the same reason vanilla keeps experience
     * then: a world with that rule set has opted out of death costing anything.
     */
    private static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || !(player.level() instanceof ServerLevel level)
                || level.getGameRules().get(GameRules.KEEP_INVENTORY)) {
            return;
        }

        int scattered = EssenceLevels.dropOnDeath(AeEssence.balance(player));
        if (scattered > 0) {
            EssenceOrb.award(level, player.position(), scattered);
        }
    }

    /**
     * Carries the bank across a respawn, but only when it should survive.
     *
     * <p>This exists because the attachment is <b>not</b> {@code copyOnDeath}. That was the right setting when
     * essence was a hidden balance that death had no business touching; now that it is a second experience bar,
     * death has to cost something, so the default had to become "lose it" and the exceptions had to become
     * explicit. The two exceptions are the ones vanilla makes for experience:
     *
     * <ul>
     *   <li><b>Returning from the End</b> — {@code wasDeath} is false, nobody died, and losing a bank to a
     *       credits screen would be absurd.</li>
     *   <li><b>{@code keepInventory}</b> — a world with that rule has opted out of death costing anything, and
     *       {@link #onDeath} declines to scatter for the same reason.</li>
     * </ul>
     */
    private static void onClone(PlayerEvent.Clone event) {
        LivingEntity original = event.getOriginal();
        if (!(event.getEntity() instanceof ServerPlayer respawned) || !(original instanceof Player before)) {
            return;
        }

        boolean keepsEverything = !event.isWasDeath()
            || respawned.level().getGameRules().get(GameRules.KEEP_INVENTORY);
        if (!keepsEverything) {
            return;
        }

        // Read through AeEssence rather than the attachment, so this cannot disagree with every other reader
        // about what an absent attachment means.
        respawned.setData(AeAttachments.ESSENCE, AeEssence.of(before));
    }
}
