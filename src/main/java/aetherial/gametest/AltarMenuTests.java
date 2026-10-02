package aetherial.gametest;

import io.netty.buffer.Unpooled;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.menu.AltarMenu;
import aetherial.menu.AltarLayout;
import aetherial.block.AltarBlockEntity;
import aetherial.block.BookStorageBlockEntity;
import aetherial.block.RitualStorageBlockEntity;
import aetherial.block.ShelfBlockEntity;
import aetherial.enchant.AeInscription;
import aetherial.library.AeLibrary;
import aetherial.library.Library;
import aetherial.library.LibraryEntry;
import aetherial.registry.AeBlocks;
import aetherial.structure.ComponentRole;
import aetherial.structure.RoomSurvey;

/**
 * Does the survey survive the trip to the client?
 *
 * <p>The structure panel is drawn from a {@link RoomSurvey} rebuilt on the client out of the menu's extra-data
 * buffer. If the two halves of that ever disagree the failure is <b>a panel quietly showing the wrong room</b>
 * — no exception, no log line, just numbers a player would take at face value and build against. That is worth
 * a test even though the encoding is six lines.
 *
 * <p>Here rather than in a unit test because {@code RegistryFriendlyByteBuf} needs a registry access, and a
 * running server is the honest way to get one.
 */
public final class AltarMenuTests {
    /** Not a round number and not zero, so a mis-read field is a visibly wrong answer rather than a likely one. */
    private static final int LIBRARY_SIZE = 37;
    private static final int BLANK_BOOKS = 11;

    private AltarMenuTests() {}

    /** Files every case. Called from {@link RegisterGameTestsEvent}. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "altar_menu_survey_survives_the_wire", AltarMenuTests::surveyRoundTrips);
        AeGameTest.register(event, "altar_menu_empty_survey_survives_the_wire", AltarMenuTests::emptyRoundTrips);
        AeGameTest.register(event, "altar_menu_shift_click_moves_book_to_input", AltarMenuTests::shiftClickMovesToInput);
        AeGameTest.register(event, "altar_menu_shift_right_click_files_book", AltarMenuTests::shiftRightFiles);
        AeGameTest.register(event, "altar_menu_storage_row_withdraws_book", AltarMenuTests::withdrawsBook);
        AeGameTest.register(event, "altar_menu_storage_shift_click_files_book", AltarMenuTests::storageShiftFiles);
        AeGameTest.register(event, "altar_menu_multi_book_uses_one_blank_per_extra_enchantment",
            AltarMenuTests::multiBookUsesBlankBooks);
        AeGameTest.register(event, "altar_menu_multi_book_refusal_is_atomic",
            AltarMenuTests::multiBookRefusalIsAtomic);
        AeGameTest.register(event, "altar_menu_storage_shift_click_stores_supplies",
            AltarMenuTests::storageShiftStoresSupplies);
        AeGameTest.register(event, "altar_menu_view_state_survives_reopen", AltarMenuTests::viewStateSurvives);
        AeGameTest.register(event, "altar_menu_includes_ritual_storage_stock", AltarMenuTests::ritualStock);
    }

    /** Counts and dimmed figures both come back, for every role the mod has. */
    private static void surveyRoundTrips(GameTestHelper helper) {
        RoomSurvey.Builder builder = RoomSurvey.builder();

        // A different clearness per role, so a swapped pair of entries is a failure rather than a coincidence.
        // Two components for each, one of them partly walled in, which is the case the panel exists to show.
        for (ComponentRole role : ComponentRole.values()) {
            builder.add(role, 1.0);
            builder.add(role, 0.5);
        }
        RoomSurvey sent = builder.build();

        RoomSurvey received = roundTrip(helper, sent);

        for (ComponentRole role : ComponentRole.values()) {
            if (received.count(role) != sent.count(role)) {
                helper.fail(Component.literal(role + " count came back as " + received.count(role)
                    + " rather than " + sent.count(role)));
            }

            // Compared exactly: both sides are the same double, written and read as eight bytes. A tolerance
            // here would hide precisely the encoding bug this test is for.
            if (received.effectiveCount(role) != sent.effectiveCount(role)) {
                helper.fail(Component.literal(role + " effective count came back as "
                    + received.effectiveCount(role) + " rather than " + sent.effectiveCount(role)));
            }
        }
        helper.succeed();
    }

    /**
     * The common case in play, and the one an encoder is most likely to get wrong: a bare altar.
     *
     * <p>An empty survey writes no entries at all, so this is the case where a length prefix written or read in
     * the wrong order would desynchronise the buffer rather than merely produce wrong numbers.
     */
    private static void emptyRoundTrips(GameTestHelper helper) {
        RoomSurvey received = roundTrip(helper, RoomSurvey.empty());

        for (ComponentRole role : ComponentRole.values()) {
            if (received.count(role) != 0) {
                helper.fail(Component.literal("an empty room came back with " + received.count(role)
                    + " of " + role));
            }
        }
        helper.succeed();
    }

    /**
     * Writes a survey and reads it back through the menu's own client constructor.
     *
     * <p>Goes through {@code AltarMenu} rather than calling a decoder directly, because the thing being tested
     * is that the block's write and the menu's read agree — and the read is private, as it should be. The
     * block position in front of it is part of that contract: the client constructor reads it first, so a write
     * that forgot it would shift every field after.
     */
    private static RoomSurvey roundTrip(GameTestHelper helper, RoomSurvey survey) {
        RegistryFriendlyByteBuf buffer =
            new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());

        buffer.writeBlockPos(helper.absolutePos(BlockPos.ZERO));
        AltarMenu.writeSurvey(buffer, survey);

        // The library's used count rides after the survey. A distinctive value rather than zero, so that a
        // reader which fell out of step with the writer produces a wrong number here instead of a plausible
        // one -- this field is the whole reason the buffer is worth a test a second time.
        buffer.writeVarInt(LIBRARY_SIZE);
        buffer.writeVarInt(BLANK_BOOKS);
        AltarMenu.writeInscriptionSnapshot(buffer, null);
        buffer.writeVarInt(7);

        AltarMenu menu = new AltarMenu(0, helper.makeMockPlayer(GameType.SURVIVAL).getInventory(), buffer);
        if (menu.librarySize() != LIBRARY_SIZE) {
            helper.fail(Component.literal("the library size came back as " + menu.librarySize()
                + " rather than " + LIBRARY_SIZE));
        }
        if (menu.blankBooks() != BLANK_BOOKS) {
            helper.fail(Component.literal("the blank-book count came back as " + menu.blankBooks()
                + " rather than " + BLANK_BOOKS));
        }
        if (menu.blankRunes() != 7 || buffer.readableBytes() != 0) {
            helper.fail(Component.literal("the blank-rune count or wire boundary did not round-trip"));
        }
        buffer.release();
        return menu.room();
    }

    private static void shiftClickMovesToInput(GameTestHelper helper) {
        MenuFixture fixture = fixture(helper);
        fixture.player().getInventory().setItem(9, enchantedBook(helper));

        fixture.menu().clicked(1, 0, ContainerInput.QUICK_MOVE, fixture.player());

        if (!fixture.menu().input().is(net.minecraft.world.item.Items.ENCHANTED_BOOK)) {
            helper.fail(Component.literal("primary Shift-click did not move the book into the altar slot"));
        }
        if (!fixture.altar().library(helper.getLevel()).isEmpty()) {
            helper.fail(Component.literal("primary Shift-click filed the book instead of moving it"));
        }
        helper.succeed();
    }

    private static void shiftRightFiles(GameTestHelper helper) {
        MenuFixture fixture = fixture(helper);
        fixture.player().getInventory().setItem(9, enchantedBook(helper));

        fixture.menu().clicked(1, 1, ContainerInput.QUICK_MOVE, fixture.player());

        if (!fixture.player().getInventory().getItem(9).isEmpty()) {
            helper.fail(Component.literal("secondary Shift-click did not consume the filed book"));
        }
        if (fixture.altar().library(helper.getLevel())
                .count(new LibraryEntry("minecraft:sharpness", 3)) != 1) {
            helper.fail(Component.literal("secondary Shift-click did not file Sharpness III"));
        }
        if (!fixture.menu().input().isEmpty()) {
            helper.fail(Component.literal("secondary Shift-click moved the book into the altar slot"));
        }
        helper.succeed();
    }

    private static void storageShiftFiles(GameTestHelper helper) {
        MenuFixture fixture = fixture(helper);
        fixture.player().getInventory().setItem(9, enchantedBook(helper));
        fixture.menu().setPage(AltarLayout.Page.STORAGE);

        fixture.menu().clicked(1, 0, ContainerInput.QUICK_MOVE, fixture.player());

        if (!fixture.player().getInventory().getItem(9).isEmpty()) {
            helper.fail(Component.literal("storage-page Shift-click did not consume the filed book"));
        }
        if (fixture.altar().library(helper.getLevel())
                .count(new LibraryEntry("minecraft:sharpness", 3)) != 1) {
            helper.fail(Component.literal("storage-page Shift-click did not file Sharpness III"));
        }
        if (!fixture.menu().input().isEmpty()) {
            helper.fail(Component.literal("storage-page Shift-click exposed or filled the worked-item slot"));
        }
        helper.succeed();
    }

    private static void multiBookUsesBlankBooks(GameTestHelper helper) {
        MenuFixture fixture = fixture(helper);
        BlockPos storagePos = new BlockPos(1, 1, 1).offset(0, 0, 3);
        helper.setBlock(storagePos, AeBlocks.BOOK_STORAGE.get());
        BookStorageBlockEntity storage = helper.getBlockEntity(storagePos, BookStorageBlockEntity.class);
        storage.insert(new ItemStack(Items.BOOK, 1));

        ItemStack source = multiEnchantmentBook(helper);
        fixture.player().getInventory().setItem(9, source);
        fixture.menu().setPage(AltarLayout.Page.STORAGE);
        fixture.menu().clicked(1, 0, ContainerInput.QUICK_MOVE, fixture.player());

        LibraryEntry sharpness = new LibraryEntry("minecraft:sharpness", 3);
        LibraryEntry efficiency = new LibraryEntry("minecraft:efficiency", 4);
        if (!fixture.player().getInventory().getItem(9).isEmpty() || storage.count() != 0) {
            helper.fail(Component.literal("filing a two-enchantment book did not trade one blank for the extra copy"));
        }
        if (fixture.altar().library(helper.getLevel()).count(sharpness) != 1
                || fixture.altar().library(helper.getLevel()).count(efficiency) != 1) {
            helper.fail(Component.literal("the filed book did not become one copy of each enchantment"));
        }

        int physicalBooks = 0;
        for (int slot = 0; slot < fixture.altar().shelves(helper.getLevel()).getFirst().inventory()
                .getContainerSize(); slot++) {
            ItemStack filed = fixture.altar().shelves(helper.getLevel()).getFirst().inventory().getItem(slot);
            if (filed.isEmpty()) {
                continue;
            }
            physicalBooks++;
            if (filed.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).size() != 1) {
                helper.fail(Component.literal("a shelf slot contains a multi-enchantment book"));
            }
            if (!filed.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY).isEmpty()) {
                helper.fail(Component.literal("a split enchanted book wrote its enchantment as active equipment data"));
            }
            if (!filed.getOrDefault(DataComponents.CUSTOM_NAME, Component.empty())
                    .equals(Component.literal("Keepsake"))) {
                helper.fail(Component.literal("splitting the book lost its custom name"));
            }
        }
        if (physicalBooks != 2) {
            helper.fail(Component.literal("a two-enchantment book left " + physicalBooks + " physical books"));
        }
        helper.succeed();
    }

    private static void multiBookRefusalIsAtomic(GameTestHelper helper) {
        MenuFixture fixture = fixture(helper);
        BlockPos storagePos = new BlockPos(1, 1, 1).offset(0, 0, 3);
        helper.setBlock(storagePos, AeBlocks.BOOK_STORAGE.get());
        BookStorageBlockEntity storage = helper.getBlockEntity(storagePos, BookStorageBlockEntity.class);
        ShelfBlockEntity shelf = fixture.altar().shelves(helper.getLevel()).getFirst();
        ItemStack source = multiEnchantmentBook(helper);
        fixture.player().getInventory().setItem(9, source);
        fixture.menu().setPage(AltarLayout.Page.STORAGE);

        fixture.menu().clicked(1, 0, ContainerInput.QUICK_MOVE, fixture.player());
        if (fixture.player().getInventory().getItem(9).isEmpty() || !shelf.library().isEmpty()) {
            helper.fail(Component.literal("a multi-book filing without blanks changed the input or shelf"));
        }

        storage.insert(new ItemStack(Items.BOOK, 1));
        for (int i = 0; i < Library.BOOKS_PER_SHELF - 1; i++) {
            if (!shelf.file(enchantedBook(helper))) {
                helper.fail(Component.literal("could not prepare a shelf with exactly one free slot"));
            }
        }
        fixture.menu().clicked(1, 0, ContainerInput.QUICK_MOVE, fixture.player());
        if (fixture.player().getInventory().getItem(9).isEmpty()
                || shelf.library().size() != Library.BOOKS_PER_SHELF - 1 || storage.count() != 1) {
            helper.fail(Component.literal("a filing without enough shelf room lost its book or blank"));
        }
        helper.succeed();
    }

    private static void storageShiftStoresSupplies(GameTestHelper helper) {
        BlockPos altarPos = new BlockPos(1, 1, 1);
        BlockPos bookStoragePos = altarPos.offset(0, 0, 2);
        BlockPos ritualStoragePos = altarPos.offset(2, 0, 0);
        helper.setBlock(altarPos, AeBlocks.ALTAR.get());
        helper.setBlock(bookStoragePos, AeBlocks.BOOK_STORAGE.get());
        helper.setBlock(ritualStoragePos, AeBlocks.RITUAL_STORAGE.get());
        AltarBlockEntity altar = helper.getBlockEntity(altarPos, AltarBlockEntity.class);
        BookStorageBlockEntity books = helper.getBlockEntity(bookStoragePos, BookStorageBlockEntity.class);
        RitualStorageBlockEntity reagents = helper.getBlockEntity(ritualStoragePos,
            RitualStorageBlockEntity.class);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        AltarMenu menu = (AltarMenu) altar.createMenu(5, player.getInventory(), player);
        menu.setPage(AltarLayout.Page.STORAGE);

        player.getInventory().setItem(9, new ItemStack(Items.BOOK, 12));
        menu.clicked(1, 0, ContainerInput.QUICK_MOVE, player);
        player.getInventory().setItem(10, new ItemStack(Items.LAPIS_LAZULI, 17));
        menu.clicked(2, 0, ContainerInput.QUICK_MOVE, player);
        player.getInventory().setItem(11, new ItemStack(Items.COBBLESTONE, 5));
        menu.clicked(3, 0, ContainerInput.QUICK_MOVE, player);

        if (!player.getInventory().getItem(9).isEmpty() || books.count() != 12 || menu.blankBooks() != 12) {
            helper.fail(Component.literal("storage-page Shift-click did not store and refresh ordinary books"));
        }
        if (!player.getInventory().getItem(10).isEmpty() || reagents.available(0) != 17
                || menu.ritualStock().lapis() != 17) {
            helper.fail(Component.literal("storage-page Shift-click did not store and refresh recipe items"));
        }
        if (player.getInventory().getItem(11).getCount() != 5 || !menu.input().isEmpty()) {
            helper.fail(Component.literal("storage-page Shift-click put an unsupported item in the hidden slot"));
        }
        helper.succeed();
    }

    private static void viewStateSurvives(GameTestHelper helper) {
        BlockPos altarPos = new BlockPos(1, 1, 1);
        helper.setBlock(altarPos, AeBlocks.ALTAR.get());
        AltarBlockEntity altar = helper.getBlockEntity(altarPos, AltarBlockEntity.class);
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        AltarMenu menu = (AltarMenu) altar.createMenu(3, player.getInventory(), player);
        Holder<Enchantment> sharpness = helper.getLevel().registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
        int sharpnessIndex = menu.inscriptionCatalog().indexOf(sharpness);

        menu.clickMenuButton(player, AltarMenu.pageStateButtonId(AltarLayout.Page.GUIDE));
        menu.clickMenuButton(player,
            AltarMenu.inscriptionStateButtonId(sharpnessIndex, 4, AeInscription.Source.LIBRARY));

        CompoundTag saved = altar.saveCustomOnly(helper.getLevel().registryAccess());
        AltarBlockEntity loaded = new AltarBlockEntity(helper.absolutePos(altarPos),
            AeBlocks.ALTAR.get().defaultBlockState());
        loaded.loadCustomOnly(TagValueInput.create(ProblemReporter.DISCARDING,
            helper.getLevel().registryAccess(), saved));
        if (loaded.viewState().page() != AltarLayout.Page.GUIDE
                || !loaded.viewState().enchantmentId().equals("minecraft:sharpness")
                || loaded.viewState().level() != 4
                || loaded.viewState().source() != AeInscription.Source.LIBRARY) {
            helper.fail(Component.literal("the altar did not reopen on its saved guide and inscription state"));
        }
        helper.succeed();
    }

    private static void ritualStock(GameTestHelper helper) {
        BlockPos altarPos = new BlockPos(1, 1, 1);
        BlockPos storagePos = altarPos.offset(0, 0, 2);
        helper.setBlock(altarPos, AeBlocks.ALTAR.get());
        helper.setBlock(storagePos, AeBlocks.RITUAL_STORAGE.get());
        RitualStorageBlockEntity storage = helper.getBlockEntity(storagePos, RitualStorageBlockEntity.class);
        storage.insert(new ItemStack(Items.LAPIS_LAZULI, 17));
        storage.insert(new ItemStack(Items.AMETHYST_SHARD, 9));

        AltarBlockEntity altar = helper.getBlockEntity(altarPos, AltarBlockEntity.class);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        AltarMenu menu = (AltarMenu) altar.createMenu(4, player.getInventory(), player);
        if (menu.ritualStock().lapis() != 17 || menu.ritualStock().amethyst() != 9
                || menu.ritualStock().diamonds() != 0 || menu.ritualStock().tomes() != 0) {
            helper.fail(Component.literal("the storage page snapshot did not include ritual-storage stock"));
        }
        helper.succeed();
    }

    private static void withdrawsBook(GameTestHelper helper) {
        BlockPos altarPos = new BlockPos(1, 1, 1);
        helper.setBlock(altarPos, AeBlocks.ALTAR.get());
        helper.setBlock(altarPos.offset(0, 0, 2), AeBlocks.SHELF.get());
        AltarBlockEntity altar = helper.getBlockEntity(altarPos, AltarBlockEntity.class);
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        LibraryEntry entry = new LibraryEntry("minecraft:sharpness", 3);
        if (!altar.file(helper.getLevel(), entry)) {
            helper.fail(Component.literal("fixture could not file Sharpness III"));
        }

        AltarMenu menu = (AltarMenu) altar.createMenu(2, player.getInventory(), player);
        menu.clickMenuButton(player, AltarMenu.withdrawBookButtonId(0));

        if (altar.library(helper.getLevel()).count(entry) != 0) {
            helper.fail(Component.literal("withdrawing left Sharpness III on the shelf"));
        }
        if (menu.library().count(entry) != 0) {
            helper.fail(Component.literal("withdrawing left the open menu's library snapshot stale"));
        }
        boolean received = false;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(Items.ENCHANTED_BOOK)
                    && EnchantmentHelper.getEnchantmentsForCrafting(stack).keySet().stream()
                        .anyMatch(enchantment -> AeLibrary.entryOf(enchantment,
                            EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(enchantment))
                            .equals(entry))) {
                received = true;
                break;
            }
        }
        if (!received) {
            helper.fail(Component.literal("withdrawing did not return a Sharpness III book"));
        }
        helper.succeed();
    }

    private static MenuFixture fixture(GameTestHelper helper) {
        BlockPos altarPos = new BlockPos(1, 1, 1);
        helper.setBlock(altarPos, AeBlocks.ALTAR.get());
        helper.setBlock(altarPos.offset(0, 0, 2), AeBlocks.SHELF.get());
        AltarBlockEntity altar = helper.getBlockEntity(altarPos, AltarBlockEntity.class);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        AltarMenu menu = (AltarMenu) altar.createMenu(1, player.getInventory(), player);
        return new MenuFixture(altar, player, menu);
    }

    private static ItemStack enchantedBook(GameTestHelper helper) {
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
        book.set(DataComponents.CUSTOM_NAME, Component.literal("Keepsake"));
        return book;
    }

    private record MenuFixture(AltarBlockEntity altar, Player player, AltarMenu menu) {}
}
