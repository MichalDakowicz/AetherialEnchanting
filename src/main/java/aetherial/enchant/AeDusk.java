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

public final class AeDusk {
    private AeDusk() {}

    public static void register(IEventBus bus) {
        bus.addListener(AeDusk::onTick);
    }

    private static void onTick(PlayerTickEvent.Post event) {
        var player = event.getEntity();
        if (!(player.level() instanceof ServerLevel level) || !player.isAlive() || player.isSpectator()
                || !DuskCycle.due(level.getGameTime()) || level.dimensionType().hasFixedTime()
                || !level.dimensionType().hasSkyLight() || level.dimensionType().defaultClock().isEmpty()) return;
        boolean day = DuskCycle.day(level.getDefaultClockTime());
        Set<ItemStack> visited = Collections.newSetFromMap(new IdentityHashMap<>());
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!visited.add(stack) || !stack.isDamageableItem()
                    || AeEnchantmentLevels.of(level, stack, AeEnchantments.DUSK) <= 0) continue;
            if (day) {
                if (stack.getDamageValue() > 0) stack.setDamageValue(stack.getDamageValue() - 1);
            } else {
                // A clock tick owes exactly one wear, not an Unbreaking roll. The common application still
                // owns actual break, callbacks and Volatility; unbreakable items were excluded above.
                ((ItemStackDuskDamageInvoker) (Object) stack).aetherial$applyDuskWear(stack.getDamageValue() + 1,
                    player, item -> player.onEquippedItemBroken(item, slot));
            }
        }
    }
}
