package aetherial.enchant;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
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

    public static float jumpPower(LivingEntity entity, float ordinary, double gravity, float drag) {
        if (!(entity instanceof Player)) return ordinary;
        var speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        var burden = speed == null ? null : speed.getModifier(MODIFIER);
        if (burden == null) return ordinary;
        // The movement modifier already syncs to the controlling client. Reuse its buildup instead of
        // a server-only attachment, which would let the client predict a full jump and get corrected later.
        double heightPenalty = BurdenWeight.MAX_JUMP_HEIGHT_PENALTY
            * Math.clamp(-burden.amount() / BurdenWeight.MAX_PENALTY, 0.0, 1.0);
        return (float) BurdenWeight.jumpVelocity(ordinary, heightPenalty, gravity, drag);
    }
}
