package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import aetherial.block.BookStorageBlockEntity;
import aetherial.block.RitualStorageBlockEntity;
import aetherial.block.ShelfBlockEntity;
import aetherial.library.Library;
import aetherial.library.LibraryEntry;
import aetherial.registry.AeBlocks;

/** Checks that item automation sees each storage slot while respecting filters and in-flight reservations. */
public final class StorageCapabilityTests {
    private static final BlockPos BOOK_STORAGE = new BlockPos(2, 1, 2);
    private static final BlockPos SHELF = new BlockPos(8, 1, 2);
    private static final BlockPos RITUAL_STORAGE = new BlockPos(5, 1, 5);
    private static final BlockPos DESTINATION = RITUAL_STORAGE.offset(2, 0, 0);

    private StorageCapabilityTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "book_storage_item_capability_exposes_and_filters_four_slots",
            StorageCapabilityTests::bookCapability);
        AeGameTest.register(event, "shelf_item_capability_exposes_and_filters_sixteen_slots",
            StorageCapabilityTests::shelfCapability);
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

    private static void shelfCapability(GameTestHelper helper) {
        helper.setBlock(SHELF, AeBlocks.SHELF.get());
        ShelfBlockEntity shelf = helper.getBlockEntity(SHELF, ShelfBlockEntity.class);
        ResourceHandler<ItemResource> handler = itemCapability(helper, SHELF);
        if (handler == null) {
            helper.fail(Component.literal("Aetherial Shelf did not expose an item BLOCK capability"));
            return;
        }
        if (handler.size() != Library.BOOKS_PER_SHELF) {
            helper.fail(Component.literal("Aetherial Shelf capability exposed " + handler.size() + " slots"));
            return;
        }

        ItemStack singleBook = singleEnchantmentBook(helper);
        ItemResource singleEnchantment = ItemResource.of(singleBook);
        ItemResource multipleEnchantments = ItemResource.of(multiEnchantmentBook(helper));
        ItemResource ordinaryBook = ItemResource.of(Items.BOOK);
        for (int slot = 0; slot < handler.size(); slot++) {
            if (!handler.isValid(slot, singleEnchantment)
                    || handler.isValid(slot, multipleEnchantments)
                    || handler.isValid(slot, ordinaryBook)) {
                helper.fail(Component.literal("Aetherial Shelf capability did not filter physical book slot "
                    + slot));
                return;
            }
        }

        try (Transaction rejected = Transaction.openRoot()) {
            if (handler.insert(0, multipleEnchantments, 1, rejected) != 0
                    || handler.insert(0, ordinaryBook, 1, rejected) != 0) {
                helper.fail(Component.literal("Aetherial Shelf capability accepted an invalid book"));
                return;
            }
        }
        try (Transaction simulation = Transaction.openRoot()) {
            if (handler.insert(0, singleEnchantment, 1, simulation) != 1) {
                helper.fail(Component.literal("Aetherial Shelf could not simulate insertion of one enchanted book"));
                return;
            }
        }
        if (handler.getAmountAsLong(0) != 0 || !shelf.library().isEmpty()) {
            helper.fail(Component.literal("simulated shelf insertion changed its physical inventory"));
            return;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            if (handler.insert(0, singleEnchantment, 1, transaction) != 1) {
                helper.fail(Component.literal("Aetherial Shelf could not insert one single-enchantment book"));
                return;
            }
            transaction.commit();
        }
        if (handler.getAmountAsLong(0) != 1 || !handler.getResource(0).matches(singleBook)
                || shelf.library().count(new LibraryEntry("minecraft:sharpness", 3)) != 1) {
            helper.fail(Component.literal("committed shelf insertion did not preserve the enchanted book"));
            return;
        }

        try (Transaction simulation = Transaction.openRoot()) {
            if (handler.extract(0, singleEnchantment, 1, simulation) != 1) {
                helper.fail(Component.literal("Aetherial Shelf could not simulate extraction of its enchanted book"));
                return;
            }
        }
        if (handler.getAmountAsLong(0) != 1
                || shelf.library().count(new LibraryEntry("minecraft:sharpness", 3)) != 1) {
            helper.fail(Component.literal("simulated shelf extraction changed its physical inventory"));
            return;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            if (handler.extract(0, singleEnchantment, 1, transaction) != 1) {
                helper.fail(Component.literal("Aetherial Shelf could not extract its enchanted book"));
                return;
            }
            transaction.commit();
        }
        if (handler.getAmountAsLong(0) != 0 || !shelf.library().isEmpty()) {
            helper.fail(Component.literal("committed shelf extraction left the enchanted book in its slot"));
            return;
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

    private static ItemStack singleEnchantmentBook(GameTestHelper helper) {
        Holder<Enchantment> sharpness = helper.getLevel().registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
        return EnchantmentHelper.createBook(new EnchantmentInstance(sharpness, 3));
    }

    private static ItemStack multiEnchantmentBook(GameTestHelper helper) {
        Holder<Enchantment> sharpness = helper.getLevel().registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
        Holder<Enchantment> efficiency = helper.getLevel().registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY);
        ItemEnchantments.Mutable enchantments = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        enchantments.set(sharpness, 3);
        enchantments.set(efficiency, 4);
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        EnchantmentHelper.setEnchantments(book, enchantments.toImmutable());
        return book;
    }
}
