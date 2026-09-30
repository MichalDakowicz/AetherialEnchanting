package aetherial.gametest;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import aetherial.block.RitualStorageBlock;
import aetherial.block.RitualStorageBlockEntity;
import aetherial.block.RitualStorageResourceHandler;
import aetherial.registry.AeBlocks;

/** Server checks for the stock snapshot and physical opening; these do not claim to verify rendered pixels. */
public final class RitualBlockVisualTests {
    private static final BlockPos STORAGE = new BlockPos(0, 1, 0);

    private RitualBlockVisualTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "ritual_drawer_totals_survive_client_snapshot_and_flight_reservation",
            RitualBlockVisualTests::stockSnapshot);
        AeGameTest.register(event, "ritual_storage_has_open_center_and_rotatable_front",
            RitualBlockVisualTests::openCenter);
    }

    private static void stockSnapshot(GameTestHelper helper) {
        helper.setBlock(STORAGE, AeBlocks.RITUAL_STORAGE.get());
        RitualStorageBlockEntity storage = helper.getBlockEntity(STORAGE, RitualStorageBlockEntity.class);
        storage.insert(new ItemStack(Items.AMETHYST_SHARD, 130));
        storage.insert(new ItemStack(Items.LAPIS_LAZULI, 5));
        storage.launch(1, 22, helper.absolutePos(STORAGE.offset(2, 0, 0)), helper.getLevel().getGameTime() + 20);
        try (Transaction transaction = Transaction.openRoot()) {
            new RitualStorageResourceHandler(storage).insert(ItemResource.of(Items.DIAMOND), 7, transaction);
            transaction.commit();
        }
        int[] expected = {5, 130, 7, 0};
        if (!Arrays.equals(storage.displayStockCounts(), expected)) {
            helper.fail(Component.literal("drawer totals lost a physical stack or subtracted stock before landing"));
        }
        RitualStorageBlockEntity copy = new RitualStorageBlockEntity(helper.absolutePos(STORAGE), storage.getBlockState());
        copy.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(),
            storage.getUpdateTag(helper.getLevel().registryAccess())));
        if (!Arrays.equals(copy.displayStockCounts(), expected) || copy.available(1) != 108) {
            helper.fail(Component.literal("client update snapshot lost automated stock totals or flight reservations"));
        }
        storage.take(0, 5);
        if (storage.displayStockCounts()[0] != 0) {
            helper.fail(Component.literal("an emptied category would keep a stale front field"));
        }
        helper.succeed();
    }

    private static void openCenter(GameTestHelper helper) {
        var block = AeBlocks.RITUAL_STORAGE.get();
        var north = block.defaultBlockState();
        if (north.getValue(RitualStorageBlock.FACING) != Direction.NORTH
                || north.rotate(Rotation.CLOCKWISE_90).getValue(RitualStorageBlock.FACING) != Direction.EAST
                || north.mirror(Mirror.LEFT_RIGHT).getValue(RitualStorageBlock.FACING) != Direction.SOUTH) {
            helper.fail(Component.literal("drawer front did not follow rotation or mirroring"));
        }
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var state = north.setValue(RitualStorageBlock.FACING, facing);
            helper.setBlock(STORAGE, state);
            var collision = state.getCollisionShape(helper.getLevel(), helper.absolutePos(STORAGE));
            if (state.canOcclude()
                    || Shapes.joinIsNotEmpty(collision, Block.box(4, 3, 4, 12, 16, 12), BooleanOp.AND)
                    || !Shapes.joinIsNotEmpty(collision, Block.box(4, 0, 4, 12, 1, 12), BooleanOp.AND)
                    || !Shapes.joinIsNotEmpty(collision, Block.box(0, 15, 0, 1, 16, 16), BooleanOp.AND)) {
                helper.fail(Component.literal("open bin lost its opening, floor, rim, or non-occluding shape"));
            }
        }
        BlockPos source = helper.absolutePos(STORAGE);
        var flight = new RitualStorageBlockEntity.Flight(1, 1, source.offset(2, 1, 0), 0);
        var start = RitualStorageBlockEntity.flightPosition(source, flight, 0);
        var end = RitualStorageBlockEntity.flightPosition(source, flight, RitualStorageBlockEntity.FLIGHT_TICKS);
        if (Math.abs(start.x - source.getX() - 0.5) > 1e-9
                || Math.abs(start.z - source.getZ() - 0.5) > 1e-9
                || Math.abs(start.y - source.getY() - 0.65) > 1e-9
                || Math.abs(end.y - flight.destination().getY() - 1.05) > 1e-9) {
            helper.fail(Component.literal("offering did not rise from the cavity and land above its pedestal"));
        }
        helper.succeed();
    }
}
