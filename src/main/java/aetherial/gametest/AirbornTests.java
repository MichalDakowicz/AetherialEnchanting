package aetherial.gametest;

import aetherial.enchant.AeAirborn;
import aetherial.enchant.AeBacklashDice;
import aetherial.enchant.AeEnchantments;
import aetherial.integrity.AeIntegrity;
import aetherial.registry.AeAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

public final class AirbornTests {
    private AirbornTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "airborn_removes_only_airborne_mining_penalty", AirbornTests::mining);
        AeGameTest.register(event, "airborn_brakes_into_hover_with_steering_and_keeps_fall_distance", AirbornTests::hover);
        AeGameTest.register(event, "airborn_backlash_denies_hover_and_spends_integrity", AirbornTests::backlash);
    }

    private static Player wearer(GameTestHelper helper, int level) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos position = helper.absolutePos(new BlockPos(2, 5, 2));
        player.setPos(position.getX() + 0.5, position.getY(), position.getZ() + 0.5);
        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.AIRBORN), level);
        player.setItemSlot(EquipmentSlot.CHEST, chest);
        player.setOnGround(false);
        return player;
    }

    private static void mining(GameTestHelper helper) {
        Player player = wearer(helper, 1);
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_PICKAXE));
        var stone = Blocks.STONE.defaultBlockState();
        float enchanted = player.getDestroySpeed(stone, player.blockPosition());
        player.setOnGround(true);
        float grounded = player.getDestroySpeed(stone, player.blockPosition());
        player.setOnGround(false);
        player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        float ordinary = player.getDestroySpeed(stone, player.blockPosition());
        check(helper, Math.abs(enchanted - grounded) < 0.001 && Math.abs(ordinary * 5 - grounded) < 0.001,
            "Airborn did not remove precisely the airborne penalty");
        helper.succeed();
    }

    private static void hover(GameTestHelper helper) {
        Player player = wearer(helper, 4);
        player.fallDistance = 8;
        player.setShiftKeyDown(true);
        player.setDeltaMovement(0, -1, 0);
        double initial = player.getY();
        for (int i = 0; i < 12; i++) player.travel(new Vec3(1, 0, 0));
        check(helper, AeAirborn.hovering(player) && Math.abs(player.getDeltaMovement().y) < 0.01
            && initial - player.getY() < 1.1 && player.getDeltaMovement().x > 0 && player.fallDistance >= 8,
            "Hover failed to brake, steer, or retain fall distance");
        player.setShiftKeyDown(false);
        player.travel(Vec3.ZERO);
        player.setShiftKeyDown(true);
        player.travel(Vec3.ZERO);
        check(helper, !AeAirborn.hovering(player), "Releasing crouch recharged an airborne hover");
        player.setOnGround(true);
        AeAirborn.beforeTravel(player);
        check(helper, !player.getData(AeAttachments.AIRBORN).used(), "Landing did not recharge hover");
        helper.succeed();
    }

    private static void backlash(GameTestHelper helper) {
        Player player = wearer(helper, 2);
        var previous = AeBacklashDice.heldRolls();
        AeBacklashDice.hold(AeBacklashDice.ALWAYS);
        try {
            player.setShiftKeyDown(true);
            player.travel(Vec3.ZERO);
            ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
            check(helper, !AeAirborn.hovering(player) && player.getData(AeAttachments.AIRBORN).used()
                && AeIntegrity.on(chest).orElseThrow().current() < AeIntegrity.on(chest).orElseThrow().max(),
                "Backlash did not spend integrity and consume the failed hover");
        } finally {
            AeBacklashDice.hold(previous);
        }
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(message);
    }
}
