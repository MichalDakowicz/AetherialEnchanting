package aetherial.enchant;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import aetherial.enchant.SuspendRules.State;
import aetherial.registry.AeAttachments;

/**
 * Suspend in the world: a drawn bow caps its holder's fall.
 *
 * <p><b>Run from {@code Player.travel}, on whichever side is simulating that player.</b> Player movement is
 * client-authoritative: a real player's descent is computed by their {@code LocalPlayer} and the server takes the
 * positions it is sent. The server also runs {@code travel} for its own {@code ServerPlayer}, and a gametest mock
 * player is simulated there alone. So the hook is common code with no side check, and each side works from its own
 * use-item state and its own view of the body, so nothing needs sending. A client-only hook would leave the
 * gametests with nothing to test; a server-only one would do nothing at all to a real player, whose server-side
 * position is reset to the last accepted packet after every tick.
 *
 * <p><b>Fall distance is deliberately left alone.</b> Suspend is slow fall only (the user's answer, over fall-damage
 * immunity), so the capped descent accumulates in {@code checkFallDamage} exactly as any other, and on a real server
 * the distance comes from the client's position packets through {@code doCheckFallDamage} regardless. A long slow
 * drop still hurts on landing. Vanilla's Slow Falling effect is the thing that would have broken that: {@code aiStep}
 * resets fall distance every tick while it is active.
 */
public final class AeSuspend {
    private AeSuspend() {}

    /**
     * Decides this movement tick, and caps the velocity {@code travel} is about to move by.
     *
     * <p>Capping <b>before</b> the move is what makes a draw that completes mid-fall take hold on that very tick,
     * rather than moving once more at the old speed; {@link #afterTravel} caps the stored result again.
     *
     * <p>Everyone who is not drawing a bow and holds no Suspend state leaves at the first test, before the
     * enchantment registry is asked anything, since this runs every tick for every simulated player.
     */
    public static void beforeTravel(Player player) {
        State existing = player.getExistingDataOrNull(AeAttachments.SUSPEND);
        State previous = existing == null ? State.IDLE : existing;
        int level = drawnLevel(player);
        if (level == 0 && previous.equals(State.IDLE)) {
            return;
        }

        State next = SuspendRules.step(previous, level, player.getTicksUsingItem(), airborne(player));
        if (next.equals(State.IDLE)) {
            if (existing != null) {
                player.removeData(AeAttachments.SUSPEND);
            }
        } else if (!next.equals(previous)) {
            player.setData(AeAttachments.SUSPEND, next);
        }
        if (next.capped()) {
            cap(player);
        }
    }

    /**
     * Caps the velocity {@code travel} leaves behind, so the stored speed matches the motion.
     *
     * <p>Without this the move was capped but the stored speed went on gaining gravity underneath: {@code
     * travelInAir} subtracts gravity after the move, so the velocity read between ticks sat at -0.2 for a player
     * moving 0.125. That number is not only cosmetic — a loosed arrow inherits the shooter's known movement, and
     * Landmark predicts from the same — and the first tick after the cap lifts would have been a sudden jump in
     * speed. Reading back this tick's decision rather than recomputing it keeps both ends of the travel in
     * agreement even if the move changed the answer (landing, entering water).
     */
    public static void afterTravel(Player player) {
        State state = player.getExistingDataOrNull(AeAttachments.SUSPEND);
        if (state != null && state.capped()) {
            cap(player);
        }
    }

    /**
     * Multiplier for the player's air acceleration this tick.
     *
     * <p>Applied to {@code Player.getFlyingSpeed}, which {@code getFrictionInfluencedSpeed} reads only while the
     * player is off the ground, inside the {@code travelInAir} this tick's decision was made for. The bow's input
     * cut is a separate, client-side scaling of the movement input in {@code LocalPlayer.modifyInput} and is left
     * in place: the two multiply, as the user chose.
     */
    public static float airControl(Player player) {
        State state = player.getExistingDataOrNull(AeAttachments.SUSPEND);
        return state != null && state.airControl() ? SuspendRules.AIR_CONTROL_MULTIPLIER : 1.0F;
    }

    private static void cap(Player player) {
        Vec3 movement = player.getDeltaMovement();
        double vertical = SuspendRules.capFall(movement.y);
        if (vertical != movement.y) {
            player.setDeltaMovement(movement.x, vertical, movement.z);
        }
    }

    /**
     * The Suspend level of the bow being drawn, or zero.
     *
     * <p>The use item rather than a hand slot, so a bow drawn from the offhand counts and a Suspend bow merely
     * carried does not. {@link BowItem} rather than the enchantable tag, because a crossbow's use ticks are its
     * charge, not a draw: one given Suspend by command must not slow a fall while it loads.
     */
    private static int drawnLevel(Player player) {
        if (!player.isUsingItem()) {
            return 0;
        }
        ItemStack bow = player.getUseItem();
        if (!(bow.getItem() instanceof BowItem)) {
            return 0;
        }
        return player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(AeEnchantments.SUSPEND).map(bow.getEnchantments()::getLevel).orElse(0);
    }

    /**
     * Off the ground and in none of the states whose vertical movement is somebody else's rule.
     *
     * <p>Flight and gliding have their own physics and are the obvious ones. A mount moves its rider. Fluids take
     * {@code travelInFluid}; NeoForge's {@code isInFluidType} covers modded fluids that path serves too, not only
     * water and lava. A climbable already caps descent at 0.15 and holds it on sneak, and levitation is an upward
     * drift a cap has no business with.
     */
    private static boolean airborne(Player player) {
        return !player.onGround()
            && !player.getAbilities().flying
            && !player.isFallFlying()
            && !player.isPassenger()
            && !player.isInWater()
            && !player.isInLava()
            && !player.isInFluidType()
            && !player.onClimbable()
            && !player.hasEffect(MobEffects.LEVITATION);
    }
}
