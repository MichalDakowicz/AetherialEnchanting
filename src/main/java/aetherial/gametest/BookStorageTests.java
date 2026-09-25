package aetherial.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.block.BookStorageBlockEntity;
import aetherial.registry.AeBlocks;

/** Exercises Book Storage as an item inventory, including the save format that predates its slots. */
public final class BookStorageTests {
    private static final String LEGACY_BOOKS_KEY = "books";
    private static final BlockPos STORAGE = new BlockPos(0, 1, 0);

    private BookStorageTests() {}

    /** Exposed for the central gametest registrar, which is integrated separately. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "book_storage_holds_multiple_stacks_and_filters_items",
            BookStorageTests::multipleStacksAndFilter);
        AeGameTest.register(event, "book_storage_consumes_across_slots_without_partial_loss",
            BookStorageTests::consumesAcrossSlots);
        AeGameTest.register(event, "book_storage_slots_survive_save_and_load", BookStorageTests::roundTrips);
        AeGameTest.register(event, "book_storage_migrates_the_legacy_books_stack", BookStorageTests::migratesLegacy);
        AeGameTest.register(event, "book_storage_drops_every_slot_when_broken", BookStorageTests::dropsAllSlots);
    }

    private static void multipleStacksAndFilter(GameTestHelper helper) {
        BookStorageBlockEntity storage = detached(helper);
        ItemStack first = new ItemStack(Items.BOOK, 64);
        ItemStack second = new ItemStack(Items.BOOK, 64);

        if (storage.getContainerSize() != 4 || storage.insert(first) != 64 || storage.insert(second) != 64
                || storage.count() != 128 || storage.getItem(0).getCount() != 64
                || storage.getItem(1).getCount() != 64) {
            helper.fail(Component.literal("four book slots stored " + storage.count() + " books after two stacks"));
        }

        ItemStack rejected = new ItemStack(Items.DIAMOND, 3);
        if (storage.insert(rejected) != 0 || rejected.getCount() != 3 || !storage.getItem(2).isEmpty()) {
            helper.fail(Component.literal("Book Storage accepted or consumed a non-book item"));
        }
        storage.setItem(2, rejected);
        if (!storage.getItem(2).isEmpty() || rejected.getCount() != 3) {
            helper.fail(Component.literal("the Container slot filter accepted a non-book item"));
        }

        storage.insert(new ItemStack(Items.BOOK, 64));
        storage.insert(new ItemStack(Items.BOOK, 52));
        ItemStack partial = new ItemStack(Items.BOOK, 20);
        int accepted = storage.insert(partial);
        ItemStack full = new ItemStack(Items.BOOK, 64);
        if (accepted != 12 || storage.count() != 256 || partial.getCount() != 20
                || storage.insert(full) != 0 || full.getCount() != 64 || storage.count() != 256) {
            helper.fail(Component.literal("a full storage lost books instead of reporting the accepted twelve"));
        }
        helper.succeed();
    }

    private static void consumesAcrossSlots(GameTestHelper helper) {
        BookStorageBlockEntity storage = detached(helper);
        storage.insert(new ItemStack(Items.BOOK, 64));
        storage.insert(new ItemStack(Items.BOOK, 16));

        if (!storage.consume(70) || storage.count() != 10 || !storage.getItem(0).isEmpty()
                || storage.getItem(1).getCount() != 10) {
            helper.fail(Component.literal("consuming across slots left " + storage.count() + " books"));
        }
        if (storage.consume(11) || storage.consume(-1) || storage.count() != 10) {
            helper.fail(Component.literal("a refused consume changed the remaining ten books"));
        }

        List<ItemStack> taken = storage.takeAll();
        int retrieved = taken.stream().mapToInt(ItemStack::getCount).sum();
        if (retrieved != 10 || !storage.isEmpty()) {
            helper.fail(Component.literal("empty-hand retrieval returned " + retrieved + " books and left "
                + storage.count()));
        }
        helper.succeed();
    }

    private static void roundTrips(GameTestHelper helper) {
        BookStorageBlockEntity source = detached(helper);
        source.insert(new ItemStack(Items.BOOK, 64));
        source.insert(new ItemStack(Items.BOOK, 27));

        BookStorageBlockEntity loaded = read(helper, source.saveCustomOnly(helper.getLevel().registryAccess()));
        if (loaded.getContainerSize() != 4 || loaded.count() != 91 || loaded.getItem(0).getCount() != 64
                || loaded.getItem(1).getCount() != 27 || !loaded.getItem(2).isEmpty()) {
            helper.fail(Component.literal("saving and loading the four-slot inventory returned "
                + loaded.count() + " books"));
        }
        helper.succeed();
    }

    private static void migratesLegacy(GameTestHelper helper) {
        CompoundTag oldSave = legacyTag(helper, 37);
        BookStorageBlockEntity loaded = read(helper, oldSave);
        BookStorageBlockEntity savedAgain = read(helper,
            loaded.saveCustomOnly(helper.getLevel().registryAccess()));
        if (loaded.count() != 37 || loaded.getItem(0).getCount() != 37 || savedAgain.count() != 37) {
            helper.fail(Component.literal("the old books key migrated to " + savedAgain.count() + " books"));
        }

        BookStorageBlockEntity newFormat = detached(helper);
        newFormat.insert(new ItemStack(Items.BOOK, 21));
        CompoundTag bothFormats = newFormat.saveCustomOnly(helper.getLevel().registryAccess());
        bothFormats.put(LEGACY_BOOKS_KEY, oldSave.get(LEGACY_BOOKS_KEY));
        BookStorageBlockEntity preferredSlots = read(helper, bothFormats);
        if (preferredSlots.count() != 21) {
            helper.fail(Component.literal("a stale legacy key duplicated books in the new slot save"));
        }

        TagValueOutput emptyNewFormat = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
            helper.getLevel().registryAccess());
        ContainerHelper.saveAllItems(emptyNewFormat,
            NonNullList.withSize(BookStorageBlockEntity.SLOT_COUNT, ItemStack.EMPTY));
        emptyNewFormat.store(LEGACY_BOOKS_KEY, ItemStack.CODEC, new ItemStack(Items.BOOK, 37));
        BookStorageBlockEntity emptySlotsWin = read(helper, emptyNewFormat.buildResult());
        if (emptySlotsWin.count() != 0) {
            helper.fail(Component.literal("an empty new slot list resurrected a stale legacy stack"));
        }
        helper.succeed();
    }

    /** Book drops are queried around the test's forced column so neighboring templates cannot satisfy the count. */
    private static void dropsAllSlots(GameTestHelper helper) {
        helper.setBlock(STORAGE, AeBlocks.BOOK_STORAGE.get());
        BookStorageBlockEntity storage = helper.getBlockEntity(STORAGE, BookStorageBlockEntity.class);
        storage.insert(new ItemStack(Items.BOOK, 64));
        storage.insert(new ItemStack(Items.BOOK, 37));

        ServerLevel level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(STORAGE);
        Block.dropResources(level.getBlockState(absolute), level, absolute, storage, null, ItemStack.EMPTY);
        level.removeBlock(absolute, false);

        int dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(absolute).inflate(1.0),
                entity -> entity.getItem().is(Items.BOOK)).stream()
            .map(ItemEntity::getItem)
            .mapToInt(ItemStack::getCount)
            .sum();
        if (dropped != 101) {
            helper.fail(Component.literal("breaking Book Storage dropped " + dropped + " books rather than 101"));
        }
        helper.succeed();
    }

    private static BookStorageBlockEntity detached(GameTestHelper helper) {
        return new BookStorageBlockEntity(helper.absolutePos(STORAGE), AeBlocks.BOOK_STORAGE.get().defaultBlockState());
    }

    private static BookStorageBlockEntity read(GameTestHelper helper, CompoundTag saved) {
        BookStorageBlockEntity loaded = detached(helper);
        loaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING,
            helper.getLevel().registryAccess(), saved));
        return loaded;
    }

    private static CompoundTag legacyTag(GameTestHelper helper, int count) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
            helper.getLevel().registryAccess());
        output.store(LEGACY_BOOKS_KEY, ItemStack.CODEC, new ItemStack(Items.BOOK, count));
        return output.buildResult();
    }
}
