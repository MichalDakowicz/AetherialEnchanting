package aetherial.block;

import java.util.Optional;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import aetherial.library.AeLibrary;
import aetherial.library.Library;
import aetherial.library.LibraryEntry;
import aetherial.registry.AeBlockEntities;

/**
 * What one shelf holds.
 *
 * <p>This is where section 4's library lives (settled 2026-09-21). <b>The books are in the shelves, not in the
 * altar</b>, which is the whole reason breaking an altar does nothing to them — and it makes section 14's
 * linear-capacity rule a description rather than a formula: a room holds what its shelves hold, so counting
 * shelves and knowing your capacity is simply true.
 *
 * <p>An earlier version of this put the library on {@code AltarBlockEntity}. That was wrong in a way worth
 * recording, because it read as reasonable: the altar already had the survey, so it looked like the natural
 * home. But it made the shelf a counter rather than a container, and it left every filed book hostage to one
 * block a player might mine by accident.
 *
 * <p><b>Capacity is {@link Library#BOOKS_PER_SHELF} and is enforced here</b>, not by the altar. The altar
 * distributes what it files across the room's shelves; each shelf refuses when it is full, which is what keeps
 * the room's total honest without anyone having to add the shelves up and compare.
 *
 * <p><b>Not a ticker and never will be</b>, the same standing rule the altar carries. A shelf answers when
 * asked.
 */
public class ShelfBlockEntity extends BlockEntity {
    /** The NBT key the books are stored under. Named for the concept, not the class. */
    private static final String LIBRARY_KEY = "library";

    /**
     * What this shelf holds.
     *
     * <p><b>Not {@code final}</b>, because {@link Library} is immutable and every change hands back a new one.
     * A mutable container would make a half-applied change possible, and this is state that cannot be
     * reconstructed from anything else in the world.
     */
    private Library library = Library.EMPTY;

    public ShelfBlockEntity(BlockPos pos, BlockState state) {
        super(AeBlockEntities.SHELF.get(), pos, state);
    }

    /** What this shelf holds. Never null; a freshly placed shelf holds {@link Library#EMPTY}. */
    public Library library() {
        return this.library;
    }

    /** How many books are on this shelf, and how many more it would take. */
    public int room() {
        return Math.max(0, Library.BOOKS_PER_SHELF - this.library.size());
    }

    public boolean isFull() {
        return this.room() <= 0;
    }

    /**
     * Files one book onto this shelf, or refuses because it is full.
     *
     * <p>Refuses rather than clamping, and the caller must check: there is no storing half a book, and a caller
     * that ignored a failure would consume the player's item and file nothing. {@link Library#add} carries the
     * same argument one layer down.
     *
     * @return whether it went on. False means <b>nothing was stored</b> and the caller still owns the book.
     */
    public boolean file(LibraryEntry entry) {
        Optional<Library> filed = this.library.add(entry, Library.BOOKS_PER_SHELF);
        filed.ifPresent(this::setLibrary);
        return filed.isPresent();
    }

    /**
     * Takes one book off this shelf, or refuses because it has none of that kind.
     *
     * @return whether it came off. False means <b>nothing was removed</b>, so a caller that mints a book on the
     *         strength of this cannot mint one the shelf never held.
     */
    public boolean take(LibraryEntry entry) {
        Optional<Library> taken = this.library.remove(entry);
        taken.ifPresent(this::setLibrary);
        return taken.isPresent();
    }

    /**
     * Replaces what this shelf holds, and marks the block entity dirty so the change reaches disk.
     *
     * <p><b>{@code setChanged} is the whole reason this is a method rather than a field.</b> A caller that
     * assigned the field directly would produce a shelf that is correct in memory and empty after a restart,
     * which would look like shelves eating books at random — because whether it happened would depend on when
     * the chunk last saved for other reasons.
     */
    public void setLibrary(Library library) {
        this.library = library;
        this.setChanged();
    }

    /**
     * <b>26.2 note:</b> these are codec-oriented — {@code ValueOutput.store} and {@code ValueInput.read} rather
     * than raw {@code CompoundTag} puts and gets.
     *
     * <p>Nothing is written for an empty shelf, so the wall of shelves a player builds and never files anything
     * into carries no NBT at all. That matters more here than it did on the altar: shelves are the block there
     * are dozens of.
     */
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!this.library.isEmpty()) {
            output.store(LIBRARY_KEY, AeLibrary.CODEC, this.library);
        }
    }

    /**
     * Reads the books back, falling back to empty only when there is genuinely nothing stored.
     *
     * <p>A decode that fails reports its problem through the {@code ValueInput}'s reporter and arrives here as
     * an empty {@link Optional}, which is indistinguishable from "this shelf has never held anything" — and
     * that is exactly why {@link AeLibrary}'s codec is lenient about individual rows rather than strict. The
     * strictness would be paid for in whole shelves.
     */
    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.library = input.read(LIBRARY_KEY, AeLibrary.CODEC).orElse(Library.EMPTY);
    }
}
