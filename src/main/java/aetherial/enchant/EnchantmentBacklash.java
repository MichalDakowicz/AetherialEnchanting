package aetherial.enchant;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * When one enchantment becomes capable of backlashing, as a datapack entry.
 *
 * <p>Keyed by enchantment id like the ceilings, the widenings and the pardons, so the declaration for
 * {@code aetherial:siphon} lives at {@code data/aetherial/aetherial/enchantment_backlash/siphon.json} and reads:
 *
 * <pre>{@code { "timing": "base" } }</pre>
 *
 * <p><b>A fourth registry rather than a field on {@link EnchantmentCeiling}, which is where an earlier note in
 * that class said it would go.</b> That note was written before the consequence was visible, and the
 * consequence decides it: the ceiling registry treats "an entry exists" as meaningful on its own — {@code
 * AeCeilings.declaredFor} exists precisely so the GUI can tell <i>no ceiling was declared</i> apart from <i>a
 * ceiling equal to the vanilla maximum was declared</i>. Hanging backlash timing off that record would mean an
 * enchantment could not be declared dangerous without also being declared extendable, so every
 * backlash-at-base enchantment with no over-cap levels of its own — and whether this mod's enchantments even
 * have any is still-open question 9 — would have to file a decoy ceiling, which would then read as a real
 * answer to a different question.
 *
 * <p>Separating them also keeps the reason the other three are separate intact: extending, widening,
 * reconciling and endangering are four independent decisions about one enchantment, and a datapack should be
 * able to make any one of them without touching the others.
 */
public record EnchantmentBacklash(BacklashTiming timing) {
    /**
     * Also the network codec. This one genuinely has to sync rather than merely benefiting from it: section 9
     * puts the warning on the tooltip, the tooltip is rendered on the client, and a client guessing would tell
     * a player an enchantment is safe on exactly the items where being wrong costs them the item.
     *
     * <p>{@code Codec.stringResolver} rather than {@code StringRepresentable.fromEnum}, because the latter
     * would require {@link BacklashTiming} to implement a {@code net.minecraft} interface and that enum is
     * deliberately game-free. An unknown name fails the entry rather than defaulting, so a typo in a pack is
     * reported at load instead of quietly making a dangerous enchantment look safe.
     */
    public static final Codec<EnchantmentBacklash> CODEC = RecordCodecBuilder.create(
        i -> i.group(
                Codec.stringResolver(BacklashTiming::serializedName, name -> BacklashTiming.byName(name).orElse(null))
                    .fieldOf("timing")
                    .forGetter(EnchantmentBacklash::timing)
            )
            .apply(i, EnchantmentBacklash::new)
    );
}
