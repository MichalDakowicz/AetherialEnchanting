package aetherial.gametest;

import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import aetherial.curse.AeCurseRemoval;
import aetherial.enchant.AeBacklash;
import aetherial.enchant.AeCeilings;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeInscription;

public final class CurseDefinitionTests {
    private CurseDefinitionTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "new_curses_altar_only_single_level_and_removable", CurseDefinitionTests::definitions);
    }

    private static void definitions(GameTestHelper helper) {
        var access = helper.getLevel().registryAccess();
        var registry = access.lookupOrThrow(Registries.ENCHANTMENT);
        var catalog = AeInscription.catalog(access);
        ItemStack all = new ItemStack(Items.DIAMOND_PICKAXE);
        for (var key : List.of(AeEnchantments.FRAGILITY, AeEnchantments.SLIPPERY_HANDS, AeEnchantments.RISEN,
                AeEnchantments.VOLATILITY, AeEnchantments.BURDEN, AeEnchantments.OVERREACH, AeEnchantments.DUSK)) {
            var enchantment = registry.getOrThrow(key);
            check(helper, enchantment.is(EnchantmentTags.CURSE) && !enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE)
                && enchantment.value().getMaxLevel() == 1 && AeCeilings.ceilingFor(access, enchantment) == 1
                && !AeBacklash.canBacklash(access, enchantment, 1) && catalog.contains(enchantment),
                "Curse registration/access drift: " + key);
            all.enchant(enchantment, 1);
        }
        check(helper, AeCurseRemoval.candidates(all).size() == 7, "Altar does not recognize all seven curses");
        check(helper, new ItemStack(Items.DIAMOND_SWORD).supportsEnchantment(registry.getOrThrow(AeEnchantments.RISEN))
            && new ItemStack(Items.DIAMOND_AXE).supportsEnchantment(registry.getOrThrow(AeEnchantments.RISEN))
            && new ItemStack(Items.BOW).supportsEnchantment(registry.getOrThrow(AeEnchantments.RISEN))
            && new ItemStack(Items.CROSSBOW).supportsEnchantment(registry.getOrThrow(AeEnchantments.RISEN))
            && !new ItemStack(Items.DIAMOND_PICKAXE).supportsEnchantment(registry.getOrThrow(AeEnchantments.RISEN)),
            "Risen supported items drift");
        check(helper, new ItemStack(Items.DIAMOND_PICKAXE).supportsEnchantment(registry.getOrThrow(AeEnchantments.OVERREACH))
            && new ItemStack(Items.DIAMOND_SHOVEL).supportsEnchantment(registry.getOrThrow(AeEnchantments.OVERREACH))
            && new ItemStack(Items.DIAMOND_AXE).supportsEnchantment(registry.getOrThrow(AeEnchantments.OVERREACH))
            && new ItemStack(Items.DIAMOND_HOE).supportsEnchantment(registry.getOrThrow(AeEnchantments.OVERREACH))
            && !new ItemStack(Items.DIAMOND_SWORD).supportsEnchantment(registry.getOrThrow(AeEnchantments.OVERREACH)),
            "Overreach supported items drift");
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(Component.literal(message));
    }
}
