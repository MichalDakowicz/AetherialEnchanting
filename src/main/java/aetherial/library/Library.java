package aetherial.library;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Section 4's library: enchantments held as <b>data</b>, not as stacks of books.
 *
 * <p>That is the whole of section 4's decision and the reason this is a class rather than a container. A
 * library holding a thousand enchantments is a list that can be searched and sorted; a chest holding a thousand
 * enchanted books is a thousand item stacks nobody can find anything in. <b>A book is the transport format, not
 * the storage format</b> — minted on demand when a player wants to carry one out or hand it to someone, which
 * is why nothing here deals in items at all.
 *
 * <p><b>Counted, not slotted.</b> Two identical Sharpness V are one row reading "×2", not two entries. That is
 * what makes this a system rather than an inventory, and it is also what makes capacity mean what section 14
 * says it means — shelves hold a number of <i>books</i>, so {@link #size} counts books and not kinds.
 *
 * <p><b>Capacity is not stored here, and that is deliberate.</b> It is derived from the room — shelf count
 * times books per shelf, through {@code StructureCurve.capacity} — and a room changes whenever a player places
 * or breaks a shelf. Holding a copy would be holding a cache of something already saved, which is the mistake
 * {@code AltarBlockEntity} refuses to make with the survey for the same reason. So {@link #add} is told the
 * capacity at the moment it is asked, and nothing else here needs to know it.
 *
 * <p><b>Breaking shelves never destroys anything.</b> A library over its capacity is a legal state: it keeps
 * everything it holds and simply refuses to take more until it is under again. The alternative — dropping or
 * deleting the overflow — would break the mod's own rule that enchantment substance is conserved unless someone
 * decides otherwise and pays for it (section 6), and "your library shrank and some books are gone" is the
 * outcome section 14 says nobody would accept.
 *
 * <p>Immutable, like {@code Integrity} and {@code Essence}: every change hands back a new library, so a caller
 * that fails to store the result has changed nothing rather than half of something. Deliberately free of
 * {@code net.minecraft} and {@code com.mojang.serialization} imports, per the workspace rule — the codecs
 * belong beside whatever ends up persisting this.
 */
public final class Library {
    /** A library with nothing in it. What a freshly built altar has. */
    public static final Library EMPTY = new Library(Collections.emptyNavigableMap());

    /**
     * How many books one Aetherial Shelf holds — <b>still-open 13, provisional, and this is its one home.</b>
     *
     * <p>Chosen to be legible rather than tuned, because section 14's whole argument for linear storage is that
     * <i>a player must be able to count shelves and know their capacity, exactly as they can with chests</i>. A
     * round power of two multiplies in the head; 17 would satisfy the arithmetic and defeat the reason for it.
     */
    public static final int BOOKS_PER_SHELF = 16;

    /**
     * Kind to how many of it. Sorted by {@link LibraryEntry}'s own order, so iteration is stable and a surface
     * never has to sort — two libraries holding the same things always read the same way round.
     */
    private final Map<LibraryEntry, Integer> counts;

    private Library(Map<LibraryEntry, Integer> counts) {
        this.counts = counts;
    }

    /**
     * Rebuilds a library from stored tallies — the load half of persistence.
     *
     * <p><b>A row with a count of zero or less is dropped rather than thrown on</b>, and that is the one place
     * this class is deliberately lenient. Everything else here rejects nonsense because it is constructed by
     * the mod; these tallies come off disk and can have been edited by hand or written by an older rule. The
     * alternative is that one malformed row fails the whole decode and an altar loads with an <i>empty</i>
     * library — which would destroy everything a player had filed, to protect them from one bad entry. Section
     * 6's conservation rule makes that trade obvious in one direction.
     */
    public static Library of(Map<LibraryEntry, Integer> tallies) {
        TreeMap<LibraryEntry, Integer> kept = new TreeMap<>();
        tallies.forEach((entry, count) -> {
            if (entry != null && count != null && count > 0) {
                kept.merge(entry, count, Integer::sum);
            }
        });
        return kept.isEmpty() ? EMPTY : new Library(Collections.unmodifiableNavigableMap(kept));
    }

    /** How many books are held in total. The number capacity is measured against. */
    public int size() {
        int total = 0;
        for (int count : this.counts.values()) {
            total += count;
        }
        return total;
    }

    /** How many different kinds are held. What a surface counts rows with. */
    public int distinct() {
        return this.counts.size();
    }

    public boolean isEmpty() {
        return this.counts.isEmpty();
    }

    /** How many of one kind are held. Zero for a kind that is absent. */
    public int count(LibraryEntry entry) {
        return this.counts.getOrDefault(entry, 0);
    }

    public boolean contains(LibraryEntry entry) {
        return this.count(entry) > 0;
    }

    /**
     * Whether this library is holding more than the room can currently support.
     *
     * <p>True only after shelves have been taken away; nothing here can produce it, because {@link #add}
     * refuses at the boundary. A surface should say so plainly rather than hide it — a player who broke a wall
     * of shelves and then cannot file anything needs to be told which of the two facts is stopping them.
     */
    public boolean isOverCapacity(int capacity) {
        return this.size() > capacity;
    }

    /**
     * Files one more of {@code entry}, or refuses because the room is full.
     *
     * <p>Empty means <b>nothing was stored</b> and the caller still owns whatever it was about to put in. This
     * refuses rather than clamping for the same reason {@code Essence.spend} does: there is no such thing as
     * storing half a book, and a caller that ignored a partial result would consume the player's item and file
     * nothing. A capacity of zero — a room with no shelves at all — therefore refuses everything, which is what
     * section 14's roster means by the shelf unlocking the library.
     */
    public Optional<Library> add(LibraryEntry entry, int capacity) {
        if (this.size() >= capacity) {
            return Optional.empty();
        }
        TreeMap<LibraryEntry, Integer> next = new TreeMap<>(this.counts);
        next.merge(entry, 1, Integer::sum);
        return Optional.of(new Library(Collections.unmodifiableNavigableMap(next)));
    }

    /**
     * Takes one of {@code entry} out, or refuses because there is none.
     *
     * <p>Empty means <b>nothing was removed</b>, so a caller that mints a book on the strength of this cannot
     * mint one the library never held. The last of a kind removes the row entirely rather than leaving a zero
     * behind, which is what keeps {@link #distinct} and the surface's row count honest.
     */
    public Optional<Library> remove(LibraryEntry entry) {
        int held = this.count(entry);
        if (held <= 0) {
            return Optional.empty();
        }
        TreeMap<LibraryEntry, Integer> next = new TreeMap<>(this.counts);
        if (held == 1) {
            next.remove(entry);
        } else {
            next.put(entry, held - 1);
        }
        return Optional.of(new Library(Collections.unmodifiableNavigableMap(next)));
    }

    /** Every kind held, in the order a surface should show them. Never null, possibly empty. */
    public List<LibraryEntry> entries() {
        return List.copyOf(this.counts.keySet());
    }

    /**
     * Every kind whose id answers {@code query}, in the same order.
     *
     * <p>A blank query matches everything, so a surface's empty search box needs no special case. What this
     * cannot match is the translated display name — see {@link LibraryEntry#matches} for why that half belongs
     * to the screen rather than here.
     */
    public List<LibraryEntry> matching(String query) {
        return this.counts.keySet().stream().filter(entry -> entry.matches(query)).toList();
    }

    /** Every kind held, with how many of each. For a surface that draws a count beside each row. */
    public Map<LibraryEntry, Integer> tallies() {
        return this.counts;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Library library && this.counts.equals(library.counts);
    }

    @Override
    public int hashCode() {
        return this.counts.hashCode();
    }

    @Override
    public String toString() {
        return "Library" + this.counts;
    }
}
