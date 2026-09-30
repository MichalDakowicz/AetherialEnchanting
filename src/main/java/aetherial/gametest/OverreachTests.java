package aetherial.gametest;

import java.util.function.Consumer;
import java.util.function.DoubleSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;
import aetherial.enchant.AeCurseDice;
import aetherial.enchant.AeEnchantments;

public final class OverreachTests {
    private static final BlockPos ORIGIN = new BlockPos(0, 2, 0);
    private OverreachTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "overreach_clicked_face_one_extra_with_loot_and_wear", OverreachTests::cuts);
        AeGameTest.register(event, "overreach_miss_protection_and_unbreakable_scope", OverreachTests::scope);
    }

    private static ServerPlayer player(GameTestHelper helper) {
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(Items.DIAMOND_PICKAXE);
        stack.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.OVERREACH), 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    private static void cut(GameTestHelper helper, ServerPlayer player, Direction face) {
        BlockPos absolute = helper.absolutePos(ORIGIN);
        NeoForge.EVENT_BUS.post(new PlayerInteractEvent.LeftClickBlock(player, absolute, face,
            PlayerInteractEvent.LeftClickBlock.Action.START));
        player.gameMode.destroyBlock(absolute);
    }

    private static void cuts(GameTestHelper helper) {
        DoubleSupplier before = AeCurseDice.hold(() -> 0.0);
        try {
            for (Direction face : Direction.values()) {
                ServerPlayer player = player(helper);
                BlockPos behind = ORIGIN.relative(face.getOpposite());
                BlockPos third = behind.relative(face.getOpposite());
                helper.setBlock(ORIGIN, Blocks.STONE);
                helper.setBlock(behind, Blocks.STONE);
                helper.setBlock(third, Blocks.STONE);
                cut(helper, player, face);
                check(helper, helper.getBlockState(ORIGIN).isAir() && helper.getBlockState(behind).isAir()
                    && helper.getBlockState(third).is(Blocks.STONE), "Wrong face or recursive extra cut: " + face);
                check(helper, player.getMainHandItem().getDamageValue() == 2, "Two blocks did not take two wear");
                var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                    new net.minecraft.world.phys.AABB(helper.absolutePos(ORIGIN)).inflate(3));
                int cobble = drops.stream().filter(item -> item.getItem().is(Items.COBBLESTONE))
                    .mapToInt(item -> item.getItem().getCount()).sum();
                check(helper, cobble == 2, "Extra cut did not produce ordinary loot");
                drops.forEach(ItemEntity::discard);
                helper.setBlock(third, Blocks.AIR);
            }
        } finally {
            AeCurseDice.hold(before);
        }
        helper.succeed();
    }

    private static void scope(GameTestHelper helper) {
        BlockPos behind = ORIGIN.south();
        DoubleSupplier before = AeCurseDice.hold(() -> 0.1);
        try {
            helper.setBlock(ORIGIN, Blocks.STONE);
            helper.setBlock(behind, Blocks.STONE);
            cut(helper, player(helper), Direction.NORTH);
            check(helper, helper.getBlockState(behind).is(Blocks.STONE), "Missed roll mined extra");
            AeCurseDice.hold(() -> 0.0);
            helper.setBlock(ORIGIN, Blocks.STONE);
            helper.setBlock(behind, Blocks.BEDROCK);
            cut(helper, player(helper), Direction.NORTH);
            check(helper, helper.getBlockState(behind).is(Blocks.BEDROCK), "Overreach mined bedrock");
            helper.setBlock(ORIGIN, Blocks.STONE);
            helper.setBlock(behind, Blocks.STONE);
            Consumer<BreakBlockEvent> deny = event -> {
                if (event.getPos().equals(helper.absolutePos(behind))) {
                    event.setCanceled(true);
                    event.setNotifyClient(false);
                }
            };
            NeoForge.EVENT_BUS.addListener(deny);
            try {
                ServerPlayer player = player(helper);
                cut(helper, player, Direction.NORTH);
                check(helper, helper.getBlockState(ORIGIN).isAir() && helper.getBlockState(behind).is(Blocks.STONE)
                    && player.getMainHandItem().getDamageValue() == 1, "Protected extra block was mined or charged wear");
            } finally {
                NeoForge.EVENT_BUS.unregister(deny);
            }
        } finally {
            AeCurseDice.hold(before);
        }
        helper.succeed();
    }

    private static void check(GameTestHelper helper, boolean condition, String message) {
        if (!condition) helper.fail(Component.literal(message));
    }
}
