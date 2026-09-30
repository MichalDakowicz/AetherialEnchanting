package aetherial.enchant;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import aetherial.registry.AeAttachments;

/** Common movement prediction; only the server rolls integrity and publishes a hover denial. */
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
            if (outcome.has(BacklashFlavour.HOVER_LOST)) next = AirbornRules.denied(now, true);
        }
        // A timestamp needs syncing only on transitions. A tick counter would send twenty packets a second
        // and could still disagree with prediction; the server's failed activation must reach the client.
        if (!next.equals(previous)) player.setData(AeAttachments.AIRBORN, next);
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
        if (!next.equals(state)) player.setData(AeAttachments.AIRBORN, next);
    }

    private static boolean eligible(Player player) {
        return player.isAlive() && !player.onGround() && !player.isSpectator() && !player.getAbilities().flying
            && !player.isPassenger() && !player.isInWater() && !player.isInLava() && !player.isInFluidType()
            && !player.onClimbable() && !player.hasEffect(MobEffects.LEVITATION);
    }
}
