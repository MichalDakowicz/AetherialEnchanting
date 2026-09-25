package aetherial.gametest;

import io.netty.buffer.Unpooled;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.block.RitualStorageBlockEntity;
import aetherial.menu.BookStorageMenu;
import aetherial.menu.RitualStorageMenu;
import aetherial.registry.AeBlocks;

/** Covers the player-facing slot rules that are stricter than the underlying containers' fallback behavior. */
public final class StorageMenuTests {
    private static final BlockPos STORAGE = new BlockPos(5, 1, 5);
    private static final BlockPos DESTINATION = STORAGE.offset(2, 0, 0);

    private StorageMenuTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "storage_menus_filter_client_fallback_slots",
            StorageMenuTests::filtersClientFallbackSlots);
        AeGameTest.register(event, "ritual_storage_menu_cannot_take_flight_reserved_slots",
            StorageMenuTests::cannotTakeFlightReservedSlots);
    }

    private static void filtersClientFallbackSlots(GameTestHelper helper) {
        BlockPos position = helper.absolutePos(STORAGE);
        helper.setBlock(STORAGE, Blocks.AIR);
        if (helper.getLevel().getBlockEntity(position) != null) {
            helper.fail(Component.literal("the fallback menu test unexpectedly has a block entity"));
            return;
        }

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        RegistryFriendlyByteBuf bookBuffer = clientBuffer(helper, position);
        BookStorageMenu books = new BookStorageMenu(0, player.getInventory(), bookBuffer);
        if (!books.slots.getFirst().mayPlace(new ItemStack(Items.BOOK))
                || books.slots.getFirst().mayPlace(new ItemStack(Items.ENCHANTED_BOOK))
                || books.slots.getFirst().mayPlace(new ItemStack(Items.DIAMOND))) {
            helper.fail(Component.literal("the client fallback book slots did not accept only ordinary books"));
            return;
        }

        RegistryFriendlyByteBuf reagentBuffer = clientBuffer(helper, position);
        RitualStorageMenu reagents = new RitualStorageMenu(1, player.getInventory(), reagentBuffer);
        ItemStack namedLapis = new ItemStack(Items.LAPIS_LAZULI);
        namedLapis.set(DataComponents.CUSTOM_NAME, Component.literal("marked lapis"));
        if (!reagents.slots.get(0).mayPlace(namedLapis)
                || reagents.slots.get(0).mayPlace(new ItemStack(Items.AMETHYST_SHARD))
                || !reagents.slots.get(4).mayPlace(new ItemStack(Items.AMETHYST_SHARD))) {
            helper.fail(Component.literal("the client fallback reagent slots did not enforce their categories"));
            return;
        }
        reagents.slots.get(0).setByPlayer(namedLapis.copy());
        if (reagents.slots.get(1).mayPlace(new ItemStack(Items.LAPIS_LAZULI))
                || !reagents.slots.get(1).mayPlace(namedLapis)) {
            helper.fail(Component.literal("the client fallback mixed lapis with different item components"));
            return;
        }
        helper.succeed();
    }

    private static void cannotTakeFlightReservedSlots(GameTestHelper helper) {
        helper.setBlock(STORAGE, AeBlocks.RITUAL_STORAGE.get());
        RitualStorageBlockEntity storage = helper.getBlockEntity(STORAGE, RitualStorageBlockEntity.class);
        storage.insert(new ItemStack(Items.LAPIS_LAZULI, 64));
        storage.insert(new ItemStack(Items.LAPIS_LAZULI, 64));
        storage.launch(0, 80, helper.absolutePos(DESTINATION), helper.getLevel().getGameTime() + 200);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        RitualStorageMenu menu = new RitualStorageMenu(0, player.getInventory(), storage,
            helper.absolutePos(STORAGE));
        if (storage.availableInPhysicalSlot(1) != 48 || menu.slots.get(1).mayPickup(player)) {
            helper.fail(Component.literal("a partially flight-reserved physical stack was not locked as a whole"));
            return;
        }

        menu.clicked(1, 0, ContainerInput.PICKUP, player);
        menu.clicked(1, 0, ContainerInput.QUICK_MOVE, player);
        ItemStack directQuickMove = menu.quickMoveStack(player, 1);
        int carried = menu.getCarried().getCount();
        int inPlayerInventory = inventoryCount(player.getInventory());
        if (!directQuickMove.isEmpty() || carried != 0 || inPlayerInventory != 0
                || storage.storedCount(0) != 128 || storage.storedAt(0).getCount() != 64
                || storage.storedAt(1).getCount() != 64 || storage.available(0) != 48
                || storage.flights().size() != 1) {
            helper.fail(Component.literal("pickup or quick-move changed a physical stack promised to a flight"));
            return;
        }
        helper.succeed();
    }

    private static RegistryFriendlyByteBuf clientBuffer(GameTestHelper helper, BlockPos position) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(),
            helper.getLevel().registryAccess());
        buffer.writeBlockPos(position);
        return buffer;
    }

    private static int inventoryCount(Inventory inventory) {
        int count = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            count += inventory.getItem(slot).getCount();
        }
        return count;
    }
}
