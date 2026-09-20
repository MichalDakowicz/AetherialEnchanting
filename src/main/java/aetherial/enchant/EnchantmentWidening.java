package aetherial.enchant;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;

/**
 * Items the altar may place one enchantment on, beyond the ones vanilla allows.
 *
 * <p>Keyed by the enchantment's own id, exactly as {@link EnchantmentCeiling} is, so the widening for
 * {@code minecraft:protection} lives at {@code data/minecraft/aetherial/enchantment_widening/protection.json}
 * and reads:
 *
 * <pre>{@code { "items": ["minecraft:elytra"] } }</pre>
 *
 * <p>The value is a {@code HolderSet<Item>}, so a tag works in place of a list wherever one is a better fit.
 *
 * <p><b>Why a curated list rather than a rule.</b> The tempting rule is "allow it when the enchantment's
 * {@code slots} can line up with the item", and it does not work, because {@code slots} only gates the effects
 * that fire from a <em>worn</em> item. Effects that fire from an item <em>in use</em> — weapon damage,
 * knockback, durability, block experience, projectiles — are dispatched straight off the stack with no slot
 * check at all. So Sharpness on a helmet is not blocked by anything: it does nothing while the helmet is worn
 * and genuinely applies if the player swings it. The game honours nearly every pairing somewhere, which leaves
 * "is this pairing worth selling" a design judgement. Section 39 of the workspace API notes has the dispatch
 * table.
 *
 * <p>The cost accepted is that every pairing is a file somebody authors, and players will ask for ones that are
 * not there. The gain is that no pairing the mod offers is a purchase that quietly does nothing.
 *
 * <p>This is deliberately a <em>second</em> registry rather than another field on {@link EnchantmentCeiling}.
 * The two are independent — Protection is widened onto elytra whether or not its ceiling ever moves, and most
 * extended enchantments are never widened — and a single record would have both fields optional, which is a
 * shape that reads as "either of these, or neither, or both" rather than as two decisions.
 */
public record EnchantmentWidening(HolderSet<Item> items) {
    /**
     * Also the network codec. Synced for the same reason the ceilings are: the altar's GUI has to grey out a
     * pairing it will refuse, and it draws that on the client.
     */
    public static final Codec<EnchantmentWidening> CODEC = RecordCodecBuilder.create(
        i -> i.group(
                RegistryCodecs.homogeneousList(Registries.ITEM).fieldOf("items").forGetter(EnchantmentWidening::items)
            )
            .apply(i, EnchantmentWidening::new)
    );
}
