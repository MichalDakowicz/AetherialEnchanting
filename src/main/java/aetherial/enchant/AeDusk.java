package aetherial.enchant;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import aetherial.mixin.ItemStackDuskDamageInvoker;
import aetherial.registry.AeAttachments;

public final class AeDusk {
    private AeDusk() {}

    public static void register(IEventBus bus) {
        bus.addListener(AeDusk::onTick);
    }

    private static void onTick(PlayerTickEvent.Post event) {
        var player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level)) return;
        if (!player.isAlive() || player.isSpectator() || level.dimensionType().hasFixedTime()
                || !level.dimensionType().hasSkyLight() || level.dimensionType().defaultClock().isEmpty()) {
            player.removeData(AeAttachments.DUSK_TIMING);
            return;
        }
        boolean day = DuskCycle.day(level.getDefaultClockTime());
        Set<ItemStack> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        DuskCycle.Equipped timing = null;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isDamageableItem() || AeEnchantmentLevels.of(level, stack, AeEnchantments.DUSK) <= 0
                    || !visited.add(stack)) continue;
            if (timing == null) timing = player.getData(AeAttachments.DUSK_TIMING);
            if (!timing.tick(stack)) continue;
            if (day) {
                if (stack.getDamageValue() > 0) stack.setDamageValue(stack.getDamageValue() - 1);
            } else {
                // A clock tick owes exactly one wear, not an Unbreaking roll. The common application still
                // owns actual break, callbacks and Volatility; unbreakable items were excluded above.
                ((ItemStackDuskDamageInvoker) (Object) stack).aetherial$applyDuskWear(stack.getDamageValue() + 1,
                    player, item -> player.onEquippedItemBroken(item, slot));
            }
        }
        if (timing == null) player.removeData(AeAttachments.DUSK_TIMING);
        else timing.retain(visited);
    }
}
