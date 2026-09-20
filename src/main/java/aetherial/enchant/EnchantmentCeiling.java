package aetherial.enchant;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.ExtraCodecs;

/**
 * How far past its vanilla cap one enchantment may be pushed, as a datapack entry.
 *
 * <p><b>The entry is keyed by the enchantment's own id.</b> The ceiling for {@code minecraft:sharpness} lives
 * at {@code data/minecraft/aetherial/enchantment_ceiling/sharpness.json}, and the file holds nothing but the
 * number. The alternative — a flat list of {@code {"enchantment": ..., "ceiling": ...}} records — was rejected
 * because it allows two entries to disagree about one enchantment, with no defined winner, and because it
 * turns every lookup into a scan of the whole registry. Keying by id makes a second opinion unrepresentable
 * and the lookup a map hit. The cost accepted is that the file's subject is its filename rather than a field
 * inside it, which is ordinary for datapack registries.
 *
 * <p>Another mod's enchantment is extended the same way, under its own namespace, with no coordination needed.
 *
 * <p><b>This record was expected to grow, and the first thing that was going to grow into it did not.</b> An
 * earlier note here said section 9's per-enchantment "does this backlash at base level, or only over cap"
 * field belonged here as an optional field. It does not, and {@link EnchantmentBacklash} is a registry of its
 * own instead. The reason is {@link AeCeilings#declaredFor}: this registry treats <i>an entry exists</i> as a
 * fact in itself, so a field hung off it cannot be declared without also declaring a ceiling, and an
 * enchantment that is dangerous at level one but has no over-cap levels would have to file a decoy number
 * that then reads as a real answer. Section 9's per-enchantment <em>source</em> is still expected here, and
 * the test to apply to the next candidate is that one: does declaring it also force a ceiling to be declared.
 */
public record EnchantmentCeiling(int ceiling) {
    /**
     * Also serves as the network codec. The registry is synced because the tooltip needs the ceiling on the
     * client to colour a numeral by its depth past the cap, and a client that guessed would disagree with the
     * server about how dangerous an item is.
     */
    public static final Codec<EnchantmentCeiling> CODEC = RecordCodecBuilder.create(
        i -> i.group(
                ExtraCodecs.intRange(1, OverCap.ABSOLUTE_MAX).fieldOf("ceiling").forGetter(EnchantmentCeiling::ceiling)
            )
            .apply(i, EnchantmentCeiling::new)
    );
}
