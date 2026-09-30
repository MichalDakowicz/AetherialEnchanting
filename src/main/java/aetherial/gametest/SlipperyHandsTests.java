package aetherial.gametest;

import java.util.function.DoubleSupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import aetherial.enchant.AeCurseDice;
import aetherial.enchant.AeEnchantments;

public final class SlipperyHandsTests {
    private SlipperyHandsTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "slippery_hands_drops_both_hands_only_after_health_damage", SlipperyHandsTests::drops);
        AeGameTest.register(event, "slippery_hands_independent_rolls_and_absorption", SlipperyHandsTests::scope);
    }

    private static Player player(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new net.minecraft.world.phys.Vec3(0.5, 2, 0.5)));
        for (InteractionHand hand : InteractionHand.values()) player.setItemInHand(hand, cursed(helper));
        return player;
    }

    private static ItemStack cursed(GameTestHelper helper) {
        ItemStack stack = new ItemStack(Items.DIAMOND_PICKAXE);
        stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.SLIPPERY_HANDS), 1);
        return stack;
    }

    private static void drops(GameTestHelper helper) {
        Player player = player(helper);
        ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
        helmet.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.SLIPPERY_HANDS), 1);
        player.setItemSlot(EquipmentSlot.HEAD, helmet);
        DoubleSupplier before = AeCurseDice.hold(() -> 0.0);
        try {
            player.hurtServer(helper.getLevel(), helper.getLevel().damageSources().magic(), 1.0F);
            check(helper, player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty(),
                "Health damage did not drop both cursed hands");
            check(helper, player.getItemBySlot(EquipmentSlot.HEAD) == helmet, "Armor slipped");
            var items = helper.getLevel().getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(2));
            check(helper, items.size() == 2 && items.stream().allMatch(ItemEntity::hasPickUpDelay),
                "Expected two actual item drops with pickup delay");
        } finally {
            AeCurseDice.hold(before);
        }
        helper.succeed();
    }

    private static void scope(GameTestHelper helper) {
        Player absorbed = player(helper);
        absorbed.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_ABSORPTION).setBaseValue(5.0);
        absorbed.setAbsorptionAmount(5.0F);
        DoubleSupplier before = AeCurseDice.hold(() -> 0.0);
        try {
            absorbed.hurtServer(helper.getLevel(), helper.getLevel().damageSources().magic(), 1.0F);
            check(helper, !absorbed.getMainHandItem().isEmpty() && !absorbed.getOffhandItem().isEmpty(),
                "Absorbed damage dropped items");
            Player missed = player(helper);
            AeCurseDice.hold(() -> 0.25);
            missed.hurtServer(helper.getLevel(), helper.getLevel().damageSources().magic(), 1.0F);
            check(helper, !missed.getMainHandItem().isEmpty() && !missed.getOffhandItem().isEmpty(), "Miss dropped items");
            Player split = player(helper);
            int[] rolls = {0};
            AeCurseDice.hold(() -> rolls[0]++ == 0 ? Math.nextDown(0.25) : 0.25);
            split.hurtServer(helper.getLevel(), helper.getLevel().damageSources().magic(), 1.0F);
            check(helper, split.getMainHandItem().isEmpty() && !split.getOffhandItem().isEmpty() && rolls[0] == 2,
                "Hand rolls were not independent");
        } finally {
            AeCurseDice.hold(before);
        }
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(Component.literal(message));
    }
}
