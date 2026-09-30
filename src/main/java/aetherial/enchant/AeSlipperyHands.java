package aetherial.enchant;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

public final class AeSlipperyHands {
    private AeSlipperyHands() {}

    public static void register(IEventBus bus) {
        bus.addListener(AeSlipperyHands::onDamage);
    }

    private static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Player player) || !(player.level() instanceof ServerLevel level)
                || event.getHealthDamage() <= 0.0F) return;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (!stack.has(net.minecraft.core.component.DataComponents.MAX_DAMAGE)
                    || AeEnchantmentLevels.of(level, stack, AeEnchantments.SLIPPERY_HANDS) <= 0
                    || !AeCurseDice.triggers(level, CurseChance.SLIPPERY_HANDS)) continue;
            // Copy before clearing: drop hooks may refuse an item. A refused spawn must leave the hand
            // intact, and the entity must never share a mutable stack with the equipment slot.
            ItemEntity dropped = player.drop(stack.copy(), true);
            if (dropped != null) {
                dropped.setDefaultPickUpDelay();
                player.setItemInHand(hand, ItemStack.EMPTY);
            }
        }
    }
}
