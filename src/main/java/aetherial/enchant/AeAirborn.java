package aetherial.enchant;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import aetherial.registry.AeAttachments;

/** Common movement prediction; the server rolls integrity and syncs a marked, shortened hover. */
public final class AeAirborn {
    private AeAirborn() {}

    public static int level(Player player) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!chest.is(Items.ELYTRA) && !chest.is(ItemTags.CHEST_ARMOR_ENCHANTABLE)) return 0;
        return AeEnchantmentLevels.of(player.level(), chest, AeEnchantments.AIRBORN);
    }

    public static void beforeTravel(Player player) {
        AirbornRules.State previous = player.getData(AeAttachments.AIRBORN);
        int level = level(player);
        long now = player.level().getGameTime();
        AirbornRules.State next = AirbornRules.step(previous, level, now, player.onGround(),
            eligible(player), player.isShiftKeyDown());
        if (!previous.hovering(now) && next.hovering(now) && player.level() instanceof ServerLevel world) {
            var outcome = AeBacklashRoll.roll(world.registryAccess(), player.getItemBySlot(EquipmentSlot.CHEST),
                BacklashAction.HOVER, AeBacklashDice.of(world),
                enchantment -> enchantment.is(AeEnchantments.AIRBORN)
                    || enchantment.is(net.minecraft.world.item.enchantment.Enchantments.UNBREAKING));
            if (outcome.has(BacklashFlavour.HOVER_LOST)) {
                next = AirbornRules.backlashed(next, now);
            }
        }
        // A timestamp needs syncing only on transitions. A tick counter would send twenty packets a second
        // and could still disagree with prediction; the server's failed activation must reach the client.
        applyState(player, previous, next);
        if (next.hovering(now)) {
            player.stopFallFlying();
            Vec3 motion = player.getDeltaMovement();
            double vertical = AeRocketeer.hoverVertical(player, AirbornRules.brake(motion.y));
            player.setDeltaMovement(motion.x * 0.75, vertical, motion.z * 0.75);
        }
    }

    public static boolean hovering(Player player) {
        AirbornRules.State state = player.getExistingDataOrNull(AeAttachments.AIRBORN);
        return state != null && state.hovering(player.level().getGameTime())
            && player.isShiftKeyDown() && eligible(player) && level(player) > 1;
    }

    /** Collision or an accepted landing packet can end hover before the next movement tick. */
    public static void afterTravel(Player player) {
        AirbornRules.State state = player.getExistingDataOrNull(AeAttachments.AIRBORN);
        if (state == null || state.until() == 0) return;
        AirbornRules.State next = AirbornRules.step(state, level(player), player.level().getGameTime(),
            player.onGround(), eligible(player), player.isShiftKeyDown());
        applyState(player, state, next);
    }

    private static void applyState(Player player, AirbornRules.State previous, AirbornRules.State next) {
        if (next.equals(previous)) return;
        player.setData(AeAttachments.AIRBORN, next);
        // Hover clears the gliding flag, so release or expiry otherwise strands a winged player in a fall.
        // Clear hover first: the Rocketeer jump hook correctly refuses glide starts while hover is active.
        // Check the current stack as well as vanilla eligibility, because equipment attributes can lag a swap.
        if (previous.until() > 0 && next.until() == 0 && !previous.unsafeExit() && eligible(player)
                && LivingEntity.canGlideUsing(player.getItemBySlot(EquipmentSlot.CHEST), EquipmentSlot.CHEST)) {
            player.tryToStartFallFlying();
        }
    }

    private static boolean eligible(Player player) {
        return player.isAlive() && !player.onGround() && !player.isSpectator() && !player.getAbilities().flying
            && !player.isPassenger() && !player.isInWater() && !player.isInLava() && !player.isInFluidType()
            && !player.onClimbable() && !player.hasEffect(MobEffects.LEVITATION);
    }
}
