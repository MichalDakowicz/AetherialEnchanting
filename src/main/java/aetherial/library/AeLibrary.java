package aetherial.library;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * The library where it meets the game: its codec, and the translation between an enchantment and a
 * {@link LibraryEntry}.
 *
 * <p>The same split {@code AeIntegrity} has over {@code Integrity} and {@code AeEssence} over {@code Essence} —
 * the arithmetic is game-free so it unit-tests instantly, and exactly one class knows how it is stored and how
 * it names things. {@link Library} cannot hold the codec itself: the unit tests run without
 * {@code com.mojang.serialization} on the classpath, so a codec field there would make the whole structure
 * untestable.
 *
 * <p><b>The library belongs to the altar, not to the player</b> (settled 2026-09-21). Your library room is a
 * place you go to; its capacity comes from its own shelves, and what is filed there stays there. That is the
 * opposite of essence, which follows the person — and the two are deliberately different, because capacity is a
 * fact about a room in a way a bank balance is not. See {@code AltarBlockEntity} for the home itself.
 */
public final class AeLibrary {
    /**
     * One stored row on disk: which enchantment, at what level, and how many.
     *
     * <p>Flat rather than a nested entry object, because NBT read in a debugger is easier to follow three
     * fields at a time than two levels deep, and nothing outside this class ever sees the shape.
     */
    private record Row(Identifier enchantment, int level, int count) {}

    /**
     * {@code Identifier} rather than a plain string for the enchantment, so a corrupt id is rejected at load
     * with a reported problem instead of becoming an entry that can never resolve to an enchantment.
     *
     * <p><b>{@code level} and {@code count} are plain ints rather than positive ones</b>, which looks like a
     * missed validation and is not. A strict codec fails the whole list on one bad row, and a failed decode
     * means the altar loads an <i>empty</i> library — the worst outcome available for a store whose contents
     * cannot be recovered. {@link #fromRows} drops the bad row and keeps the rest; {@link Library#of} carries
     * the same argument for the same reason.
     */
    private static final Codec<Row> ROW_CODEC = RecordCodecBuilder.create(
        i -> i.group(
                Identifier.CODEC.fieldOf("enchantment").forGetter(Row::enchantment),
                Codec.INT.fieldOf("level").forGetter(Row::level),
                Codec.INT.fieldOf("count").forGetter(Row::count)
            )
            .apply(i, Row::new)
    );

    /**
     * The library as a list of rows.
     *
     * <p>A list rather than a map keyed by the entry, because the key is compound — an enchantment <i>and</i> a
     * level — and a codec that flattened the two into one map key would be inventing a string format somebody
     * then has to parse back. A list also makes the stored order irrelevant, which it is: {@link Library} sorts
     * its own contents on the way in.
     */
    public static final Codec<Library> CODEC = ROW_CODEC.listOf().xmap(
        AeLibrary::fromRows,
        AeLibrary::toRows
    );

    private AeLibrary() {}

    /** What the library should hold for this enchantment at this level. */
    public static LibraryEntry entryOf(Holder<Enchantment> enchantment, int level) {
        Identifier id = enchantment.unwrapKey()
            // identifier(), not location() -- one of 26.2's renames, the same one AeCeilings already carries.
            .orElseThrow(() -> new IllegalArgumentException("an unregistered enchantment cannot be filed"))
            .identifier();
        return new LibraryEntry(id.toString(), level);
    }

    /**
     * The enchantment a stored row refers to, or empty when nothing by that id is registered any more.
     *
     * <p>Empty is an ordinary outcome rather than an error: a datapack was removed, or a mod that added the
     * enchantment was uninstalled, and the row outlived it. Nothing is deleted on that account — see
     * {@link #displayName} for how such a row is still shown.
     */
    public static Optional<Holder.Reference<Enchantment>> resolve(RegistryAccess access, LibraryEntry entry) {
        Identifier id = Identifier.tryParse(entry.enchantmentId());
        if (id == null) {
            return Optional.empty();
        }
        return access.lookup(Registries.ENCHANTMENT).flatMap(registry -> registry.get(id));
    }

    /**
     * The name a surface shows for a stored row, with its level.
     *
     * <p>Built with vanilla's own {@code Enchantment.getFullname}, which is deliberate twice over: a stored row
     * then reads exactly as the same enchantment does on an item's tooltip, and it picks up <b>this mod's tint
     * mixin for free</b> — so an over-cap level in the library is coloured by the same rule that colours it on
     * the item, with no second implementation to drift.
     *
     * <p><b>Falls back to the raw id</b> for a row whose enchantment is no longer registered. A library that
     * hid such a row would look to the player as though it had eaten something, and the id is at least enough
     * to tell them which datapack to put back.
     */
    public static Component displayName(RegistryAccess access, LibraryEntry entry) {
        return resolve(access, entry)
            .<Component>map(enchantment -> Enchantment.getFullname(enchantment, entry.level()))
            .orElseGet(() -> Component.literal(entry.enchantmentId() + " " + entry.level()));
    }

    private static Library fromRows(List<Row> rows) {
        Map<LibraryEntry, Integer> tallies = new LinkedHashMap<>();
        for (Row row : rows) {
            // A level below one cannot build a LibraryEntry at all, so it is skipped rather than allowed to
            // throw out of a decode. Same argument as the count: one bad row must not cost the whole library.
            if (row.level() < 1 || row.count() < 1) {
                continue;
            }
            tallies.merge(new LibraryEntry(row.enchantment().toString(), row.level()), row.count(), Integer::sum);
        }
        return Library.of(tallies);
    }

    private static List<Row> toRows(Library library) {
        return library.tallies().entrySet().stream()
            .map(tally -> {
                Identifier id = Identifier.tryParse(tally.getKey().enchantmentId());
                // Unreachable for anything entryOf built, since that came from a registry key. A skip rather
                // than a throw because saving is not the moment to discover a bad row -- throwing here would
                // fail the whole chunk save, not just this altar.
                return id == null ? null : new Row(id, tally.getKey().level(), tally.getValue());
            })
            .filter(row -> row != null)
            .toList();
    }
}
