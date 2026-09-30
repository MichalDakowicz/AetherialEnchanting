package aetherial.gametest;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeFragility;
import aetherial.integrity.Integrity;
import aetherial.registry.AeDataComponents;

public final class FragilityTests {
    private FragilityTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "fragility_blocks_repair_preserves_integrity_and_curse", FragilityTests::repair);
        AeGameTest.register(event, "fragility_blocks_workstation_and_crafting_loopholes", FragilityTests::workstations);
        AeGameTest.register(event, "fragility_rejects_paid_phantom_membrane_repair", FragilityTests::wings);
    }

    private static ItemStack cursed(GameTestHelper helper) {
        ItemStack stack = new ItemStack(Items.DIAMOND_PICKAXE);
        stack.setDamageValue(100);
        stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.FRAGILITY), 1);
        return stack;
    }

    private static void repair(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        var fragility = registry.getOrThrow(AeEnchantments.FRAGILITY);
        check(helper, fragility.is(EnchantmentTags.CURSE) && !fragility.is(EnchantmentTags.IN_ENCHANTING_TABLE)
            && fragility.value().getMaxLevel() == 1, "Fragility must be a single-level altar-only curse");
        check(helper, !Enchantment.areCompatible(fragility, registry.getOrThrow(Enchantments.MENDING)),
            "Fragility must reject Mending");
        ItemStack stack = cursed(helper);
        stack.setDamageValue(50);
        check(helper, stack.getDamageValue() == 100, "Fragility repaired through damage setter");
        stack.setDamageValue(110);
        check(helper, stack.getDamageValue() == 110, "Fragility prevented normal wear");
        stack.set(AeDataComponents.INTEGRITY, new Integrity(10, 100));
        stack.set(AeDataComponents.INTEGRITY, new Integrity(20, 100));
        check(helper, stack.get(AeDataComponents.INTEGRITY).current() == 20, "Integrity repair was blocked");
        var player = (net.minecraft.server.level.ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        stack.enchant(registry.getOrThrow(Enchantments.MENDING), 1);
        player.setItemSlot(EquipmentSlot.MAINHAND, stack);
        try {
            var orb = new net.minecraft.world.entity.ExperienceOrb(helper.getLevel(), 0, 0, 0, 5);
            var repair = net.minecraft.world.entity.ExperienceOrb.class.getDeclaredMethod("repairPlayerItems",
                net.minecraft.server.level.ServerPlayer.class, int.class);
            repair.setAccessible(true);
            check(helper, (int) repair.invoke(orb, player, 5) == 5 && stack.getDamageValue() == 110,
                "Mending must neither repair Fragility nor consume XP");
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
        EnchantmentHelper.updateEnchantments(stack, enchants -> enchants.removeIf(holder -> holder.is(AeEnchantments.FRAGILITY)));
        stack.setDamageValue(50);
        check(helper, stack.getDamageValue() == 50, "Removing Fragility did not restore repair");
        helper.succeed();
    }

    private static void workstations(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        ItemStack first = cursed(helper);
        ItemStack plain = new ItemStack(Items.DIAMOND_PICKAXE);
        plain.setDamageValue(200);
        for (List<ItemStack> pair : List.of(List.of(first, plain), List.of(plain, first))) {
            CraftingInput input = CraftingInput.of(2, 1, pair);
            check(helper, !RepairItemRecipe.INSTANCE.matches(input, helper.getLevel())
                && RepairItemRecipe.INSTANCE.assemble(input).isEmpty(), "Crafting repaired Fragility input");
            GrindstoneMenu grind = new GrindstoneMenu(0, player.getInventory());
            grind.getSlot(0).set(pair.get(0));
            grind.getSlot(1).set(pair.get(1));
            check(helper, grind.getSlot(2).getItem().isEmpty(), "Grindstone combined Fragility input");
            AnvilMenu anvil = new AnvilMenu(1, player.getInventory());
            anvil.getSlot(0).set(pair.get(0));
            anvil.getSlot(1).set(pair.get(1));
            check(helper, anvil.getSlot(2).getItem().isEmpty(), "Anvil combined Fragility input");
        }
        AnvilMenu anvil = new AnvilMenu(2, player.getInventory());
        anvil.getSlot(0).set(first);
        anvil.getSlot(1).set(new ItemStack(Items.DIAMOND));
        check(helper, anvil.getSlot(2).getItem().isEmpty(), "Anvil material repair allowed");
        first.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(Enchantments.EFFICIENCY), 1);
        GrindstoneMenu grind = new GrindstoneMenu(3, player.getInventory());
        grind.getSlot(0).set(first);
        ItemStack result = grind.getSlot(2).getItem();
        check(helper, !result.isEmpty() && AeFragility.has(result) && result.getDamageValue() == 100
            && result.getOrDefault(DataComponents.ENCHANTMENTS,
                net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY).size() == 1,
            "Single-input grind must strip powers and preserve curse and wear");
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(Component.literal(message));
    }

    private static void wings(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        ItemStack chestplate = new ItemStack(Items.DIAMOND_CHESTPLATE);
        aetherial.enchant.AePhantomMantle.bind(chestplate, 100);
        var registry = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        chestplate.enchant(registry.getOrThrow(AeEnchantments.PHANTOM_MANTLE), 1);
        chestplate.enchant(registry.getOrThrow(AeEnchantments.FRAGILITY), 1);
        AnvilMenu anvil = new AnvilMenu(4, player.getInventory());
        anvil.getSlot(0).set(chestplate);
        anvil.getSlot(1).set(new ItemStack(Items.PHANTOM_MEMBRANE));
        check(helper, anvil.getSlot(2).getItem().isEmpty(), "Fragile wings offered a paid unchanged repair");
        check(helper, aetherial.enchant.AePhantomMantle.repair(chestplate, 50) == 0
            && aetherial.enchant.AePhantomMantle.wear(chestplate) == 100, "Fragile bonded wings repaired");
        helper.succeed();
    }
}
