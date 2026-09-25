package aetherial.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.block.AltarBlockEntity;
import aetherial.block.ShelfBlockEntity;
import aetherial.library.Library;
import aetherial.library.LibraryEntry;
import aetherial.registry.AeBlocks;

/**
 * Does the altar see one library across the shelves of a real room?
 *
 * <p>This is the half that {@code LibraryStorageTests} cannot cover. That suite proves one shelf keeps what it
 * was given across a save; these place actual blocks and ask the questions that only exist because <b>the books
 * are in the shelves and the altar is the aggregate room-wide surface</b> (settled 2026-09-21): does filing reach a shelf, does
 * the altar add the shelves up, does a room with no shelves refuse, and is what a shelf holds tied to that
 * shelf rather than to the room.
 *
 * <p>The last of those is the one worth having. Section 4 wants the library to read as one searchable thing, so
 * every symptom of getting the distribution wrong looks the same from the altar — right total, wrong shelves —
 * and the player has to inspect the physical shelf itself to see the distribution.
 *
 * <p><b>Every assertion is against what this test filed, not against a total.</b> The gametest runner lays
 * structures inside one another's scan radius — the altar reaches eight blocks in every direction — so a room
 * here can genuinely see a neighbour's shelves. {@code ThornsBacklashTests} and {@code AltarSurveyTests} were
 * both bitten by that; here it would show up as a library holding things no case ever filed.
 */
public final class LibraryRoomTests {
    private static final LibraryEntry SHARPNESS_VII = new LibraryEntry("minecraft:sharpness", 7);
    private static final LibraryEntry SIPHON_II = new LibraryEntry("aetherial:siphon", 2);

    private LibraryRoomTests() {}

    /** Files every case. Called from {@link RegisterGameTestsEvent}. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "library_room_files_into_a_shelf", LibraryRoomTests::filesIntoAShelf);
        AeGameTest.register(event, "library_room_adds_its_shelves_up", LibraryRoomTests::addsShelvesUp);
        AeGameTest.register(event, "library_room_without_shelves_refuses", LibraryRoomTests::refusesWithoutShelves);
        AeGameTest.register(event, "library_room_book_stays_with_its_shelf", LibraryRoomTests::bookStaysWithShelf);
        AeGameTest.register(event, "library_room_breaking_shelf_drops_stored_books",
            LibraryRoomTests::breakingShelfDropsBooks);
    }

    /** A book filed at the altar ends up on a shelf, and the altar can see it again. */
    private static void filesIntoAShelf(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper, 1);

        if (!altar.file(helper.getLevel(), SHARPNESS_VII)) {
            helper.fail(Component.literal("a room with a shelf refused to file anything"));
        }
        if (altar.library(helper.getLevel()).count(SHARPNESS_VII) != 1) {
            helper.fail(Component.literal("filed one and the altar reads "
                + altar.library(helper.getLevel()).count(SHARPNESS_VII)));
        }
        helper.succeed();
    }

    /**
     * Two shelves read as one library.
     *
     * <p>Filed past one shelf's capacity, so the second shelf is the only place the overflow can have gone —
     * an altar that only ever looked at the first shelf would fail here and pass every case above.
     */
    private static void addsShelvesUp(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper, 2);

        int filed = Library.BOOKS_PER_SHELF + 3;
        for (int i = 0; i < filed; i++) {
            if (!altar.file(helper.getLevel(), SHARPNESS_VII)) {
                helper.fail(Component.literal("two shelves refused book " + (i + 1) + " of " + filed));
            }
        }

        if (altar.library(helper.getLevel()).count(SHARPNESS_VII) != filed) {
            helper.fail(Component.literal("filed " + filed + " across two shelves and the altar reads "
                + altar.library(helper.getLevel()).count(SHARPNESS_VII)));
        }
        if (altar.shelves(helper.getLevel()).size() != 2) {
            helper.fail(Component.literal("the room found " + altar.shelves(helper.getLevel()).size()
                + " shelves rather than 2"));
        }
        helper.succeed();
    }

    /** Section 14's shelf is what unlocks the library, so a room with none has to refuse outright. */
    private static void refusesWithoutShelves(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper, 0);

        if (altar.file(helper.getLevel(), SIPHON_II)) {
            helper.fail(Component.literal("a room with no shelves accepted a book"));
        }
        if (!altar.library(helper.getLevel()).isEmpty()) {
            helper.fail(Component.literal("a room with no shelves has a library of "
                + altar.library(helper.getLevel()).size()));
        }
        helper.succeed();
    }

    /**
     * What a shelf holds belongs to that shelf.
     *
     * <p>The altar presents one library, which is exactly what makes this worth asserting: a distribution bug
     * is invisible from the altar and only shows up when a player mines a shelf. Filing one book into a
     * two-shelf room must leave the other shelf empty, not half a book on each.
     */
    private static void bookStaysWithShelf(GameTestHelper helper) {
        AltarBlockEntity altar = room(helper, 2);
        altar.file(helper.getLevel(), SIPHON_II);

        long holding = altar.shelves(helper.getLevel()).stream()
            .filter(shelf -> shelf.library().count(SIPHON_II) > 0)
            .count();

        if (holding != 1) {
            helper.fail(Component.literal("one book is on " + holding + " shelves rather than exactly 1"));
        }
        helper.succeed();
    }

    /**
     * Mining storage must never silently delete the enchantments it held.
     *
     * <p><b>On the structure's own column</b>, relative x = z = 0: the drops are looked for with an entity query,
     * and that only sees force-loaded chunks — the gametest trap in {@code docs/API-NOTES-26.2.md}. At (2, 1, 1)
     * this failed now and then with the books really on the ground.
     */
    private static void breakingShelfDropsBooks(GameTestHelper helper) {
        BlockPos relative = new BlockPos(0, 1, 0);
        BlockPos absolute = helper.absolutePos(relative);
        helper.setBlock(relative, AeBlocks.SHELF.get());
        ShelfBlockEntity shelf = helper.getBlockEntity(relative, ShelfBlockEntity.class);
        LibraryEntry sharpnessThree = new LibraryEntry("minecraft:sharpness", 3);
        Holder<Enchantment> sharpness = helper.getLevel().registryAccess()
            .lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS);
        for (int copy = 0; copy < 2; copy++) {
            if (!shelf.file(EnchantmentHelper.createBook(new EnchantmentInstance(sharpness,
                    sharpnessThree.level())))) {
                helper.fail(Component.literal("the shelf refused the test book"));
            }
        }

        ServerLevel level = helper.getLevel();
        if (!level.destroyBlock(absolute, true)) {
            helper.fail(Component.literal("the shelf could not be broken by the world"));
        }

        List<ItemEntity> bookDrops = level.getEntitiesOfClass(ItemEntity.class,
            new AABB(absolute).inflate(1.0), entity -> entity.getItem().is(Items.ENCHANTED_BOOK));
        int copies = bookDrops.stream()
            .map(ItemEntity::getItem)
            .mapToInt(stack -> EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(sharpness) == 3
                ? stack.getCount() : 0)
            .sum();
        if (copies != 2) {
            helper.fail(Component.literal("breaking the shelf dropped " + copies
                + " Sharpness III books rather than 2"));
        }
        helper.succeed();
    }

    /**
     * Builds an altar with {@code shelves} shelves beside it and hands back its block entity.
     *
     * <p>Placed in a row on the same level, which is enough: the scan is a cube and capacity is never dimmed,
     * so where in the room a shelf sits cannot change any answer here. A test that arranged them artfully would
     * be testing the scan, which {@code AltarSurveyTests} already does.
     */
    private static AltarBlockEntity room(GameTestHelper helper, int shelves) {
        BlockPos altarPos = new BlockPos(1, 1, 1);
        helper.setBlock(altarPos, AeBlocks.ALTAR.get());

        for (int i = 0; i < shelves; i++) {
            helper.setBlock(altarPos.offset(2 + i, 0, 0), AeBlocks.SHELF.get());
        }

        // 26.2 takes the expected class: getBlockEntity(BlockPos, Class<T>), and throws rather than returning
        // null when it is not there. So there is nothing to null-check and nothing to fail() over.
        return helper.getBlockEntity(altarPos, AltarBlockEntity.class);
    }
}
