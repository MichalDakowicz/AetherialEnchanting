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
 * The mod's own enchantments: section 9's four backlash-native powers, and the stabiliser that fights them.
 *
 * <p>These are the <b>second half of the mod's scope</b>, and until now it had no code at all. They are also
 * the first users of several things that were built and unused: {@link BacklashTiming#BASE} had nothing
 * declaring it, the {@code enchantment_backlash} registry shipped empty, and the tooltip tint's rule that
 * <i>ours take the aetherial colour</i> had no enchantment of ours to colour.
 *
 * <p><b>Definitions only — no effects component.</b> Every one of the four powers needs the amount of damage that
 * was just dealt, and no {@code post_attack} effect is given it: the dispatch hands over the victim and the
 * damage source and nothing else. So the powers live in {@link AeNativePowerHandler} on the game bus, the same
 * place the backlash already lives, and these entries carry only what a definition must carry. That is not a
 * shortcut around the data-driven design; it is the only side of the line the information is on.
 *
 * <p><b>None of them is in {@code #minecraft:in_enchanting_table}</b>, and that tag turns out to be section
 * 9's "where each one comes from is declared per enchantment" — vanilla already has the field, so the mod does
 * not need a fifth registry for it. Absent from the tag means the table will never roll it, so all five are
 * altar-only. Grounding was the obvious candidate to put in the tag — it is harmless, and a strangely coloured
 * line off an ordinary table is exactly the discovery hook section 9 describes — and the user decided against
 * it: everything aetherial comes from the altar. Adding one later is one line of a datapack.
 *
 * <p><b>No {@code exclusive_set} between them</b>, deliberately. A weapon carrying Siphon and Echo and Arcing
 * at once is three rolls against the curve on every swing, which is the mod's whole sentence about borrowed
 * power rather than a loophole in it.
 *
 * <p><b>Grounding is the odd one out of the five and deliberately so.</b> It is the only one that is not
 * dangerous — it ships no {@code enchantment_backlash} entry, so it defaults to {@code over_cap}, and with no
 * ceiling either it can never reach a level at which that default would bite. An enchantment whose whole job
 * is to make backlash rarer would be a joke if it could backlash. It is also the only one with no handler:
 * it does nothing on any event, and is read straight off the stack by {@link AeBacklashRoll} when something
 * else on the item rolls. <b>The slot it occupies is the entire cost</b>, which is section 9's build tension
 * stated as plainly as the game can state it — spend a slot on power, or on not being punished for it.
 *
 * <p><b>No ceilings either</b>, which is still-open 9 — whether this mod's own enchantments get over-cap
 * levels on top of their base range. An absent ceiling entry already means "not extendable", so shipping
 * nothing is the honest way to leave the question open rather than a silent answer to it.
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

    /**
     * Section 9's stabiliser: every backlash on this item is less likely to fire.
     *
     * <p>Named for what it does to Arcing's flavour rather than for the spec's own word. "Stabiliser" reads as
     * a noun for a thing you install; every vanilla enchantment is a participle or a state, and Grounding is
     * both that and the sentence the mod already tells — the arc earths through the wielder, and this is what
     * gives the borrowed power somewhere else to go.
     *
     * <p>It reduces <b>chance and nothing else</b> — see {@link BacklashChance#GROUNDING_PER_LEVEL}, which is
     * where the whole of it lives. There is no effect here to declare, because what it changes is a number the
     * mod computes rather than anything the game does.
     */
    public static final ResourceKey<Enchantment> GROUNDING = key("grounding");

    /**
     * How often the table would offer these if they were ever put in it.
     *
     * <p>Meaningless while all five stay out of {@code #minecraft:in_enchanting_table}, but a definition must
     * carry a weight, and a weight of zero would be a lie about intent rather than a statement of it. Two is
     * the band vanilla gives its own rare enchantments.
     */
    private static final int WEIGHT = 2;

    /** Three, for every one of them. Provisional, and the same everywhere until play says otherwise. */
    private static final int MAX_LEVEL = 3;

    private AeEnchantments() {}

    /**
     * Writes the five definitions. Called from datagen, which emits the JSON these ship as.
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

        // Anything with a durability bar, which is the widest enchantable tag vanilla has and the same one
        // Unbreaking uses. That breadth is not generosity: backlash reaches a sword, a pickaxe, a bow and a
        // chestplate through four different BacklashActions, and a stabiliser that could only be put on some
        // of them would be a stabiliser a player has to learn a table for.
        //
        // ANY rather than a slot group of its own. Grounding has no effects component, so slots -- the one
        // half of a definition the game does enforce -- constrains nothing here; declaring ANY says that
        // truthfully instead of implying a restriction the code does not have. It is read off whichever stack
        // is being used, by the roll that is already looking at that stack.
        context.register(GROUNDING, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.DURABILITY_ENCHANTABLE),
                WEIGHT, MAX_LEVEL,
                Enchantment.dynamicCost(20, 20), Enchantment.dynamicCost(70, 20),
                4, EquipmentSlotGroup.ANY)).build(GROUNDING.identifier()));
    }

    private static ResourceKey<Enchantment> key(String path) {
        return ResourceKey.create(Registries.ENCHANTMENT, AetherialEnchanting.id(path));
    }
}
