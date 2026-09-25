package aetherial.gametest;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.block.ShelfBlockEntity;
import aetherial.library.AeLibrary;
import aetherial.library.Library;
import aetherial.library.LibraryEntry;
import aetherial.registry.AeBlocks;

/** Checks that the shelf's physical books survive saves and old library rows migrate without being lost. */
public final class LibraryStorageTests {
    private static final String LEGACY_KEY = "library";
    private static final BlockPos WRITE_POS = new BlockPos(0, 1, 0);
    private static final BlockPos READ_POS = new BlockPos(1, 1, 0);

    private static final LibraryEntry SHARPNESS_VII = new LibraryEntry("minecraft:sharpness", 7);
    private static final LibraryEntry SIPHON_II = new LibraryEntry("aetherial:siphon", 2);

    private LibraryStorageTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "library_survives_a_save_and_load", LibraryStorageTests::physicalBooksRoundTrip);
        AeGameTest.register(event, "library_empty_survives_a_save_and_load", LibraryStorageTests::emptyRoundTrips);
        AeGameTest.register(event, "library_keeps_good_rows_beside_a_bad_one", LibraryStorageTests::dropsOnlyBadRows);
        AeGameTest.register(event, "library_legacy_rows_migrate_to_physical_books",
            LibraryStorageTests::legacyRowsMigrate);
        AeGameTest.register(event, "library_unresolved_legacy_rows_remain_saved",
            LibraryStorageTests::unresolvedLegacyRemainsSaved);
        AeGameTest.register(event, "shelf_slots_accept_only_single_enchantment_books",
            LibraryStorageTests::slotsRejectMultiEnchantmentBooks);
        ShelfMenuTests.register(event);
    }

    private static void physicalBooksRoundTrip(GameTestHelper helper) {
        Library sent = stock(SHARPNESS_VII, SHARPNESS_VII,
            new LibraryEntry("minecraft:sharpness", 4), SIPHON_II);
        ShelfBlockEntity source = shelf(helper, WRITE_POS);
        for (Map.Entry<LibraryEntry, Integer> tally : sent.tallies().entrySet()) {
            for (int copy = 0; copy < tally.getValue(); copy++) {
                if (!source.file(book(helper, tally.getKey()))) {
                    helper.fail(Component.literal("the physical shelf refused " + tally.getKey()));
                }
            }
        }

        ShelfBlockEntity loaded = read(helper, source.saveCustomOnly(helper.getLevel().registryAccess()));
        Library received = loaded.library();
        if (!sent.equals(received)) {
            helper.fail(Component.literal("a shelf of " + sent.size() + " physical books loaded as " + received));
        }
        if (received.count(SHARPNESS_VII) != 2) {
            helper.fail(Component.literal("two Sharpness VII books loaded as " + received.count(SHARPNESS_VII)));
        }
        helper.succeed();
    }

    private static void emptyRoundTrips(GameTestHelper helper) {
        ShelfBlockEntity loaded = read(helper,
            shelf(helper, WRITE_POS).saveCustomOnly(helper.getLevel().registryAccess()));
        if (!loaded.library().isEmpty() || loaded.inventory().getContainerSize() != Library.BOOKS_PER_SHELF) {
            helper.fail(Component.literal("an empty shelf did not load as an empty sixteen-slot inventory"));
        }
        helper.succeed();
    }

    private static void dropsOnlyBadRows(GameTestHelper helper) {
        Library legacy = stock(SHARPNESS_VII, SIPHON_II);
        LibraryEntry corruptedEntry = legacy.entries().get(0);
        LibraryEntry survivingEntry = legacy.entries().get(1);
        CompoundTag corrupted = writeLegacy(helper, legacy);
        corrupted.getList(LEGACY_KEY)
            .flatMap(rows -> rows.getCompound(0))
            .ifPresentOrElse(row -> row.putInt("count", 0),
                () -> helper.fail(Component.literal("the legacy list had no row to corrupt")));

        ShelfBlockEntity loaded = read(helper, corrupted);
        Library received = loaded.library();
        if (received.count(survivingEntry) != 1 || received.count(corruptedEntry) != 0) {
            helper.fail(Component.literal("one invalid legacy row did not leave only the valid row: " + received));
        }
        helper.succeed();
    }

    private static void legacyRowsMigrate(GameTestHelper helper) {
        Library legacy = stock(SHARPNESS_VII, SHARPNESS_VII,
            new LibraryEntry("minecraft:sharpness", 4), SIPHON_II);
        ShelfBlockEntity loaded = read(helper, writeLegacy(helper, legacy));

        if (!legacy.equals(loaded.library())) {
            helper.fail(Component.literal("the legacy shelf migrated as " + loaded.library()));
        }
        if (physicalBookCount(loaded.inventory()) != legacy.size()) {
            helper.fail(Component.literal("legacy entries did not each become a physical enchanted book"));
        }
        CompoundTag saved = loaded.saveCustomOnly(helper.getLevel().registryAccess());
        if (TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved)
                .read(LEGACY_KEY, AeLibrary.CODEC).isPresent()) {
            helper.fail(Component.literal("fully materialized legacy data was still written under the old key"));
        }
        helper.succeed();
    }

    private static void unresolvedLegacyRemainsSaved(GameTestHelper helper) {
        Library legacy = stock(new LibraryEntry("retired_addon:lost_enchantment", 5));
        ShelfBlockEntity loaded = read(helper, writeLegacy(helper, legacy));

        if (!loaded.library().isEmpty()) {
            helper.fail(Component.literal("an unregistered legacy enchantment appeared in the physical projection"));
        }
        Library savedLegacy = TagValueInput.create(ProblemReporter.DISCARDING,
                helper.getLevel().registryAccess(), loaded.saveCustomOnly(helper.getLevel().registryAccess()))
            .read(LEGACY_KEY, AeLibrary.CODEC).orElse(Library.EMPTY);
        if (!legacy.equals(savedLegacy)) {
            helper.fail(Component.literal("an unmaterializable legacy row was discarded: " + savedLegacy));
        }
        helper.succeed();
    }

    private static void slotsRejectMultiEnchantmentBooks(GameTestHelper helper) {
        ShelfBlockEntity shelf = shelf(helper, WRITE_POS);
        ItemStack multi = multiEnchantmentBook(helper);
        Container inventory = shelf.inventory();
        if (inventory.canPlaceItem(0, multi)) {
            helper.fail(Component.literal("the shelf advertised a multi-enchantment book as valid"));
        }
        inventory.setItem(0, multi);
        if (!inventory.getItem(0).isEmpty() || !shelf.library().isEmpty()) {
            helper.fail(Component.literal("the shelf stored or indexed a multi-enchantment book"));
        }

        if (!shelf.file(book(helper, SHARPNESS_VII)) || shelf.library().count(SHARPNESS_VII) != 1) {
            helper.fail(Component.literal("a valid one-enchantment book was refused"));
        }
        helper.succeed();
    }

    private static Library stock(LibraryEntry... entries) {
        Library stocked = Library.EMPTY;
        for (LibraryEntry entry : entries) {
            stocked = stocked.add(entry, 100).orElseThrow();
        }
        return stocked;
    }

    private static ItemStack book(GameTestHelper helper, LibraryEntry entry) {
        Holder<Enchantment> enchantment = AeLibrary.resolve(helper.getLevel().registryAccess(), entry)
            .orElseThrow(() -> new IllegalStateException("test enchantment is not registered: " + entry));
        return EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, entry.level()));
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

    private static int physicalBookCount(Container inventory) {
        int count = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            count += inventory.getItem(slot).getCount();
        }
        return count;
    }

    private static CompoundTag writeLegacy(GameTestHelper helper, Library library) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING,
            helper.getLevel().registryAccess());
        output.store(LEGACY_KEY, AeLibrary.CODEC, library);
        return output.buildResult();
    }

    private static ShelfBlockEntity read(GameTestHelper helper, CompoundTag tag) {
        ShelfBlockEntity shelf = shelf(helper, READ_POS);
        shelf.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING,
            helper.getLevel().registryAccess(), tag));
        return shelf;
    }

    private static ShelfBlockEntity shelf(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, AeBlocks.SHELF.get());
        return helper.getBlockEntity(pos, ShelfBlockEntity.class);
    }
}
