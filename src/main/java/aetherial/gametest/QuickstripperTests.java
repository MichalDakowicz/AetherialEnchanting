package aetherial.gametest;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeQuickstripper;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.GameType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/** Runs the actual axe use-on and item-tick hooks against connected world blocks. */
public final class QuickstripperTests {
    private static final BlockPos ROOT = new BlockPos(0, 2, 1);
    private static final BlockPos DIAGONAL = new BlockPos(1, 3, 0);

    private QuickstripperTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "quickstripper_single_level_altar_axe", QuickstripperTests::definition);
        AeGameTest.register(event, "quickstripper_hold_strips_diagonal_logs_with_sixteen_cap_and_wear",
            QuickstripperTests::holdCluster);
        AeGameTest.register(event, "quickstripper_real_use_ticks_trigger_batch",
            QuickstripperTests::realUseTicks);
        AeGameTest.register(event, "quickstripper_click_before_rotation_sync_keeps_hold",
            QuickstripperTests::rotationPacketRace);
        AeGameTest.register(event, "quickstripper_equal_id_player_holds_do_not_overwrite_each_other",
            QuickstripperTests::mirroredHolds);
        AeGameTest.register(event, "quickstripper_equal_id_mirror_tick_cannot_cancel_server_hold",
            QuickstripperTests::mirrorTick);
        AeGameTest.register(event, "quickstripper_tap_and_release_do_not_batch", QuickstripperTests::releaseCancels);
        AeGameTest.register(event, "quickstripper_moving_cancels_batch", QuickstripperTests::moveCancels);
        AeGameTest.register(event, "quickstripper_changed_axe_cancels_batch", QuickstripperTests::stackChangeCancels);
        AeGameTest.register(event, "quickstripper_aim_change_cancels_batch", QuickstripperTests::aimCancels);
        AeGameTest.register(event, "quickstripper_replaced_root_cancels_batch", QuickstripperTests::replacementCancels);
    }

    private static void definition(GameTestHelper helper) {
        var enchantment = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.QUICKSTRIPPER);
        if (aetherial.enchant.AeEnchantmentProfile.isAetherial(enchantment)
                || aetherial.enchant.AeEnchantmentProfile.isRune(enchantment)
                || aetherial.enchant.AeBacklash.canBacklash(helper.getLevel().registryAccess(), enchantment, 1)
                || !enchantment.value().matchingSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND)) {
            helper.fail("Quickstripper lost its Standard Book, main-hand or no-backlash classification");
        }
        if (enchantment.value().getMaxLevel() != 1
                || enchantment.is(EnchantmentTags.IN_ENCHANTING_TABLE)
                || enchantment.is(EnchantmentTags.ON_RANDOM_LOOT)
                || !enchantment.value().isSupportedItem(new ItemStack(Items.IRON_AXE))
                || enchantment.value().isSupportedItem(new ItemStack(Items.IRON_PICKAXE))) {
            helper.fail("Quickstripper definition lost single-level axe-only altar access");
        }
        helper.succeed();
    }

    private static void holdCluster(GameTestHelper helper) {
        if (AeQuickstripper.HOLD_TICKS != 20) helper.fail("Quickstripper hold must complete in one second");
        List<BlockPos> logs = new ArrayList<>();
        helper.setBlock(ROOT, Blocks.OAK_LOG);
        logs.add(ROOT);
        for (int y = 2; y <= 3; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -2; z <= 0; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    helper.setBlock(pos, (x + y + z) % 2 == 0 ? Blocks.OAK_LOG : Blocks.OAK_WOOD);
                    logs.add(pos);
                }
            }
        }
        // Connected spruce must not be crossed or stripped, even when the first 16 nodes are exhausted.
        BlockPos spruce = new BlockPos(2, 3, 0);
        helper.setBlock(spruce, Blocks.SPRUCE_LOG);

        Player player = aimedPlayer(helper);
        ItemStack axe = enchantedAxe(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        clickRoot(helper, player, axe);
        if (axe.getDamageValue() != 1 || !player.isUsingItem()
                || axe.getUseDuration(player) != AeQuickstripper.USE_DURATION) {
            helper.fail("Initial normal strip, durability, or hold start failed");
        }
        axe.onUseTick(helper.getLevel(), player, AeQuickstripper.USE_DURATION - 18);
        if (strippedCount(helper, logs) != 1) helper.fail("Batch happened before one second");
        axe.onUseTick(helper.getLevel(), player, AeQuickstripper.USE_DURATION - 19);
        if (strippedCount(helper, logs) != 16 || axe.getDamageValue() != 16) {
            helper.fail("Hold did not strip exactly 16 matching logs with one durability each");
        }
        if (!helper.getBlockState(spruce).is(Blocks.SPRUCE_LOG)) helper.fail("Different wood was stripped");
        axe.onUseTick(helper.getLevel(), player, AeQuickstripper.USE_DURATION - 20);
        if (strippedCount(helper, logs) != 16) helper.fail("Holding repeated the batch");
        helper.succeed();
    }

    private static void releaseCancels(GameTestHelper helper) {
        preparePair(helper);
        Player player = aimedPlayer(helper);
        ItemStack axe = enchantedAxe(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        clickRoot(helper, player, axe);
        player.releaseUsingItem();
        axe.onUseTick(helper.getLevel(), player, AeQuickstripper.USE_DURATION - 19);
        assertOnlyFirst(helper, axe);
        helper.succeed();
    }

    private static void realUseTicks(GameTestHelper helper) {
        preparePair(helper);
        Player player = aimedPlayer(helper);
        player.setNoGravity(true);
        ItemStack axe = enchantedAxe(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        clickRoot(helper, player, axe);
        // The older test called onUseTick by hand, so it proved the batch only after bypassing
        // LivingEntity's real use timer and ItemStack's dispatch to Item.onUseTick.
        for (int tick = 0; tick < AeQuickstripper.HOLD_TICKS - 1; tick++) {
            player.tick();
        }
        assertOnlyFirst(helper, axe);
        checkUsing(helper, player, "The real item-use lifecycle stopped before the hold completed");
        player.tick();
        if (!helper.getBlockState(DIAGONAL).is(Blocks.STRIPPED_OAK_LOG) || axe.getDamageValue() != 2) {
            helper.fail("Twenty real item-use ticks did not strip the connected log with native axe wear");
        }
        helper.succeed();
    }

    private static void rotationPacketRace(GameTestHelper helper) {
        preparePair(helper);
        Player player = aimedPlayer(helper);
        ItemStack axe = enchantedAxe(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        clickRoot(helper, player, axe);
        player.yRotO = 0.0F;
        player.xRotO = 0.0F;
        player.setYHeadRot(0.0F);
        player.yHeadRotO = 0.0F;
        HitResult staleHeadHit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (staleHeadHit instanceof BlockHitResult blockHit
                && blockHit.getBlockPos().equals(helper.absolutePos(ROOT))) {
            helper.fail("Stale-head-yaw fixture no longer falsifies Player.pick");
        }
        for (int tick = 0; tick < AeQuickstripper.HOLD_TICKS; tick++) {
            axe.onUseTick(helper.getLevel(), player, AeQuickstripper.USE_DURATION - tick);
        }
        if (!helper.getBlockState(DIAGONAL).is(Blocks.STRIPPED_OAK_LOG) || axe.getDamageValue() != 2) {
            helper.fail("Stale server head yaw canceled an otherwise valid held click");
        }
        helper.succeed();
    }

    private static void mirroredHolds(GameTestHelper helper) {
        preparePair(helper);
        BlockPos mirrorRoot = ROOT.offset(3, 0, 0);
        BlockPos mirrorNeighbor = DIAGONAL.offset(3, 0, 0);
        helper.setBlock(mirrorRoot, Blocks.OAK_LOG);
        helper.setBlock(mirrorNeighbor, Blocks.OAK_LOG);
        Player server = aimedPlayer(helper);
        Player mirror = aimedPlayer(helper, mirrorRoot);
        int mirrorOriginalId = mirror.getId();
        mirror.setId(server.getId());
        try {
            // Headless fixtures cannot load LocalPlayer. Distinct native players with its exact equal-ID
            // relation reproduce the shared-JVM map collision without replacing Entity's equals/hashCode.
            if (server == mirror || !server.equals(mirror) || server.hashCode() != mirror.hashCode()) {
                helper.fail("Mirrored-player fixture did not reproduce native entity equality");
            }
            server.setNoGravity(true);
            mirror.setNoGravity(true);
            ItemStack serverAxe = enchantedAxe(helper);
            ItemStack mirrorAxe = enchantedAxe(helper);
            server.setItemInHand(InteractionHand.MAIN_HAND, serverAxe);
            mirror.setItemInHand(InteractionHand.MAIN_HAND, mirrorAxe);
            clickRoot(helper, server, serverAxe);
            clickRoot(helper, mirror, mirrorAxe, mirrorRoot);
            for (int tick = 0; tick < 19; tick++) {
                server.tick();
                mirror.tick();
            }
            assertOnlyFirst(helper, serverAxe);
            if (!helper.getBlockState(mirrorNeighbor).is(Blocks.OAK_LOG) || mirrorAxe.getDamageValue() != 1) {
                helper.fail("Mirror hold stripped before one second");
            }
            server.tick();
            mirror.tick();
            if (!helper.getBlockState(DIAGONAL).is(Blocks.STRIPPED_OAK_LOG)
                    || !helper.getBlockState(mirrorNeighbor).is(Blocks.STRIPPED_OAK_LOG)
                    || serverAxe.getDamageValue() != 2 || mirrorAxe.getDamageValue() != 2) {
                helper.fail("Equal-ID player instances overwrote each other's held strip or wear");
            }
        } finally {
            server.releaseUsingItem();
            mirror.releaseUsingItem();
            mirror.setId(mirrorOriginalId);
        }
        helper.succeed();
    }

    private static void mirrorTick(GameTestHelper helper) {
        preparePair(helper);
        Player server = aimedPlayer(helper);
        Player mirror = aimedPlayer(helper);
        int mirrorOriginalId = mirror.getId();
        mirror.setId(server.getId());
        try {
            if (server == mirror || !server.equals(mirror)) helper.fail("Mirror ID equality was not established");
            server.setNoGravity(true);
            mirror.setNoGravity(true);
            ItemStack serverAxe = enchantedAxe(helper);
            ItemStack mirrorAxe = enchantedAxe(helper);
            server.setItemInHand(InteractionHand.MAIN_HAND, serverAxe);
            mirror.setItemInHand(InteractionHand.MAIN_HAND, mirrorAxe);
            clickRoot(helper, server, serverAxe);
            // A mirror can start its native use from a synced server flag without having its own pending
            // strip. Its different stack must not remove the server player's pending record on tick.
            mirror.startUsingItem(InteractionHand.MAIN_HAND);
            mirror.tick();
            mirror.releaseUsingItem();
            for (int tick = 0; tick < 20; tick++) server.tick();
            if (!helper.getBlockState(DIAGONAL).is(Blocks.STRIPPED_OAK_LOG)
                    || serverAxe.getDamageValue() != 2 || mirrorAxe.getDamageValue() != 0) {
                helper.fail("A mirror's use tick or release erased the server hold");
            }
        } finally {
            server.releaseUsingItem();
            mirror.releaseUsingItem();
            mirror.setId(mirrorOriginalId);
        }
        helper.succeed();
    }

    private static void moveCancels(GameTestHelper helper) {
        preparePair(helper);
        Player player = aimedPlayer(helper);
        ItemStack axe = enchantedAxe(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        clickRoot(helper, player, axe);
        player.setPos(player.getX() + 0.25, player.getY(), player.getZ());
        axe.onUseTick(helper.getLevel(), player, AeQuickstripper.USE_DURATION - 19);
        assertOnlyFirst(helper, axe);
        helper.succeed();
    }

    private static void stackChangeCancels(GameTestHelper helper) {
        preparePair(helper);
        Player player = aimedPlayer(helper);
        ItemStack axe = enchantedAxe(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        clickRoot(helper, player, axe);
        player.setItemInHand(InteractionHand.MAIN_HAND, enchantedAxe(helper));
        axe.onUseTick(helper.getLevel(), player, AeQuickstripper.USE_DURATION - 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        axe.onUseTick(helper.getLevel(), player, AeQuickstripper.USE_DURATION - 19);
        assertOnlyFirst(helper, axe);
        helper.succeed();
    }

    private static void aimCancels(GameTestHelper helper) {
        preparePair(helper);
        Player player = aimedPlayer(helper);
        ItemStack axe = enchantedAxe(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        clickRoot(helper, player, axe);
        face(player, 90.0F, 3.0F);
        axe.onUseTick(helper.getLevel(), player, AeQuickstripper.USE_DURATION - 19);
        assertOnlyFirst(helper, axe);
        helper.succeed();
    }

    private static void replacementCancels(GameTestHelper helper) {
        preparePair(helper);
        Player player = aimedPlayer(helper);
        ItemStack axe = enchantedAxe(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        clickRoot(helper, player, axe);
        helper.setBlock(ROOT, Blocks.DIRT);
        axe.onUseTick(helper.getLevel(), player, AeQuickstripper.USE_DURATION - 19);
        if (!helper.getBlockState(ROOT).is(Blocks.DIRT)
                || !helper.getBlockState(DIAGONAL).is(Blocks.OAK_LOG)
                || axe.getDamageValue() != 1) {
            helper.fail("Replacing the clicked log did not cancel the pending batch");
        }
        helper.succeed();
    }

    private static void preparePair(GameTestHelper helper) {
        helper.setBlock(ROOT, Blocks.OAK_LOG);
        helper.setBlock(DIAGONAL, Blocks.OAK_LOG);
    }

    private static void assertOnlyFirst(GameTestHelper helper, ItemStack axe) {
        if (!helper.getBlockState(ROOT).is(Blocks.STRIPPED_OAK_LOG)
                || !helper.getBlockState(DIAGONAL).is(Blocks.OAK_LOG)
                || axe.getDamageValue() != 1) {
            helper.fail("A released, moved, or re-aimed hold stripped another log");
        }
    }

    private static void checkUsing(GameTestHelper helper, Player player, String message) {
        if (!player.isUsingItem()) helper.fail(message);
    }

    private static Player aimedPlayer(GameTestHelper helper) {
        return aimedPlayer(helper, ROOT);
    }

    private static Player aimedPlayer(GameTestHelper helper, BlockPos relativeRoot) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockPos root = helper.absolutePos(relativeRoot);
        player.setPos(root.getX() + 0.5, root.getY() - 1.0, root.getZ() + 3.5);
        face(player, 180.0F, 3.0F);
        HitResult hit = ProjectileUtil.getHitResultOnViewVector(player, EntitySelector.CAN_BE_PICKED,
            player.blockInteractionRange());
        if (!(hit instanceof BlockHitResult blockHit) || !blockHit.getBlockPos().equals(root)) {
            helper.fail("Quickstripper hold ray missed the root fixture: " + hit);
        }
        return player;
    }

    private static void face(Player player, float yaw, float pitch) {
        // ProjectileUtil samples getViewVector(0), which reads the previous pitch and head yaw.
        // A body-yaw-only mock player can silently raycast in the opposite direction.
        player.setYRot(yaw);
        player.yRotO = yaw;
        player.setYHeadRot(yaw);
        player.yHeadRotO = yaw;
        player.setXRot(pitch);
        player.xRotO = pitch;
    }

    private static ItemStack enchantedAxe(GameTestHelper helper) {
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        axe.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
            .getOrThrow(AeEnchantments.QUICKSTRIPPER), 1);
        return axe;
    }

    private static void clickRoot(GameTestHelper helper, Player player, ItemStack axe) {
        clickRoot(helper, player, axe, ROOT);
    }

    private static void clickRoot(GameTestHelper helper, Player player, ItemStack axe, BlockPos relativeRoot) {
        BlockPos root = helper.absolutePos(relativeRoot);
        var hit = new BlockHitResult(Vec3.atCenterOf(root), Direction.UP, root, false);
        axe.useOn(new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, axe, hit));
        if (!helper.getBlockState(relativeRoot).is(Blocks.STRIPPED_OAK_LOG)) {
            helper.fail("Vanilla axe click did not strip root immediately");
        }
    }

    private static int strippedCount(GameTestHelper helper, List<BlockPos> positions) {
        int count = 0;
        for (BlockPos pos : positions) {
            if (helper.getBlockState(pos).is(Blocks.STRIPPED_OAK_LOG)
                    || helper.getBlockState(pos).is(Blocks.STRIPPED_OAK_WOOD)) count++;
        }
        return count;
    }
}
