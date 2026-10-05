package aetherial.enchant;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import aetherial.AeConfig;

public final class AeStonecrusherHandler {
    private AeStonecrusherHandler() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(AeStonecrusherHandler::onBreakSpeed);
    }

    private static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (player.isCreative() || event.getPosition().isEmpty()) {
            return;
        }

        ItemStack tool = player.getMainHandItem();
        BlockState state = event.getState();
        if (!tool.is(ItemTags.PICKAXES) || !tool.isCorrectToolForDrops(state)) {
            return;
        }

        var enchantment = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .get(AeEnchantments.STONECRUSHER);
        if (enchantment.isEmpty()) {
            return;
        }

        int level = tool.getEnchantmentLevel(enchantment.get());
        if (level < 1) {
            return;
        }

        // Vanilla and other mining modifiers have already shaped the event's speed. Scaling that value
        // preserves their penalties and bonuses, while the separate harvest check keeps ordinary drops.
        float hardness = state.getDestroySpeed(player.level(), event.getPosition().orElseThrow());
        event.setNewSpeed(AeStonecrusher.adjustedSpeed(event.getNewSpeed(), hardness, true, level,
            AeConfig.stonecrusherMultiplier(level)));
    }
}
