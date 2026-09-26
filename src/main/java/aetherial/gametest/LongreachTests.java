package aetherial.gametest;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;

/** Checks the registered enchantment and the range actually granted to a player wearing it. */
public final class LongreachTests {
    private LongreachTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "longreach_adds_one_block_per_level_only_while_worn", LongreachTests::wornRange);
    }

    private static void wornRange(GameTestHelper helper) {
        Holder<Enchantment> longreach = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.LONGREACH);
        if (longreach.value().getMaxLevel() != 3
            || !longreach.value().matchingSlot(EquipmentSlot.HEAD)
            || longreach.value().matchingSlot(EquipmentSlot.CHEST)
            || !new ItemStack(Items.DIAMOND_HELMET).supportsEnchantment(longreach)
            || new ItemStack(Items.DIAMOND_CHESTPLATE).supportsEnchantment(longreach)) {
            helper.fail(Component.literal("Longreach definition is not helmet-only with three levels"));
        }

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        double ordinaryRange = player.blockInteractionRange();
        for (int level = 1; level <= 3; level++) {
            ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
            helmet.enchant(longreach, level);
            player.setItemSlot(EquipmentSlot.HEAD, helmet);

            // makeMockPlayer returns an unspawned player, so elapsed world ticks never update its equipment.
            // Tick that player explicitly: the assertion must exercise the worn modifier, not only JSON data.
            player.tick();
            double expected = ordinaryRange + level;
            double actual = player.blockInteractionRange();
            if (Math.abs(actual - expected) > 0.001) {
                helper.fail(Component.literal("Longreach " + level + " gave range " + actual + " instead of "
                    + expected));
            }
        }

        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.tick();
        double removed = player.blockInteractionRange();
        if (Math.abs(removed - ordinaryRange) > 0.001) {
            helper.fail(Component.literal("Longreach bonus remained after helmet removal: " + removed));
        }
        helper.succeed();
    }
}
