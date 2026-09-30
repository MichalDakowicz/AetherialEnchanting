package aetherial.enchant;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import aetherial.AetherialEnchanting;
import aetherial.registry.AeAttachments;

public final class AeBurden {
    private static final Identifier MODIFIER = AetherialEnchanting.id("curse.burden");
    private AeBurden() {}

    public static void register(IEventBus bus) {
        bus.addListener(AeBurden::onTick);
    }

    private static void onTick(PlayerTickEvent.Post event) {
        var player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level)) return;
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        boolean held = player.isAlive() && !player.isSpectator()
            && (cursed(level, player.getMainHandItem()) || cursed(level, player.getOffhandItem()));
        if (!held) {
            player.removeData(AeAttachments.BURDEN_TICKS);
            speed.removeModifier(MODIFIER);
            return;
        }
        int ticks = BurdenWeight.next(player.getData(AeAttachments.BURDEN_TICKS), true);
        player.setData(AeAttachments.BURDEN_TICKS, ticks);
        double amount = -BurdenWeight.penalty(ticks);
        var current = speed.getModifier(MODIFIER);
        // At the cap, keep the same modifier instead of dirtying and syncing the attribute every tick.
        if (current == null || current.amount() != amount) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(MODIFIER, amount,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static boolean cursed(ServerLevel level, ItemStack stack) {
        return stack.has(net.minecraft.core.component.DataComponents.MAX_DAMAGE)
            && AeEnchantmentLevels.of(level, stack, AeEnchantments.BURDEN) > 0;
    }
}
