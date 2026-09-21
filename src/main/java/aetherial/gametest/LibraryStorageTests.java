package aetherial.gametest;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.block.ShelfBlockEntity;
import aetherial.library.AeLibrary;
import aetherial.library.Library;
import aetherial.library.LibraryEntry;
import aetherial.registry.AeBlocks;

/**
 * Does what a player filed survive the trip to disk and back?
 *
 * <p>The library's arithmetic is unit-tested and needs no world. What needs one is the codec, because a
 * {@code ValueOutput} wants a registry access — and because the failure here is the worst one this mod can
 * produce: <b>a shelf that loads with an empty library</b>. Nothing else in the world records what was filed,
 * so a decode that quietly returns nothing is not a display bug, it is the contents gone.
 *
 * <p>The third case is the one that holds a design decision in place rather than a mechanism. {@link AeLibrary}'s
 * codec is deliberately lenient row by row — plain {@code Codec.INT} where {@code POSITIVE_INT} would read as
 * more careful — because a strict codec fails the <i>whole list</i> on one bad entry, and a failed decode
 * reaches the block entity as an empty {@link Optional}, indistinguishable from a shelf that never held
 * anything. Section 6's conservation rule makes that trade obvious in one direction.
 *
 * <p>Driven through the same {@code ValueOutput} and {@code ValueInput} the block entity is handed, rather than
 * by breaking and replacing a real shelf: a gametest cannot force a chunk to round-trip through disk.
 */
public final class LibraryStorageTests {
    /** The key {@code ShelfBlockEntity} stores under. Duplicated here on purpose — see {@link #roundTrip}. */
    private static final String KEY = "library";

    private static final LibraryEntry SHARPNESS_VII = new LibraryEntry("minecraft:sharpness", 7);
    private static final LibraryEntry SIPHON_II = new LibraryEntry("aetherial:siphon", 2);

    /** Bigger than anything filed below, so a case about storage is never decided by capacity. */
    private static final int AMPLE = 100;

    private LibraryStorageTests() {}

    /** Files every case. Called from {@link RegisterGameTestsEvent}. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "library_survives_a_save_and_load", LibraryStorageTests::roundTrips);
        AeGameTest.register(event, "library_empty_survives_a_save_and_load", LibraryStorageTests::emptyRoundTrips);
        AeGameTest.register(event, "library_keeps_good_rows_beside_a_bad_one", LibraryStorageTests::dropsOnlyBadRows);
    }

    /** Kinds, levels and counts all come back. */
    private static void roundTrips(GameTestHelper helper) {
        Library sent = stock(Library.EMPTY, SHARPNESS_VII, SHARPNESS_VII,
            new LibraryEntry("minecraft:sharpness", 4), SIPHON_II);

        Library received = roundTrip(helper, sent);

        if (!sent.equals(received)) {
            helper.fail(Component.literal("a library of " + sent.size() + " came back as " + received));
        }
        // Asserted separately from equals, because a count collapsed to one is the failure a player would
        // actually experience -- two Sharpness VII becoming one -- and an equals failure would not name it.
        if (received.count(SHARPNESS_VII) != 2) {
            helper.fail(Component.literal("two of a kind came back as " + received.count(SHARPNESS_VII)));
        }
        helper.succeed();
    }

    /**
     * The common case, and the one an encoder is most likely to get wrong.
     *
     * <p>A shelf nobody has filed anything into writes no key at all, so the read has to turn "nothing stored"
     * into an empty library rather than into a crash on a freshly placed block, which is most of the shelves a
     * player ever builds.
     */
    private static void emptyRoundTrips(GameTestHelper helper) {
        Library received = roundTrip(helper, Library.EMPTY);

        if (!received.isEmpty()) {
            helper.fail(Component.literal("an empty library came back holding " + received.size()));
        }
        helper.succeed();
    }

    /** One malformed row costs that row and nothing else. */
    private static void dropsOnlyBadRows(GameTestHelper helper) {
        Library sent = stock(Library.EMPTY, SHARPNESS_VII, SIPHON_II);

        // Which entry lands in row 0 is not obvious and must not be guessed: Library keeps its contents sorted,
        // and "aetherial:siphon" sorts before "minecraft:sharpness". An earlier version of this test assumed
        // insertion order, corrupted siphon and then asserted siphon had survived -- so it failed for exactly
        // the right reason and proved nothing about leniency. Both rows are derived from the library itself.
        LibraryEntry corruptedEntry = sent.entries().get(0);
        LibraryEntry survivingEntry = sent.entries().get(1);

        // A count of zero, which is what a hand-edited save or an older rule leaves behind. Written into one
        // row only, so the other is the evidence that leniency is row-shaped rather than list-shaped.
        CompoundTag corrupted = write(helper, sent).copy();
        corrupted.getList(KEY)
            .flatMap(rows -> rows.getCompound(0))
            .ifPresentOrElse(row -> row.putInt("count", 0),
                () -> helper.fail(Component.literal("nothing was stored, so there was no row to corrupt")));

        Library received = read(helper, corrupted);

        if (received.isEmpty()) {
            helper.fail(Component.literal("one bad row emptied the whole library"));
        }
        if (received.count(survivingEntry) != 1) {
            helper.fail(Component.literal("a bad row cost a good one -- " + survivingEntry
                + " came back as " + received.count(survivingEntry)));
        }
        if (received.count(corruptedEntry) != 0) {
            helper.fail(Component.literal("the corrupted row survived as "
                + received.count(corruptedEntry)));
        }
        helper.succeed();
    }

    private static Library stock(Library library, LibraryEntry... entries) {
        Library stocked = library;
        for (LibraryEntry entry : entries) {
            stocked = stocked.add(entry, AMPLE).orElseThrow();
        }
        return stocked;
    }

    /**
     * Writes a library <b>through a real block entity</b>, so the shelf's own {@code saveAdditional} is what
     * produces the tag.
     *
     * <p>An earlier version of this file drove {@link AeLibrary#CODEC} directly. It passed, and it was worth
     * very little: deleting the block entity's {@code loadAdditional} entirely left every case green, because
     * nothing here ever went through it. {@code saveCustomOnly} and {@code loadCustomOnly} are the public,
     * {@code final} pair that routes through the protected overrides, which is what makes the wiring testable
     * without widening the block entity's own API for a test.
     *
     * <p>The NBT key is repeated here rather than taken from the block entity, which is the usual trade for a
     * storage test: a constant shared with the thing under test makes a renamed key pass silently, and a renamed
     * key is exactly the change that loses every library in an existing world.
     */
    private static CompoundTag write(GameTestHelper helper, Library library) {
        ShelfBlockEntity shelf = shelf(helper);
        shelf.setLibrary(library);
        return shelf.saveCustomOnly(helper.getLevel().registryAccess());
    }

    /** Reads a tag back through a freshly built shelf, exactly as chunk load does. */
    private static Library read(GameTestHelper helper, CompoundTag tag) {
        ValueInput input =
            TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag);
        ShelfBlockEntity shelf = shelf(helper);
        shelf.loadCustomOnly(input);
        return shelf.library();
    }

    /** A shelf with no level behind it, which is all these cases need — nothing scans a room. */
    private static ShelfBlockEntity shelf(GameTestHelper helper) {
        return new ShelfBlockEntity(helper.absolutePos(BlockPos.ZERO), AeBlocks.SHELF.get().defaultBlockState());
    }

    private static Library roundTrip(GameTestHelper helper, Library library) {
        return read(helper, write(helper, library));
    }
}
