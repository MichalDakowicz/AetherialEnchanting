package aetherial.enchant;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Enchantments the altar may place alongside one that vanilla declares mutually exclusive with them.
 *
 * <p>Keyed by enchantment id, like the ceilings and the widenings, so the pardon for {@code minecraft:infinity}
 * lives at {@code data/minecraft/aetherial/enchantment_coexistence/infinity.json} and reads:
 *
 * <pre>{@code { "with": ["minecraft:mending"] } }</pre>
 *
 * <p><b>This is the third of vanilla's three generation gates, and the third one that is not enforced at
 * runtime.</b> {@code exclusive_set} is consulted in exactly three places — {@code AnvilMenu}, and
 * {@code filterCompatibleEnchantments} / {@code isEnchantmentCompatible}, which serve the enchanting table's
 * roll and the loot paths. Nothing on the effect path ever asks. So an item carrying both Infinity and Mending
 * simply has both, and both work. See section 40 of the workspace API notes.
 *
 * <p><b>Curated, for the same reason the widenings are.</b> Most exclusive pairs work perfectly well together —
 * Sharpness and Smite are separate {@code damage} effects with different requirements and they stack; Multishot
 * and Piercing do unrelated things. Some do not, and those are refused rather than sold: Fortune beside Silk
 * Touch is inert, because vanilla's block loot tables branch on Silk Touch first and the Fortune branch is
 * never reached. That is the same test the widenings pass — does the enchantment do its job — asked of a pair
 * instead of a pairing.
 *
 * <p>Read symmetrically: a pardon on either enchantment naming the other is enough, matching
 * {@code Enchantment.areCompatible}, which also checks both directions. Declaring it once is therefore
 * sufficient, and declaring it twice is harmless.
 */
public record EnchantmentCoexistence(HolderSet<Enchantment> with) {
    /** Also the network codec: the altar's GUI has to grey out a combination it will refuse, on the client. */
    public static final Codec<EnchantmentCoexistence> CODEC = RecordCodecBuilder.create(
        i -> i.group(
                RegistryCodecs.homogeneousList(Registries.ENCHANTMENT)
                    .fieldOf("with")
                    .forGetter(EnchantmentCoexistence::with)
            )
            .apply(i, EnchantmentCoexistence::new)
    );
}
