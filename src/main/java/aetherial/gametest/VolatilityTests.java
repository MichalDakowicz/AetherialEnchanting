package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.util.Unit;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import aetherial.enchant.AeEnchantments;

public final class VolatilityTests {
    private VolatilityTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "volatility_actual_break_hurts_holder_and_neighbour_keeps_blocks", VolatilityTests::breaks);
        AeGameTest.register(event, "volatility_nonbreaking_wear_and_unbreakable_do_not_explode", VolatilityTests::scope);
    }

    private static ItemStack cursed(GameTestHelper helper) {
        ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
        stack.setDamageValue(stack.getMaxDamage() - 1);
        stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.VOLATILITY), 1);
        return stack;
    }

    private static void breaks(GameTestHelper helper) {
        helper.setBlock(new BlockPos(0, 1, 0), Blocks.COBBLESTONE);
        var holder = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(0, 2, 0));
        var neighbour = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(1, 2, 0));
        ItemStack stack = cursed(helper);
        holder.setItemSlot(EquipmentSlot.MAINHAND, stack);
        float ownHealth = holder.getHealth();
        float otherHealth = neighbour.getHealth();
        stack.hurtAndBreak(1, holder, EquipmentSlot.MAINHAND);
        check(helper, stack.isEmpty(), "Volatility prevented item break");
        check(helper, holder.getHealth() < ownHealth && neighbour.getHealth() < otherHealth,
            "Explosion did not hurt both holder and neighbour");
        check(helper, helper.getBlockState(new BlockPos(0, 1, 0)).is(Blocks.COBBLESTONE), "Explosion destroyed blocks");
        check(helper, !holder.isOnFire() && !neighbour.isOnFire(), "Explosion started fire");
        helper.succeed();
    }

    private static void scope(GameTestHelper helper) {
        var holder = helper.spawn(EntityTypes.IRON_GOLEM, new BlockPos(0, 2, 0));
        float before = holder.getHealth();
        ItemStack stack = cursed(helper);
        // Set damage before adding the curse; ordinary setter increases must not trigger a break explosion.
        stack.setDamageValue(10);
        stack.hurtAndBreak(1, holder, EquipmentSlot.MAINHAND);
        check(helper, stack.getDamageValue() == 11 && holder.getHealth() == before, "Ordinary wear exploded");
        stack = cursed(helper);
        stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
        stack.hurtAndBreak(10, holder, EquipmentSlot.MAINHAND);
        check(helper, !stack.isEmpty() && holder.getHealth() == before, "Unbreakable gear exploded");
        ItemStack plain = new ItemStack(Items.DIAMOND_SWORD);
        plain.setDamageValue(plain.getMaxDamage() - 1);
        plain.hurtAndBreak(1, holder, EquipmentSlot.MAINHAND);
        check(helper, plain.isEmpty() && holder.getHealth() == before, "Uncursed break exploded");
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(Component.literal(message));
    }
}
