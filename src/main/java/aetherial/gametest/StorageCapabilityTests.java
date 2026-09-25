package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import aetherial.block.BookStorageBlockEntity;
import aetherial.block.RitualStorageBlockEntity;
import aetherial.registry.AeBlocks;

/** Checks that item automation sees each storage slot while respecting filters and in-flight reservations. */
public final class StorageCapabilityTests {
    private static final BlockPos BOOK_STORAGE = new BlockPos(2, 1, 2);
    private static final BlockPos RITUAL_STORAGE = new BlockPos(5, 1, 5);
    private static final BlockPos DESTINATION = RITUAL_STORAGE.offset(2, 0, 0);

    private StorageCapabilityTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "book_storage_item_capability_exposes_and_filters_four_slots",
            StorageCapabilityTests::bookCapability);
        AeGameTest.register(event, "ritual_storage_item_capability_exposes_and_filters_reagent_slots",
            StorageCapabilityTests::ritualCapability);
        AeGameTest.register(event, "ritual_storage_item_capability_extracts_only_unreserved_stock",
            StorageCapabilityTests::reservationSafeExtraction);
    }

    private static void bookCapability(GameTestHelper helper) {
        helper.setBlock(BOOK_STORAGE, AeBlocks.BOOK_STORAGE.get());
        BookStorageBlockEntity storage = helper.getBlockEntity(BOOK_STORAGE, BookStorageBlockEntity.class);
        ResourceHandler<ItemResource> handler = itemCapability(helper, BOOK_STORAGE);
        if (handler == null) {
            helper.fail(Component.literal("Book Storage did not expose an item BLOCK capability"));
            return;
        }

        ItemResource book = ItemResource.of(Items.BOOK);
        ItemResource diamond = ItemResource.of(Items.DIAMOND);
        if (handler.size() != BookStorageBlockEntity.SLOT_COUNT) {
            helper.fail(Component.literal("Book Storage capability exposed " + handler.size() + " slots"));
        }
        for (int slot = 0; slot < BookStorageBlockEntity.SLOT_COUNT; slot++) {
            if (!handler.isValid(slot, book) || handler.isValid(slot, diamond)) {
                helper.fail(Component.literal("Book Storage capability did not preserve its book-only slot filter"));
            }
        }

        try (Transaction rejected = Transaction.openRoot()) {
            if (handler.insert(0, diamond, 1, rejected) != 0) {
                helper.fail(Component.literal("Book Storage capability accepted a non-book item"));
            }
        }
        try (Transaction transaction = Transaction.openRoot()) {
            for (int slot = 0; slot < BookStorageBlockEntity.SLOT_COUNT; slot++) {
                int inserted = handler.insert(slot, book, slot + 1, transaction);
                if (inserted != slot + 1) {
                    helper.fail(Component.literal("Book Storage capability inserted " + inserted
                        + " books into slot " + slot));
                }
            }
            transaction.commit();
        }

        int stored = 0;
        for (int slot = 0; slot < BookStorageBlockEntity.SLOT_COUNT; slot++) {
            int expected = slot + 1;
            if (handler.getAmountAsLong(slot) != expected
                    || !handler.getResource(slot).matches(new ItemStack(Items.BOOK))) {
                helper.fail(Component.literal("Book Storage capability lost the contents of slot " + slot));
            }
            stored += expected;
        }
        if (storage.count() != stored) {
            helper.fail(Component.literal("Book Storage contains " + storage.count()
                + " books after a capability commit"));
        }
        helper.succeed();
    }

    private static void ritualCapability(GameTestHelper helper) {
        helper.setBlock(RITUAL_STORAGE, AeBlocks.RITUAL_STORAGE.get());
        RitualStorageBlockEntity storage = helper.getBlockEntity(RITUAL_STORAGE, RitualStorageBlockEntity.class);
        ResourceHandler<ItemResource> handler = itemCapability(helper, RITUAL_STORAGE);
        if (handler == null) {
            helper.fail(Component.literal("Ritual Storage did not expose an item BLOCK capability"));
            return;
        }
        if (handler.size() != RitualStorageBlockEntity.PHYSICAL_SLOT_COUNT) {
            helper.fail(Component.literal("Ritual Storage capability exposed " + handler.size() + " slots"));
        }

        try (Transaction transaction = Transaction.openRoot()) {
            for (int slot = 0; slot < RitualStorageBlockEntity.PHYSICAL_SLOT_COUNT; slot++) {
                int category = slot / RitualStorageBlockEntity.SLOTS_PER_CATEGORY;
                ItemResource expected = ItemResource.of(RitualStorageBlockEntity.itemAt(category));
                ItemResource wrong = ItemResource.of(
                    RitualStorageBlockEntity.itemAt((category + 1) % RitualStorageBlockEntity.CATEGORY_COUNT));
                if (!handler.isValid(slot, expected) || handler.isValid(slot, wrong)) {
                    helper.fail(Component.literal("Ritual Storage capability did not filter reagent slot " + slot));
                }
                if (handler.insert(slot, wrong, 1, transaction) != 0
                        || handler.insert(slot, expected, 1, transaction) != 1) {
                    helper.fail(Component.literal("Ritual Storage capability inserted the wrong reagent in slot "
                        + slot));
                }
            }
            transaction.commit();
        }

        for (int slot = 0; slot < RitualStorageBlockEntity.PHYSICAL_SLOT_COUNT; slot++) {
            int category = slot / RitualStorageBlockEntity.SLOTS_PER_CATEGORY;
            ItemResource expected = ItemResource.of(RitualStorageBlockEntity.itemAt(category));
            if (handler.getAmountAsLong(slot) != 1 || !handler.getResource(slot).equals(expected)) {
                helper.fail(Component.literal("Ritual Storage capability lost the contents of slot " + slot));
            }
        }
        if (storage.getContainerSize() != RitualStorageBlockEntity.PHYSICAL_SLOT_COUNT) {
            helper.fail(Component.literal("Ritual Storage capability bypassed the physical inventory"));
        }
        helper.succeed();
    }

    private static void reservationSafeExtraction(GameTestHelper helper) {
        helper.setBlock(RITUAL_STORAGE, AeBlocks.RITUAL_STORAGE.get());
        RitualStorageBlockEntity storage = helper.getBlockEntity(RITUAL_STORAGE, RitualStorageBlockEntity.class);
        storage.insert(new ItemStack(Items.LAPIS_LAZULI, 64));
        storage.insert(new ItemStack(Items.LAPIS_LAZULI, 64));
        storage.launch(0, 80, helper.absolutePos(DESTINATION), helper.getLevel().getGameTime() + 2);

        ResourceHandler<ItemResource> handler = itemCapability(helper, RITUAL_STORAGE);
        if (handler == null) {
            helper.fail(Component.literal("Ritual Storage did not expose an item BLOCK capability"));
            return;
        }
        ItemResource lapis = ItemResource.of(Items.LAPIS_LAZULI);
        try (Transaction simulation = Transaction.openRoot()) {
            int fromReservedSlot = handler.extract(0, lapis, 64, simulation);
            int acrossAllSlots = handler.extract(lapis, 128, simulation);
            if (fromReservedSlot != 0 || acrossAllSlots != 48) {
                helper.fail(Component.literal("simulated extraction reported " + fromReservedSlot + " from a fully "
                    + "reserved slot and " + acrossAllSlots + " total unreserved lapis"));
            }
        }
        if (storage.storedCount(0) != 128 || storage.available(0) != 48) {
            helper.fail(Component.literal("a simulated extraction changed reserved or available lapis"));
        }

        try (Transaction transaction = Transaction.openRoot()) {
            int extracted = handler.extract(lapis, 128, transaction);
            if (extracted != 48) {
                helper.fail(Component.literal("committed capability extraction reported " + extracted
                    + " unreserved lapis"));
            }
            transaction.commit();
        }
        if (storage.storedCount(0) != 80 || storage.available(0) != 0
                || storage.getItem(0).getCount() != 64 || storage.getItem(1).getCount() != 16) {
            helper.fail(Component.literal("capability extraction changed stock reserved for the flight"));
        }
        helper.succeed();
    }

    private static ResourceHandler<ItemResource> itemCapability(GameTestHelper helper, BlockPos relative) {
        return helper.getLevel().getCapability(Capabilities.Item.BLOCK, helper.absolutePos(relative), null);
    }
}
