package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.inventory.ContainerLevelAccess;

import aetherial.block.AltarBlockEntity;
import aetherial.block.BookStorageBlockEntity;
import aetherial.block.ShelfBlockEntity;
import aetherial.menu.ShelfMenu;
import aetherial.registry.AeBlocks;

/** Falsifies the direct shelf's connection gate, slot filter and all-or-nothing book split. */
public final class ShelfMenuTests {
    private static final BlockPos ALTAR = new BlockPos(1, 1, 1);
    private static final BlockPos SHELF = new BlockPos(1, 1, 3);
    private static final BlockPos OTHER_SHELF = new BlockPos(0, 1, 3);
    private static final BlockPos BOOK_STORAGE = new BlockPos(1, 1, 4);

    private ShelfMenuTests() {}

    public static void register(net.neoforged.neoforge.event.RegisterGameTestsEvent event) {
        AeGameTest.register(event, "shelf_menu_refuses_unconnected_provider", ShelfMenuTests::refusesUnconnected);
        AeGameTest.register(event, "shelf_menu_filters_and_splits_to_this_shelf",
            ShelfMenuTests::filtersAndSplitsToThisShelf);
        AeGameTest.register(event, "shelf_menu_refusal_keeps_book_and_blanks",
            ShelfMenuTests::refusalKeepsBookAndBlanks);
        AeGameTest.register(event, "shelf_menu_full_shelf_keeps_book_and_blanks",
            ShelfMenuTests::fullShelfKeepsBookAndBlanks);
    }

    /** A placed but disconnected shelf has no altar link and cannot construct a menu provider result. */
    private static void refusesUnconnected(GameTestHelper helper) {
        helper.setBlock(SHELF, AeBlocks.SHELF.get());
        ShelfBlockEntity shelf = helper.getBlockEntity(SHELF, ShelfBlockEntity.class);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        if (shelf.connectedAltar(helper.getLevel()).isPresent()
                || shelf.createMenu(1, player.getInventory(), player) != null) {
            helper.fail(Component.literal("a placed shelf without a connected altar opened a menu"));
        }
        helper.succeed();
    }

    /** The screen exposes real filtered slots; a funded multi-book goes only into the shelf it was opened on. */
    private static void filtersAndSplitsToThisShelf(GameTestHelper helper) {
        ShelfFixture fixture = fixture(helper, 3);
        ItemStack multi = multiEnchantmentBook(helper);
        ItemStack single = singleBook(helper, Enchantments.SHARPNESS, 3);
        if (fixture.menu().slots.get(0).mayPlace(multi)
                || fixture.menu().slots.get(0).mayPlace(new ItemStack(Items.BOOK))
                || !fixture.menu().slots.get(0).mayPlace(single)) {
            helper.fail(Component.literal("the shelf menu advertised a nonphysical book slot"));
        }

        ShelfBlockEntity otherShelf = helper.getBlockEntity(OTHER_SHELF, ShelfBlockEntity.class);
        otherShelf.file(singleBook(helper, Enchantments.FORTUNE, 1));
        ItemStack original = multi.copy();
        fixture.player().getInventory().setItem(9, multi);
        fixture.menu().clicked(ShelfMenu.PLAYER_INVENTORY_START, 0, ContainerInput.QUICK_MOVE, fixture.player());

        ShelfBlockEntity target = fixture.shelf();
        if (!fixture.player().getInventory().getItem(9).isEmpty()) {
            helper.fail(Component.literal("a successful split left its source book behind"));
        }
        if (physicalBooks(target) != 2 || target.library().size() != 2) {
            helper.fail(Component.literal("a two-enchantment book did not create two target-shelf entries"));
        }
        for (int slot = 0; slot < target.getContainerSize(); slot++) {
            ItemStack split = target.getItem(slot);
            if (split.isEmpty()) continue;
            if (!original.get(DataComponents.CUSTOM_NAME).equals(split.get(DataComponents.CUSTOM_NAME))
                    || split.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY).size() != 1) {
                helper.fail(Component.literal("the split lost a component or retained multiple enchantments"));
            }
        }
        if (fixture.storage().count() != 2) {
            helper.fail(Component.literal("one extra enchantment did not consume exactly one blank book"));
        }
        if (otherShelf.library().count(new aetherial.library.LibraryEntry("minecraft:fortune", 1)) != 1) {
            helper.fail(Component.literal("the unrelated shelf changed during the target filing"));
        }
        if (fixture.altar().library(helper.getLevel()).size() < 3) {
            helper.fail(Component.literal("the altar projection did not include books from both physical shelves"));
        }
        helper.succeed();
    }

    /** Missing blank stock refuses QUICK_MOVE without changing either side or retrying forever. */
    private static void refusalKeepsBookAndBlanks(GameTestHelper helper) {
        ShelfFixture fixture = fixture(helper, 0);
        ItemStack original = multiEnchantmentBook(helper);
        ItemStack expected = original.copy();
        fixture.player().getInventory().setItem(9, original);

        fixture.menu().clicked(ShelfMenu.PLAYER_INVENTORY_START, 0, ContainerInput.QUICK_MOVE, fixture.player());

        if (!ItemStack.isSameItemSameComponents(expected, fixture.player().getInventory().getItem(9))) {
            helper.fail(Component.literal("a no-stock refusal changed or lost the source book"));
        }
        if (physicalBooks(fixture.shelf()) != 0 || fixture.storage().count() != 0) {
            helper.fail(Component.literal("a no-stock refusal partially filed or consumed blank books"));
        }
        helper.succeed();
    }

    /** One free slot cannot receive half of a two-book split, even though the altar has blanks to pay. */
    private static void fullShelfKeepsBookAndBlanks(GameTestHelper helper) {
        ShelfFixture fixture = fixture(helper, 4);
        for (int copy = 0; copy < 15; copy++) {
            if (!fixture.shelf().file(singleBook(helper, Enchantments.SHARPNESS, 3))) {
                helper.fail(Component.literal("the full-shelf fixture could not fill its first fifteen slots"));
            }
        }
        ItemStack original = multiEnchantmentBook(helper);
        ItemStack expected = original.copy();
        fixture.player().getInventory().setItem(9, original);

        fixture.menu().clicked(ShelfMenu.PLAYER_INVENTORY_START, 0, ContainerInput.QUICK_MOVE, fixture.player());

        if (!ItemStack.isSameItemSameComponents(expected, fixture.player().getInventory().getItem(9))) {
            helper.fail(Component.literal("a split that could not fit changed or lost its source book"));
        }
        if (physicalBooks(fixture.shelf()) != 15 || fixture.storage().count() != 4) {
            helper.fail(Component.literal("a full-shelf refusal partially filed or consumed blank books"));
        }
        helper.succeed();
    }

    private static ShelfFixture fixture(GameTestHelper helper, int blanks) {
        helper.setBlock(ALTAR, AeBlocks.ALTAR.get());
        helper.setBlock(SHELF, AeBlocks.SHELF.get());
        helper.setBlock(OTHER_SHELF, AeBlocks.SHELF.get());
        helper.setBlock(BOOK_STORAGE, AeBlocks.BOOK_STORAGE.get());
        AltarBlockEntity altar = helper.getBlockEntity(ALTAR, AltarBlockEntity.class);
        ShelfBlockEntity shelf = helper.getBlockEntity(SHELF, ShelfBlockEntity.class);
        BookStorageBlockEntity storage = helper.getBlockEntity(BOOK_STORAGE, BookStorageBlockEntity.class);
        if (!altar.connectsShelf(helper.getLevel(), helper.absolutePos(SHELF))) {
            helper.fail(Component.literal("the placed shelf was not a component of its fixture altar"));
        }
        storage.insert(new ItemStack(Items.BOOK, blanks));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ShelfMenu menu = new ShelfMenu(0, player.getInventory(), shelf, helper.absolutePos(ALTAR),
            ContainerLevelAccess.create(helper.getLevel(), helper.absolutePos(SHELF)));
        return new ShelfFixture(altar, shelf, storage, player, menu);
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
        book.set(DataComponents.CUSTOM_NAME, Component.literal("Shelf keepsake"));
        return book;
    }

    private static ItemStack singleBook(GameTestHelper helper,
                                       net.minecraft.resources.ResourceKey<Enchantment> key, int level) {
        Holder<Enchantment> enchantment = helper.getLevel().registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
        return EnchantmentHelper.createBook(new EnchantmentInstance(enchantment, level));
    }

    private static int physicalBooks(ShelfBlockEntity shelf) {
        int count = 0;
        for (int slot = 0; slot < shelf.getContainerSize(); slot++) {
            count += shelf.getItem(slot).getCount();
        }
        return count;
    }

    private record ShelfFixture(AltarBlockEntity altar, ShelfBlockEntity shelf, BookStorageBlockEntity storage,
                                Player player, ShelfMenu menu) {}
}
