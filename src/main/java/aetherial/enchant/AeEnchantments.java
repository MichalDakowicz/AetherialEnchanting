package aetherial.enchant;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;

import aetherial.AetherialEnchanting;

/**
 * The mod's own enchantments: section 9's four backlash-native powers, its utility powers, and Renewal.
 *
 * <p>These are the <b>second half of the mod's scope</b>, and until now it had no code at all. They are also
 * the first users of several things that were built and unused: {@link BacklashTiming#BASE} had nothing
 * declaring it, the {@code enchantment_backlash} registry shipped empty, and the tooltip tint's rule that
 * <i>ours take the aetherial colour</i> had no enchantment of ours to colour.
 *
 * <p><b>Definitions only — no effects component.</b> Every one of these four needs the amount of damage that
 * was just dealt, and no {@code post_attack} effect is given it: the dispatch hands over the victim and the
 * damage source and nothing else. So the powers live in {@link AeNativePowerHandler} on the game bus, the same
 * place the backlash already lives, and these entries carry only what a definition must carry. That is not a
 * shortcut around the data-driven design; it is the only side of the line the information is on.
 *
 * <p><b>None of them is in {@code #minecraft:in_enchanting_table}</b>, and that tag turns out to be section
 * 9's "where each one comes from is declared per enchantment" — vanilla already has the field, so the mod does
 * not need a fifth registry for it. Absent from the tag means the table will never roll it, so all four are
 * altar-only for now. Which of them should become table-rollable is a judgement nobody has made; adding one to
 * the tag is how it would be made, and it is one line of a datapack.
 *
 * <p><b>No {@code exclusive_set} between them</b>, deliberately. A weapon carrying Siphon and Echo and Arcing
 * at once is three rolls against the curve on every swing, which is the mod's whole sentence about borrowed
 * power rather than a loophole in it.
 *
 * <p><b>No ceilings either</b>, which is still-open 9 — whether this mod's own enchantments get over-cap
 * levels on top of their base range. An absent ceiling entry already means "not extendable", so shipping
 * nothing is the honest way to leave the question open rather than a silent answer to it.
 *
 * <p><b>Renewal is the one here that is not a power at all.</b> It is section 9's passive integrity repair —
 * Mending's analogue, restoring integrity from the player's essence — and it is the first of the mod's
 * enchantments that <i>defends</i> against the instability spine rather than borrowing from it. It carries no
 * {@code enchantment_backlash} entry and no ceiling, which together mean it can never backlash: an
 * enchantment whose job is repairing instability being a source of it would be a joke the player pays for.
 * Its name was still-open 16 and was settled on 2026-09-21; its numbers are in {@link RenewalRepair} and are
 * not.
 */
public final class AeEnchantments {
    /** Hits heal the wielder for a fraction. Inverted: the heal reverses onto the wielder. */
    public static final ResourceKey<Enchantment> SIPHON = key("siphon");

    /** The strike repeats at reduced damage. Inverted: the echo lands on the wielder. */
    public static final ResourceKey<Enchantment> ECHO = key("echo");

    /** Damage chains to nearby mobs. Inverted: the chain earths through the wielder. */
    public static final ResourceKey<Enchantment> ARCING = key("arcing");

    /** Nullifies one otherwise-fatal hit. Inverted: it fails, and the hit lands doubled. */
    public static final ResourceKey<Enchantment> STASIS = key("stasis");

    /** Breaks the rest of the vein. Backlash: the swing slips and nothing breaks at all. */
    public static final ResourceKey<Enchantment> VEIN_MINING = key("vein_mining");

    /** Drops arrive smelted. Backlash: the swing slips and nothing breaks at all. */
    public static final ResourceKey<Enchantment> AUTO_SMELT = key("auto_smelt");

    /** The item survives your death. Backlash: it comes back spent — nearly broken, and at zero integrity. */
    public static final ResourceKey<Enchantment> SOULBOUND = key("soulbound");

    /** Slowly restores integrity from the wearer's essence. Mending's analogue, and the pool's second job. */
    public static final ResourceKey<Enchantment> RENEWAL = key("renewal");

    /**
     * How often the table would offer these if they were ever put in it.
     *
     * <p>Meaningless while all four stay out of {@code #minecraft:in_enchanting_table}, but a definition must
     * carry a weight, and a weight of zero would be a lie about intent rather than a statement of it. Two is
     * the band vanilla gives its own rare enchantments.
     */
    private static final int WEIGHT = 2;

    /** Three, for every one of them. Provisional, and the same everywhere until play says otherwise. */
    private static final int MAX_LEVEL = 3;

    /**
     * The ceiling for the two whose effect has no magnitude: auto-smelt and Soulbound.
     *
     * <p><b>One, because the effect has no magnitude.</b> A drop is smelted or it is not; there is no second
     * level of smelted. Giving it three would put a numeral on the tooltip that meant nothing and invite a
     * player to spend two more levels' worth of cost on nothing — and vanilla's own rule hides the numeral
     * entirely for a single-level enchantment, so at one it reads exactly as Silk Touch and Mending do.
     */
    private static final int SINGLE_LEVEL = 1;

    private AeEnchantments() {}

    /**
     * Writes the four definitions. Called from datagen, which emits the JSON these ship as.
     *
     * <p>Enchantments are a datapack registry, so there is no {@code DeferredRegister} for them: the mod ships
     * generated JSON under {@code data/aetherial/enchantment/} and the game loads it like any pack's.
     */
    public static void bootstrap(BootstrapContext<Enchantment> context) {
        HolderGetter<Item> items = context.lookup(Registries.ITEM);

        // Melee only, and mainhand only. All three weapon powers read the blow that was just struck, so an
        // offhand or worn copy would have nothing to measure -- and slots is one of the two things the game
        // does enforce, so declaring MAINHAND is what makes that true rather than merely intended.
        context.register(SIPHON, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.WEAPON_ENCHANTABLE),
                items.getOrThrow(ItemTags.SHARP_WEAPON_ENCHANTABLE),
                WEIGHT, MAX_LEVEL,
                Enchantment.dynamicCost(12, 20), Enchantment.dynamicCost(62, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(SIPHON.identifier()));

        context.register(ECHO, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.WEAPON_ENCHANTABLE),
                items.getOrThrow(ItemTags.SHARP_WEAPON_ENCHANTABLE),
                WEIGHT, MAX_LEVEL,
                Enchantment.dynamicCost(14, 20), Enchantment.dynamicCost(64, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(ECHO.identifier()));

        context.register(ARCING, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.WEAPON_ENCHANTABLE),
                items.getOrThrow(ItemTags.SHARP_WEAPON_ENCHANTABLE),
                WEIGHT, MAX_LEVEL,
                Enchantment.dynamicCost(16, 20), Enchantment.dynamicCost(66, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(ARCING.identifier()));

        // Armour, and worn anywhere rather than chest-only: Stasis reads the hit that is about to land, which
        // is the same hit whichever piece is carrying it. Chest armour is only the primary -- what the table
        // would prefer if it ever offered it.
        context.register(STASIS, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.ARMOR_ENCHANTABLE),
                items.getOrThrow(ItemTags.CHEST_ARMOR_ENCHANTABLE),
                WEIGHT, MAX_LEVEL,
                Enchantment.dynamicCost(18, 20), Enchantment.dynamicCost(68, 20),
                4, EquipmentSlotGroup.ARMOR)).build(STASIS.identifier()));

        // Section 9's utility powers. Mining tools, and mainhand only: both of them act on a block the player
        // is breaking, and a pickaxe in the offhand is breaking nothing.
        //
        // No exclusive_set between these and anything else, which follows the four above rather than being a
        // fresh decision. Vein mining beside Fortune, or auto-smelt beside Silk Touch, are combinations a
        // player pays for in slots and in exposure -- more borrowed power on one tool is more rolls against the
        // curve on every swing, which is the mod's own sentence about it rather than a loophole in it.
        context.register(VEIN_MINING, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.MINING_ENCHANTABLE),
                items.getOrThrow(ItemTags.MINING_LOOT_ENCHANTABLE),
                WEIGHT, MAX_LEVEL,
                Enchantment.dynamicCost(20, 20), Enchantment.dynamicCost(70, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(VEIN_MINING.identifier()));

        context.register(AUTO_SMELT, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.MINING_ENCHANTABLE),
                items.getOrThrow(ItemTags.MINING_LOOT_ENCHANTABLE),
                WEIGHT, SINGLE_LEVEL,
                Enchantment.dynamicCost(22, 20), Enchantment.dynamicCost(72, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(AUTO_SMELT.identifier()));

        // Soulbound goes on whatever Curse of Vanishing goes on, which is deliberate: it is that curse's exact
        // opposite, and the set of things worth keeping through a death is the same set as the things worth
        // taking away. ANY rather than a slot group, because this is about carrying the item at all -- a
        // soulbound pickaxe in a backpack is the ordinary case, and MAINHAND would have made it a lie.
        //
        // One level, like auto-smelt: an item is kept or it is not.
        context.register(SOULBOUND, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.VANISHING_ENCHANTABLE),
                items.getOrThrow(ItemTags.DURABILITY_ENCHANTABLE),
                WEIGHT, SINGLE_LEVEL,
                Enchantment.dynamicCost(24, 20), Enchantment.dynamicCost(74, 20),
                8, EquipmentSlotGroup.ANY)).build(SOULBOUND.identifier()));

        // Renewal. Wherever durability goes, which is the same tag Mending and Unbreaking use -- it is that
        // enchantment's analogue and it should sit in the same places. ANY rather than a slot group for the
        // same reason Soulbound takes ANY: this is about carrying the item, not about swinging it.
        //
        // AeRenewalHandler then repairs only what is equipped, which is narrower than where the enchantment
        // may be placed. That gap is deliberate and the handler's javadoc argues it: refusing to let a player
        // put Renewal on a spare sword would be a rule with nothing behind it, while repairing a chest full of
        // gear would make integrity a problem solved by owning backpacks.
        //
        // No enchantment_backlash entry, so it defaults to over_cap -- and with no ceiling entry it has no
        // over-cap levels to reach, which means Renewal can never backlash. That is the right answer for it
        // twice over: an enchantment whose job is repairing instability should not be a source of it, and
        // section 14's Brazier rule only binds what can backlash at base level, so Renewal stays craftable
        // wherever the altar can reach.
        context.register(RENEWAL, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.DURABILITY_ENCHANTABLE),
                items.getOrThrow(ItemTags.DURABILITY_ENCHANTABLE),
                WEIGHT, MAX_LEVEL,
                Enchantment.dynamicCost(26, 20), Enchantment.dynamicCost(76, 20),
                8, EquipmentSlotGroup.ANY)).build(RENEWAL.identifier()));
    }

    private static ResourceKey<Enchantment> key(String path) {
        return ResourceKey.create(Registries.ENCHANTMENT, AetherialEnchanting.id(path));
    }
}
