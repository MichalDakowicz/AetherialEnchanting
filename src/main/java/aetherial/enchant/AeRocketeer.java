package aetherial.enchant;

import aetherial.registry.AeAttachments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/** Rocket consumption stays on the server; takeoff motion uses the same collision physics on both sides. */
public final class AeRocketeer {
    public record Takeoff(double originY, long startedAt, long expiresAt, ItemStack rocket) {}
    public record HoverLift(double targetY, long expiresAt) {}

    private static final double HOVER_LIFT_SPEED = 0.25;

    private AeRocketeer() {}

    public static boolean usableWings(Player player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        return (chest.is(Items.ELYTRA) || AePhantomMantle.canGlide(chest))
            && LivingEntity.canGlideUsing(chest, EquipmentSlot.CHEST)
            && AeEnchantmentLevels.of(player.level(), chest, AeEnchantments.ROCKETEER) > 0;
    }

    public static boolean onInput(Player player, boolean wasJumping, boolean jumping) {
        if (!(player.level() instanceof ServerLevel) || wasJumping || !jumping) return false;
        if (player.isFallFlying() || AeAirborn.hovering(player)) {
            player.removeData(AeAttachments.ROCKETEER_PRESSES);
            return use(player);
        }
        return advancePress(player, wasJumping, jumping) && use(player);
    }

    private static boolean advancePress(Player player, boolean wasJumping, boolean jumping) {
        if (!canBeginLaunch(player)) {
            player.removeData(AeAttachments.ROCKETEER_PRESSES);
            return false;
        }
        RocketeerPresses.Result result = RocketeerPresses.step(player.getData(AeAttachments.ROCKETEER_PRESSES),
            player.level().getGameTime(), wasJumping, jumping);
        player.setData(AeAttachments.ROCKETEER_PRESSES, result.state());
        return result.doublePress();
    }

    private static ItemStack ammunition(Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(Items.FIREWORK_ROCKET) && !stack.isEmpty()) return stack;
        }
        return ItemStack.EMPTY;
    }

    public static boolean canTakeoff(Player player) {
        return player.onGround() && canBeginLaunch(player);
    }

    public static boolean canBeginLaunch(Player player) {
        return !player.isFallFlying() && !AeAirborn.hovering(player) && !takingOff(player)
            && eligible(player) && usableWings(player) && AeAirborn.level(player) > 0
            && !ammunition(player).isEmpty();
    }

    public static boolean takingOff(Player player) {
        return player.getExistingDataOrNull(AeAttachments.ROCKETEER_TAKEOFF) != null;
    }

    /** Prediction counts the same two presses; only a still-grounded launch adds an upward impulse. */
    public static boolean predictPress(Player player, boolean wasJumping, boolean jumping) {
        if (!player.level().isClientSide() || wasJumping || !jumping) return false;
        boolean paired = advancePress(player, wasJumping, jumping);
        if (paired && canTakeoff(player)) {
            prepareTakeoff(player, ItemStack.EMPTY);
            player.jumpFromGround();
        }
        return paired;
    }

    public static boolean canHoverLift(Player player) {
        return eligible(player) && usableWings(player) && AeAirborn.hovering(player) && !ammunition(player).isEmpty();
    }

    /** Prediction never spends inventory. The ordinary changed-input packet authorizes the same lift server-side. */
    public static void predictHoverLift(Player player) {
        if (player.level().isClientSide() && player instanceof RocketeerJumpInput input
                && input.aetherial$freshRocketeerJump() && canHoverLift(player)) {
            prepareHoverLift(player);
        }
    }

    private static void prepareHoverLift(Player player) {
        player.setData(AeAttachments.ROCKETEER_HOVER_LIFT,
            new HoverLift(player.getY() + RocketeerLaunch.HEIGHT, player.level().getGameTime() + 20));
    }

    public static boolean use(Player player) {
        if (!(player.level() instanceof ServerLevel world) || takingOff(player)
                || !eligible(player) || !usableWings(player)) return false;
        boolean takeoff = canTakeoff(player);
        boolean hoverLift = AeAirborn.hovering(player);
        boolean glideStart = !player.onGround() && canBeginLaunch(player);
        if (!takeoff && !hoverLift && !glideStart && !player.isFallFlying()) return false;
        ItemStack source = ammunition(player);
        if (source.isEmpty()) return false;
        ItemStack rocket = source.copyWithCount(1);
        if (takeoff) {
            prepareTakeoff(player, rocket);
            // Two input presses authorize the original ground takeoff without requiring two physical jumps.
            // An already airborne wearer starts rocket-powered gliding without another jump impulse.
            player.jumpFromGround();
        } else {
            if (glideStart) player.startFallFlying();
            if (!world.addFreshEntity(new FireworkRocketEntity(world, rocket, player))) {
                if (glideStart) player.stopFallFlying();
                return false;
            }
        }
        if (hoverLift) prepareHoverLift(player);
        source.consume(1, player);
        player.getInventory().setChanged();
        return true;
    }

    public static void prepareTakeoff(Player player, ItemStack rocket) {
        long now = player.level().getGameTime();
        // Hold the rocket until the apex. Spawning it on the ground would burn part of its normal duration
        // before gliding starts, and thrust while still rising would erase the two-block takeoff.
        player.setData(AeAttachments.ROCKETEER_TAKEOFF, new Takeoff(player.getY(), now, now + 40, rocket));
    }

    public static boolean launchJump(Player player, double gravity, float drag) {
        Takeoff takeoff = player.getExistingDataOrNull(AeAttachments.ROCKETEER_TAKEOFF);
        if (takeoff == null || !player.onGround() || takeoff.startedAt() != player.level().getGameTime()) return false;
        float velocity = AeBurden.jumpPower(player, (float) RocketeerLaunch.velocity(gravity, drag), gravity, drag);
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, velocity, motion.z);
        player.setOnGround(false);
        player.needsSync = true;
        net.neoforged.neoforge.common.CommonHooks.onLivingJump(player);
        return true;
    }

    public static void beforeTravel(Player player) {
        Takeoff takeoff = player.getExistingDataOrNull(AeAttachments.ROCKETEER_TAKEOFF);
        if (takeoff == null) return;
        long now = player.level().getGameTime();
        if (!eligible(player) || !usableWings(player) || AeAirborn.level(player) == 0
                || AeAirborn.hovering(player) || now >= takeoff.expiresAt()
                || player.onGround() && now > takeoff.startedAt()) {
            player.removeData(AeAttachments.ROCKETEER_TAKEOFF);
            return;
        }
        if (!player.onGround() && (player.getY() >= takeoff.originY() + RocketeerLaunch.HEIGHT - 0.00001
                || player.getDeltaMovement().y <= 0)) {
            player.removeData(AeAttachments.ROCKETEER_TAKEOFF);
            player.startFallFlying();
            if (player.level() instanceof ServerLevel world && !takeoff.rocket().isEmpty()) {
                world.addFreshEntity(new FireworkRocketEntity(world, takeoff.rocket(), player));
            }
        }
    }

    /** Hover's ordinary braking would erase rocket lift. Use a bounded ascent while its timed pulse is active. */
    public static double hoverVertical(Player player, double ordinary) {
        HoverLift lift = player.getExistingDataOrNull(AeAttachments.ROCKETEER_HOVER_LIFT);
        if (lift == null) return ordinary;
        double remaining = lift.targetY() - player.getY();
        if (remaining <= 0.00001 || player.level().getGameTime() >= lift.expiresAt()) {
            player.removeData(AeAttachments.ROCKETEER_HOVER_LIFT);
            return 0;
        }
        return Math.min(HOVER_LIFT_SPEED, remaining);
    }

    public static void afterTravel(Player player) {
        HoverLift lift = player.getExistingDataOrNull(AeAttachments.ROCKETEER_HOVER_LIFT);
        if (lift == null) return;
        if (!AeAirborn.hovering(player) || !usableWings(player)
                || player.level().getGameTime() >= lift.expiresAt()) {
            player.removeData(AeAttachments.ROCKETEER_HOVER_LIFT);
        } else if (player.getY() >= lift.targetY() - 0.00001 || player.verticalCollision) {
            // Movement, not a position edit, decides the ascent. Reaching the target or hitting a ceiling
            // ends the pulse and clears upward momentum so normal hover resumes without an extra drift.
            player.removeData(AeAttachments.ROCKETEER_HOVER_LIFT);
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, 0, motion.z);
        }
    }

    private static boolean eligible(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.getAbilities().flying && !player.isPassenger()
            && !player.isInWater() && !player.isInLava() && !player.isInFluidType() && !player.onClimbable()
            && !player.hasEffect(MobEffects.LEVITATION);
    }
}
