package aetherial.enchant;

import net.minecraft.core.HolderGetter;
import net.minecraft.advancements.predicates.DamageSourcePredicate;
import net.minecraft.advancements.predicates.TagPredicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.LevelBasedValue;
import net.minecraft.world.item.enchantment.effects.EnchantmentAttributeEffect;
import net.minecraft.world.item.enchantment.effects.DamageImmunity;
import net.minecraft.world.level.storage.loot.predicates.DamageSourceCondition;

import aetherial.AetherialEnchanting;

/**
 * The mod's own enchantments: section 9's four backlash-native powers, Vision, its utility powers, Renewal,
 * and the stabiliser that fights the first four.
 *
 * <p>These are the <b>second half of the mod's scope</b>, and until now it had no code at all. They are also
 * the first users of several things that were built and unused: {@link BacklashTiming#BASE} had nothing
 * declaring it, the {@code enchantment_backlash} registry shipped empty, and the tooltip tint's rule that
 * <i>ours take the aetherial colour</i> had no enchantment of ours to colour.
 *
 * <p><b>The four weapon powers have no effects component.</b> Every one needs the amount of
 * damage that was just dealt, and no {@code post_attack} effect is given it: the dispatch hands over the victim
 * and the damage source and nothing else. So the powers live in {@link AeNativePowerHandler} on the game bus,
 * the same place the backlash already lives. Vision has a different reason: its effect is a client-rendered
 * lightmap rule driven by the worn helmet, and its blackout is the synced expiry written by the damage handler.
 * Neither is an enchantment effects component. Highstep instead uses vanilla's attribute effect.
 *
 * <p><b>None of them is in {@code #minecraft:in_enchanting_table}</b>, and that tag turns out to be section
 * 9's "where each one comes from is declared per enchantment" — vanilla already has the field, so the mod does
 * not need a fifth registry for it. Absent from the tag means the table will never roll it, so every one of
 * these is altar-only. Grounding was the obvious candidate to put in the tag — it is harmless, and a strangely
 * coloured line off an ordinary table is exactly the discovery hook section 9 describes — and the user decided
 * against it: everything aetherial comes from the altar. Adding one later is one line of a datapack.
 *
 * <p><b>No {@code exclusive_set} between them</b>, deliberately. A weapon carrying Siphon and Echo and Arcing
 * at once is three rolls against the curve on every swing, which is the mod's whole sentence about borrowed
 * power rather than a loophole in it.
 *
 * <p><b>No ceilings either, with one exception</b>, which is still-open 9 — whether this mod's own
 * enchantments get over-cap levels on top of their base range. An absent ceiling entry already means "not
 * extendable", so shipping nothing is the honest way to leave the question open rather than a silent answer
 * to it. <b>Grounding is the exception and is answered</b>, for a reason that is specific to it rather than a
 * precedent: its own curve terminates at a level, so there is something for a ceiling to point at. None of the
 * others has one, and the question stays open for them.
 *
 * <p><b>Renewal is the one here that is not a power at all.</b> It is section 9's passive integrity repair —
 * Mending's analogue, restoring integrity from the player's essence — and it is the first of the mod's
 * enchantments that <i>defends</i> against the instability spine rather than borrowing from it. It carries no
 * {@code enchantment_backlash} entry and no ceiling, which together mean it can never backlash: an
 * enchantment whose job is repairing instability being a source of it would be a joke the player pays for.
 * Its name was still-open 16 and was settled on 2026-09-21; its numbers are in {@link RenewalRepair} and are
 * not.
 *
 * <p><b>Grounding is Renewal's sibling, and section 9 names them as a pair:</b> one prevents the damage, the
 * other repairs it, and a player should be able to take either or spend two slots on both. It carries no
 * {@code enchantment_backlash} entry for exactly Renewal's reason, doubled — an enchantment whose whole job is
 * making backlash rarer would be a joke if it could backlash.
 *
 * <p><b>Grounding does have a ceiling, and it is the one exception to the paragraph above.</b> Four, declared
 * at {@code data/aetherial/aetherial/enchantment_ceiling/grounding.json}, because
 * {@link BacklashChance#GROUNDING_PER_LEVEL} takes a quarter of the danger per level and the fourth level is
 * where that arithmetic reaches nothing — so the ceiling exists to make the level the curve already pointed at
 * reachable, and {@code BacklashChanceTest} asserts the two cannot drift apart. <b>It does not make Grounding
 * dangerous.</b> At its ceiling Grounding is over cap and {@code BacklashTiming.DEFAULT} answers yes, so the
 * missing {@code enchantment_backlash} entry stops doing the work here — what refuses it is the second gate,
 * the absent row in section 7's flavour table, which is now the only protection rather than one of two. That
 * change of load-bearing member is why {@code grounding_does_not_itself_backlash} walks every level up to the
 * ceiling instead of checking level one.
 *
 * <p>It is also <b>the only one of ours with no handler at all</b>. It fires on no event: it is read straight
 * off the stack by {@link AeBacklashRoll} when something <i>else</i> on the item rolls, and reduces that roll's
 * chance. <b>The slot it occupies is the entire cost</b>, which is section 9's build tension stated as plainly
 * as the game can state it — spend a slot on power, or on not being punished for it. Which of three things it
 * reduces was still-open 25 and is settled: chance, at {@link BacklashChance#GROUNDING_PER_LEVEL}.
 */
public final class AeEnchantments {
    public static final ResourceKey<Enchantment> AIRBORN = key("airborn");
    public static final ResourceKey<Enchantment> WINDBREAKER = key("windbreaker");
    public static final ResourceKey<Enchantment> ROCKETEER = key("rocketeer");
    public static final TagKey<Item> FLIGHT_CHEST_ENCHANTABLE = ItemTags.create(
        AetherialEnchanting.id("enchantable/flight_chest"));
    public static final TagKey<Item> STASIS_ENCHANTABLE = ItemTags.create(
        AetherialEnchanting.id("enchantable/stasis"));
    /** Hits heal the wielder for a fraction. Inverted: the heal reverses onto the wielder. */
    public static final ResourceKey<Enchantment> SIPHON = key("siphon");

    /** The strike repeats at reduced damage. Inverted: the echo lands on the wielder. */
    public static final ResourceKey<Enchantment> ECHO = key("echo");

    /** Damage chains to nearby mobs. Inverted: the chain earths through the wielder. */
    public static final ResourceKey<Enchantment> ARCING = key("arcing");

    /** Chest Stasis saves a funded fatal hit; during cooldown it can safely amplify a nonfatal hit. */
    public static final ResourceKey<Enchantment> STASIS = key("stasis");

    /** Breaks the rest of the vein. Backlash: the swing slips and nothing breaks at all. */
    public static final ResourceKey<Enchantment> VEIN_MINING = key("vein_mining");

    /** Drops arrive smelted. Backlash: the swing slips and nothing breaks at all. */
    public static final ResourceKey<Enchantment> AUTO_SMELT = key("auto_smelt");

    /** The item survives death; backlash returns it with 10% integrity and about 75% wear. */
    public static final ResourceKey<Enchantment> SOULBOUND = key("soulbound");

    /** Slowly restores integrity from the wearer's essence. Mending's analogue, and the pool's second job. */
    public static final ResourceKey<Enchantment> RENEWAL = key("renewal");

    /** Extends underwater visibility at I and adds dark vision at II; incoming backlash blacks out the wearer briefly. */
    public static final ResourceKey<Enchantment> VISION = key("vision");

    /** Adds enough step height to walk up a full block from a lowered path. */
    public static final ResourceKey<Enchantment> HIGHSTEP = key("highstep");
    public static final ResourceKey<Enchantment> EMBERWALK = key("emberwalk");
    public static final ResourceKey<Enchantment> POWDERSTEP = key("powderstep");
    public static final ResourceKey<Enchantment> LIGHTFOOT = key("lightfoot");
    public static final ResourceKey<Enchantment> FROSTBITE = key("frostbite");
    public static final ResourceKey<Enchantment> LIGHTNING_STRIKE = key("lightning_strike");
    public static final ResourceKey<Enchantment> STONECRUSHER = key("stonecrusher");
    public static final ResourceKey<Enchantment> INSIGHT = key("insight");
    public static final ResourceKey<Enchantment> STABLE_FOOTING = key("stable_footing");
    public static final ResourceKey<Enchantment> SILENT_STEP = key("silent_step");
    public static final ResourceKey<Enchantment> CURATOR = key("curator");
    public static final ResourceKey<Enchantment> SHEPHERD = key("shepherd");
    public static final ResourceKey<Enchantment> CLEARSTRIKE = key("clearstrike");
    public static final ResourceKey<Enchantment> QUICKSTRIPPER = key("quickstripper");
    public static final ResourceKey<Enchantment> MAGNET = key("magnet");
    public static final ResourceKey<Enchantment> PROSPECTOR = key("prospector");
    public static final ResourceKey<Enchantment> SIFTING = key("sifting");
    public static final ResourceKey<Enchantment> STAGGER = key("stagger");
    public static final TagKey<Item> SHEPHERD_ENCHANTABLE = ItemTags.create(
        AetherialEnchanting.id("enchantable/shepherd"));
    public static final TagKey<Item> CURATOR_ENCHANTABLE = ItemTags.create(
        AetherialEnchanting.id("enchantable/curator"));
    public static final TagKey<Enchantment> FROSTBITE_EXCLUSIVE = TagKey.create(
        Registries.ENCHANTMENT, AetherialEnchanting.id("exclusive_set/frostbite"));
    public static final ResourceKey<Enchantment> TAMED_FLAME = key("tamed_flame");
    public static final TagKey<Item> TAMED_FLAME_ENCHANTABLE = ItemTags.create(
        AetherialEnchanting.id("enchantable/tamed_flame"));
    public static final TagKey<DamageType> EMBERWALK_DAMAGE = TagKey.create(
        Registries.DAMAGE_TYPE, AetherialEnchanting.id("emberwalk_protected"));

    /** Extends every block interaction while this helmet is worn. */
    public static final ResourceKey<Enchantment> LONGREACH = key("longreach");

    /** Speeds vertical travel on ladders, vines and scaffolding while chest armour is worn. */
    public static final ResourceKey<Enchantment> CLIMBER = key("climber");

    /** Extra loot on damaging melee hits, with no instability cost. */
    public static final ResourceKey<Enchantment> PILFER = key("pilfer");

    /** Binds one physical elytra to chest armour without giving up its armour value. */
    public static final ResourceKey<Enchantment> PHANTOM_MANTLE = key("phantom_mantle");

    public static final ResourceKey<Enchantment> PULLBACK = key("pullback");

    /** Steers arrows toward the visible living target nearest the shooter's crosshair. */
    public static final ResourceKey<Enchantment> AIM_ASSIST = key("aim_assist");

    /** Keeps fired arrows moving through water at their ordinary air drag. */
    public static final ResourceKey<Enchantment> BUBBLESTREAM = key("bubblestream");

    /** Reloads a fired crossbow from carried arrows after a slower passive charge. */
    public static final ResourceKey<Enchantment> AUTOLOADER = key("autoloader");

    /** Returns consumed arrows after a missed shot. */
    public static final ResourceKey<Enchantment> RECALL = key("recall");

    /** Converts a crouched bow shot into an offhand pearl, or adds one to a crossbow shot. */
    public static final ResourceKey<Enchantment> PEARLSHOT = key("pearlshot");

    /** Sends arrows from block or mob impacts toward nearby living targets. */
    public static final ResourceKey<Enchantment> RICOCHET = key("ricochet");

    /** Shows the shooter where an aimed projectile will first strike. */
    public static final ResourceKey<Enchantment> LANDMARK = key("landmark");

    /** Caps its holder's fall while a bow is drawn. */
    public static final ResourceKey<Enchantment> SUSPEND = key("suspend");

    /** Allows a fishing bobber to work in lava and catch from the dedicated lava table. */
    public static final ResourceKey<Enchantment> CINDERLINE = key("cinderline");

    /** Reeling a hooked living target gives it more of vanilla's pull toward the angler. */
    public static final ResourceKey<Enchantment> WRANGLER = key("wrangler");

    /** Gives a successful fishing catch a chance to roll its loot table a second time. */
    public static final ResourceKey<Enchantment> DOUBLE_HOOK = key("double_hook");

    /** Tills a square around the block a hoe is used on, at one point of wear per block tilled. */
    public static final ResourceKey<Enchantment> FURROW = key("furrow");

    /** Replants a grown crop with a hoe or a Timber-felled tree with an axe, paying one seed or sapling. */
    public static final ResourceKey<Enchantment> REPLANTER = key("replanter");

    /**
     * Breaking a log has a chance to fell the whole tree, one point of wear per log. Levels I-IV are the base
     * range; V is the aetherial level and the only certain one, so it is the only one that can backlash.
     */
    public static final ResourceKey<Enchantment> TIMBER = key("timber");

    /** Right-click with the hoe harvests every ripe crop in a square, at no cost to the hoe's durability. */
    public static final ResourceKey<Enchantment> HARVESTER = key("harvester");

    public static final ResourceKey<Enchantment> FRAGILITY = key("curse_of_fragility");
    public static final ResourceKey<Enchantment> SLIPPERY_HANDS = key("curse_of_slippery_hands");
    public static final ResourceKey<Enchantment> RISEN = key("curse_of_the_risen");
    public static final ResourceKey<Enchantment> VOLATILITY = key("curse_of_volatility");
    public static final ResourceKey<Enchantment> BURDEN = key("curse_of_burden");
    public static final ResourceKey<Enchantment> OVERREACH = key("curse_of_overreach");
    public static final ResourceKey<Enchantment> DUSK = key("curse_of_dusk");
    public static final TagKey<Item> OVERREACH_ENCHANTABLE =
        TagKey.create(Registries.ITEM, AetherialEnchanting.id("enchantable/overreach"));
    public static final TagKey<Item> RISEN_ENCHANTABLE =
        TagKey.create(Registries.ITEM, AetherialEnchanting.id("enchantable/risen"));
    public static final TagKey<Enchantment> FRAGILITY_EXCLUSIVE =
        TagKey.create(Registries.ENCHANTMENT, AetherialEnchanting.id("exclusive_set/fragility"));

    // Hoes only until Timber exists; the axe's half is a line in this tag rather than a change to the definition.
    public static final TagKey<Item> REPLANTER_ENCHANTABLE = ItemTags.create(
        AetherialEnchanting.id("enchantable/replanter"));

    // sharp_weapon includes more than swords and axes at 26.2. A dedicated tag keeps Pilfer's narrower
    // promise while allowing modded swords and axes to participate through the ordinary item tags.
    public static final TagKey<Item> PILFER_ENCHANTABLE = ItemTags.create(
        AetherialEnchanting.id("enchantable/pilfer"));

    public static final TagKey<Item> AIM_ASSIST_ENCHANTABLE = ItemTags.create(
        AetherialEnchanting.id("enchantable/aim_assist"));

    public static final TagKey<Item> BUBBLESTREAM_ENCHANTABLE = ItemTags.create(
        AetherialEnchanting.id("enchantable/bubblestream"));

    public static final TagKey<Item> RECALL_ENCHANTABLE = ItemTags.create(
        AetherialEnchanting.id("enchantable/recall"));

    public static final TagKey<Item> PEARLSHOT_ENCHANTABLE = ItemTags.create(
        AetherialEnchanting.id("enchantable/pearlshot"));

    public static final TagKey<Item> RICOCHET_ENCHANTABLE = ItemTags.create(
        AetherialEnchanting.id("enchantable/ricochet"));

    public static final TagKey<Item> LANDMARK_ENCHANTABLE = ItemTags.create(
        AetherialEnchanting.id("enchantable/landmark"));

    public static final TagKey<Item> SUSPEND_ENCHANTABLE = ItemTags.create(
        AetherialEnchanting.id("enchantable/suspend"));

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
     * <p>Meaningless while they stay out of {@code #minecraft:in_enchanting_table}, but a definition must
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

    /** Vision has one step for underwater sight and one for dark vision. */
    private static final int VISION_MAX_LEVEL = 2;

    private AeEnchantments() {}

    /**
     * Writes the enchantment definitions. Called from datagen, which emits the JSON these ship as.
     *
     * <p>Enchantments are a datapack registry, so there is no {@code DeferredRegister} for them: the mod ships
     * generated JSON under {@code data/aetherial/enchantment/} and the game loads it like any pack's.
     */
    public static void bootstrap(BootstrapContext<Enchantment> context) {
        HolderGetter<Item> items = context.lookup(Registries.ITEM);

        context.register(PROSPECTOR, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(ItemTags.PICKAXES), WEIGHT, 3,
            Enchantment.dynamicCost(25, 15), Enchantment.dynamicCost(75, 15), 4, EquipmentSlotGroup.MAINHAND))
            .build(PROSPECTOR.identifier()));

        context.register(SIFTING, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(ItemTags.SHOVELS), WEIGHT, 3,
            Enchantment.dynamicCost(25, 15), Enchantment.dynamicCost(75, 15), 4, EquipmentSlotGroup.MAINHAND))
            .build(SIFTING.identifier()));

        context.register(STAGGER, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(PILFER_ENCHANTABLE), WEIGHT, 3,
            Enchantment.dynamicCost(25, 15), Enchantment.dynamicCost(75, 15), 4, EquipmentSlotGroup.MAINHAND))
            .build(STAGGER.identifier()));

        context.register(MAGNET, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(ItemTags.LEG_ARMOR_ENCHANTABLE), WEIGHT, MAX_LEVEL,
            Enchantment.dynamicCost(25, 15), Enchantment.dynamicCost(75, 15), 4, EquipmentSlotGroup.LEGS))
            .build(MAGNET.identifier()));

        context.register(QUICKSTRIPPER, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(ItemTags.AXES), WEIGHT, SINGLE_LEVEL,
            Enchantment.constantCost(25), Enchantment.constantCost(75), 4, EquipmentSlotGroup.MAINHAND))
            .build(QUICKSTRIPPER.identifier()));

        context.register(CLEARSTRIKE, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(PILFER_ENCHANTABLE), WEIGHT, SINGLE_LEVEL,
            Enchantment.constantCost(25), Enchantment.constantCost(75), 4, EquipmentSlotGroup.MAINHAND))
            .build(CLEARSTRIKE.identifier()));

        context.register(SHEPHERD, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(SHEPHERD_ENCHANTABLE), WEIGHT, MAX_LEVEL,
            Enchantment.dynamicCost(25, 15), Enchantment.dynamicCost(75, 15), 4, EquipmentSlotGroup.MAINHAND))
            .build(SHEPHERD.identifier()));

        context.register(CURATOR, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(CURATOR_ENCHANTABLE), WEIGHT, MAX_LEVEL,
            Enchantment.dynamicCost(25, 15), Enchantment.dynamicCost(75, 15), 4, EquipmentSlotGroup.MAINHAND))
            .build(CURATOR.identifier()));

        context.register(SILENT_STEP, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(ItemTags.FOOT_ARMOR_ENCHANTABLE), WEIGHT, SINGLE_LEVEL,
            Enchantment.constantCost(25), Enchantment.constantCost(75), 4, EquipmentSlotGroup.FEET))
            .build(SILENT_STEP.identifier()));

        context.register(STABLE_FOOTING, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(ItemTags.FOOT_ARMOR_ENCHANTABLE), WEIGHT, MAX_LEVEL,
            Enchantment.dynamicCost(25, 15), Enchantment.dynamicCost(75, 15), 4, EquipmentSlotGroup.FEET))
            .withEffect(EnchantmentEffectComponents.ATTRIBUTES, new EnchantmentAttributeEffect(
                AetherialEnchanting.id("enchantment.stable_footing"), Attributes.KNOCKBACK_RESISTANCE,
                LevelBasedValue.perLevel(0.25F, 0.25F), AttributeModifier.Operation.ADD_VALUE))
            .build(STABLE_FOOTING.identifier()));

        context.register(INSIGHT, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(PILFER_ENCHANTABLE), WEIGHT, MAX_LEVEL,
            Enchantment.dynamicCost(25, 15), Enchantment.dynamicCost(75, 15), 4, EquipmentSlotGroup.MAINHAND))
            .build(INSIGHT.identifier()));

        context.register(STONECRUSHER, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(ItemTags.PICKAXES), WEIGHT, MAX_LEVEL,
            Enchantment.dynamicCost(25, 15), Enchantment.dynamicCost(75, 15), 4, EquipmentSlotGroup.MAINHAND))
            .build(STONECRUSHER.identifier()));

        context.register(LIGHTNING_STRIKE, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(PILFER_ENCHANTABLE), WEIGHT, SINGLE_LEVEL,
            Enchantment.constantCost(25), Enchantment.constantCost(75), 4, EquipmentSlotGroup.MAINHAND))
            .build(LIGHTNING_STRIKE.identifier()));

        context.register(FROSTBITE, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(PILFER_ENCHANTABLE), WEIGHT, MAX_LEVEL,
            Enchantment.dynamicCost(25, 15), Enchantment.dynamicCost(75, 15), 4, EquipmentSlotGroup.MAINHAND))
            .exclusiveWith(context.lookup(Registries.ENCHANTMENT).getOrThrow(FROSTBITE_EXCLUSIVE))
            .build(FROSTBITE.identifier()));

        context.register(ROCKETEER, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(FLIGHT_CHEST_ENCHANTABLE), WEIGHT, SINGLE_LEVEL,
            Enchantment.constantCost(25), Enchantment.constantCost(75), 4, EquipmentSlotGroup.CHEST))
            .build(ROCKETEER.identifier()));

        context.register(WINDBREAKER, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(FLIGHT_CHEST_ENCHANTABLE), WEIGHT, MAX_LEVEL,
            Enchantment.dynamicCost(25, 15), Enchantment.dynamicCost(75, 15), 4, EquipmentSlotGroup.CHEST))
            .build(WINDBREAKER.identifier()));

        context.register(AIRBORN, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(FLIGHT_CHEST_ENCHANTABLE), WEIGHT, SINGLE_LEVEL,
            Enchantment.constantCost(25), Enchantment.constantCost(75), 4, EquipmentSlotGroup.CHEST))
            .build(AIRBORN.identifier()));

        context.register(DUSK, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(ItemTags.DURABILITY_ENCHANTABLE), 1, SINGLE_LEVEL,
            Enchantment.constantCost(25), Enchantment.constantCost(50), 8, EquipmentSlotGroup.ANY))
            .build(DUSK.identifier()));

        context.register(OVERREACH, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(OVERREACH_ENCHANTABLE), 1, SINGLE_LEVEL,
            Enchantment.constantCost(25), Enchantment.constantCost(50), 8, EquipmentSlotGroup.MAINHAND))
            .build(OVERREACH.identifier()));

        context.register(BURDEN, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(ItemTags.DURABILITY_ENCHANTABLE), 1, SINGLE_LEVEL,
            Enchantment.constantCost(25), Enchantment.constantCost(50), 8, EquipmentSlotGroup.HAND))
            .build(BURDEN.identifier()));

        context.register(VOLATILITY, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(ItemTags.DURABILITY_ENCHANTABLE), 1, SINGLE_LEVEL,
            Enchantment.constantCost(25), Enchantment.constantCost(50), 8, EquipmentSlotGroup.ANY))
            .build(VOLATILITY.identifier()));

        context.register(RISEN, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(RISEN_ENCHANTABLE), 1, SINGLE_LEVEL,
            Enchantment.constantCost(25), Enchantment.constantCost(50), 8, EquipmentSlotGroup.MAINHAND))
            .build(RISEN.identifier()));

        context.register(SLIPPERY_HANDS, Enchantment.enchantment(Enchantment.definition(
            items.getOrThrow(ItemTags.DURABILITY_ENCHANTABLE), 1, SINGLE_LEVEL,
            Enchantment.constantCost(25), Enchantment.constantCost(50), 8, EquipmentSlotGroup.HAND))
            .build(SLIPPERY_HANDS.identifier()));

        context.register(FRAGILITY, Enchantment.enchantment(Enchantment.definition(
                items.getOrThrow(ItemTags.DURABILITY_ENCHANTABLE), 1, SINGLE_LEVEL,
                Enchantment.constantCost(25), Enchantment.constantCost(50), 8, EquipmentSlotGroup.ANY))
            .exclusiveWith(context.lookup(Registries.ENCHANTMENT).getOrThrow(FRAGILITY_EXCLUSIVE))
            .build(FRAGILITY.identifier()));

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

        // One equipped chest item owns the cooldown and pool. The dedicated tag admits elytra without
        // allowing helmet, leggings, or boots to create additional backlash opportunities.
        context.register(STASIS, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(STASIS_ENCHANTABLE),
                items.getOrThrow(STASIS_ENCHANTABLE),
                WEIGHT, MAX_LEVEL,
                Enchantment.dynamicCost(18, 20), Enchantment.dynamicCost(68, 20),
                4, EquipmentSlotGroup.CHEST)).build(STASIS.identifier()));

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

        // Grounding, on the same tag and the same terms as Renewal, because section 9 sells them as a choice
        // between two and a choice is only real if both fit in the same place. That breadth is not generosity
        // either: backlash reaches a sword, a pickaxe, a bow and a chestplate through four different
        // BacklashActions, and a stabiliser that could only go on some of them would be one a player has to
        // learn a table for.
        //
        // ANY rather than a slot group of its own. Grounding has no effects component, so slots -- the one
        // half of a definition the game does enforce -- constrains nothing here; declaring ANY says that
        // truthfully instead of implying a restriction the code does not have. It is read off whichever stack
        // is in use, by the roll already looking at that stack.
        //
        // The same anvil cost as Renewal, and deliberately: the two are alternatives for one slot, and pricing
        // the defensive pair differently would make the choice between them partly an economic one when it is
        // meant to be entirely a question of which problem you have.
        context.register(GROUNDING, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.DURABILITY_ENCHANTABLE),
                items.getOrThrow(ItemTags.DURABILITY_ENCHANTABLE),
                WEIGHT, MAX_LEVEL,
                Enchantment.dynamicCost(28, 20), Enchantment.dynamicCost(78, 20),
                8, EquipmentSlotGroup.ANY)).build(GROUNDING.identifier()));

        // Vision belongs to helmets, and the supported-item tag and slot group both say so: the first keeps it
        // out of other equipment types, while the second makes the restriction hold when worn effects run.
        // It stays altar-only by remaining absent from minecraft:in_enchanting_table.
        context.register(VISION, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.HEAD_ARMOR_ENCHANTABLE),
                items.getOrThrow(ItemTags.HEAD_ARMOR_ENCHANTABLE),
                WEIGHT, VISION_MAX_LEVEL,
                Enchantment.dynamicCost(30, 20), Enchantment.dynamicCost(80, 20),
                8, EquipmentSlotGroup.HEAD)).build(VISION.identifier()));

        // The normal 0.6 step height needs another 0.6 to clear a full block from a dirt path.
        // The attribute effect is active only while the enchanted boots are worn.
        context.register(TAMED_FLAME, Enchantment.enchantment(
            Enchantment.definition(items.getOrThrow(TAMED_FLAME_ENCHANTABLE),
                WEIGHT, SINGLE_LEVEL, Enchantment.constantCost(15), Enchantment.constantCost(65),
                4, EquipmentSlotGroup.MAINHAND)).build(TAMED_FLAME.identifier()));

        context.register(LIGHTFOOT, Enchantment.enchantment(
            Enchantment.definition(items.getOrThrow(ItemTags.FOOT_ARMOR_ENCHANTABLE),
                WEIGHT, SINGLE_LEVEL, Enchantment.constantCost(20), Enchantment.constantCost(70),
                4, EquipmentSlotGroup.FEET)).build(LIGHTFOOT.identifier()));

        context.register(POWDERSTEP, Enchantment.enchantment(
            Enchantment.definition(items.getOrThrow(ItemTags.FOOT_ARMOR_ENCHANTABLE),
                WEIGHT, SINGLE_LEVEL, Enchantment.constantCost(15), Enchantment.constantCost(65),
                4, EquipmentSlotGroup.FEET)).build(POWDERSTEP.identifier()));

        context.register(EMBERWALK, Enchantment.enchantment(
            Enchantment.definition(items.getOrThrow(ItemTags.FOOT_ARMOR_ENCHANTABLE),
                WEIGHT, SINGLE_LEVEL, Enchantment.constantCost(20), Enchantment.constantCost(70),
                4, EquipmentSlotGroup.FEET))
            .withEffect(EnchantmentEffectComponents.DAMAGE_IMMUNITY, DamageImmunity.INSTANCE,
                DamageSourceCondition.hasDamageSource(DamageSourcePredicate.Builder.damageType()
                    .tag(TagPredicate.is(EMBERWALK_DAMAGE))
                    .tag(TagPredicate.isNot(DamageTypeTags.BYPASSES_INVULNERABILITY))))
            .build(EMBERWALK.identifier()));

        context.register(HIGHSTEP, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.FOOT_ARMOR_ENCHANTABLE),
                items.getOrThrow(ItemTags.FOOT_ARMOR_ENCHANTABLE),
                WEIGHT, SINGLE_LEVEL,
                Enchantment.dynamicCost(32, 20), Enchantment.dynamicCost(82, 20),
                4, EquipmentSlotGroup.FEET))
            .withEffect(EnchantmentEffectComponents.ATTRIBUTES, new EnchantmentAttributeEffect(
                AetherialEnchanting.id("enchantment.highstep"), Attributes.STEP_HEIGHT,
                LevelBasedValue.constant(0.6F), AttributeModifier.Operation.ADD_VALUE))
            .build(HIGHSTEP.identifier()));

        // Vanilla uses this one attribute for block targeting and server-side reach checks. A worn attribute
        // effect keeps placement, breaking and other block interactions on the same distance rule, and it
        // disappears when the helmet comes off without a separate player state to reconcile.
        context.register(LONGREACH, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.HEAD_ARMOR_ENCHANTABLE),
                items.getOrThrow(ItemTags.HEAD_ARMOR_ENCHANTABLE),
                WEIGHT, MAX_LEVEL,
                Enchantment.dynamicCost(34, 20), Enchantment.dynamicCost(84, 20),
                4, EquipmentSlotGroup.HEAD))
            .withEffect(EnchantmentEffectComponents.ATTRIBUTES, new EnchantmentAttributeEffect(
                AetherialEnchanting.id("enchantment.longreach"), Attributes.BLOCK_INTERACTION_RANGE,
                LevelBasedValue.perLevel(1.0F), AttributeModifier.Operation.ADD_VALUE))
            .build(LONGREACH.identifier()));

        context.register(CLIMBER, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.CHEST_ARMOR_ENCHANTABLE),
                items.getOrThrow(ItemTags.CHEST_ARMOR_ENCHANTABLE),
                WEIGHT, 2,
                Enchantment.dynamicCost(34, 20), Enchantment.dynamicCost(84, 20),
                4, EquipmentSlotGroup.CHEST)).build(CLIMBER.identifier()));

        // Pilfer is safe at all three shipped levels. No ceiling, backlash entry or table tag is added:
        // the altar offers the base range, and the slot it occupies is its cost.
        context.register(PILFER, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(PILFER_ENCHANTABLE),
                WEIGHT, PilferChance.MAX_LEVEL,
                Enchantment.dynamicCost(12, 20), Enchantment.dynamicCost(62, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(PILFER.identifier()));

        context.register(PHANTOM_MANTLE, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.CHEST_ARMOR_ENCHANTABLE),
                items.getOrThrow(ItemTags.CHEST_ARMOR_ENCHANTABLE),
                WEIGHT, SINGLE_LEVEL,
                Enchantment.dynamicCost(30, 20), Enchantment.dynamicCost(80, 20),
                8, EquipmentSlotGroup.CHEST)).build(PHANTOM_MANTLE.identifier()));

        context.register(PULLBACK, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.BOW_ENCHANTABLE),
                items.getOrThrow(ItemTags.BOW_ENCHANTABLE),
                WEIGHT, PullbackPower.MAX_LEVEL,
                Enchantment.dynamicCost(18, 20), Enchantment.dynamicCost(68, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(PULLBACK.identifier()));

        context.register(AIM_ASSIST, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(AIM_ASSIST_ENCHANTABLE),
                items.getOrThrow(AIM_ASSIST_ENCHANTABLE),
                WEIGHT, AimAssistMath.MAX_LEVEL,
                Enchantment.dynamicCost(20, 20), Enchantment.dynamicCost(70, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(AIM_ASSIST.identifier()));

        context.register(BUBBLESTREAM, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(BUBBLESTREAM_ENCHANTABLE),
                items.getOrThrow(BUBBLESTREAM_ENCHANTABLE),
                WEIGHT, SINGLE_LEVEL,
                Enchantment.dynamicCost(18, 20), Enchantment.dynamicCost(68, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(BUBBLESTREAM.identifier()));

        context.register(AUTOLOADER, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.CROSSBOW_ENCHANTABLE),
                WEIGHT, 2,
                Enchantment.dynamicCost(22, 20), Enchantment.dynamicCost(72, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(AUTOLOADER.identifier()));

        context.register(RECALL, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(RECALL_ENCHANTABLE),
                items.getOrThrow(RECALL_ENCHANTABLE),
                WEIGHT, 3,
                Enchantment.dynamicCost(22, 20), Enchantment.dynamicCost(72, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(RECALL.identifier()));

        context.register(PEARLSHOT, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(PEARLSHOT_ENCHANTABLE),
                items.getOrThrow(PEARLSHOT_ENCHANTABLE),
                WEIGHT, SINGLE_LEVEL,
                Enchantment.dynamicCost(24, 20), Enchantment.dynamicCost(74, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(PEARLSHOT.identifier()));

        context.register(RICOCHET, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(RICOCHET_ENCHANTABLE),
                items.getOrThrow(RICOCHET_ENCHANTABLE),
                WEIGHT, 3,
                Enchantment.dynamicCost(24, 20), Enchantment.dynamicCost(74, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(RICOCHET.identifier()));

        context.register(LANDMARK, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(LANDMARK_ENCHANTABLE),
                items.getOrThrow(LANDMARK_ENCHANTABLE),
                WEIGHT, SINGLE_LEVEL,
                Enchantment.dynamicCost(20, 20), Enchantment.dynamicCost(70, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(LANDMARK.identifier()));

        context.register(SUSPEND, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(SUSPEND_ENCHANTABLE),
                items.getOrThrow(SUSPEND_ENCHANTABLE),
                WEIGHT, SuspendRules.MAX_LEVEL,
                Enchantment.dynamicCost(22, 20), Enchantment.dynamicCost(72, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(SUSPEND.identifier()));

        context.register(CINDERLINE, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.FISHING_ENCHANTABLE),
                WEIGHT, SINGLE_LEVEL,
                Enchantment.dynamicCost(20, 20), Enchantment.dynamicCost(70, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(CINDERLINE.identifier()));

        context.register(WRANGLER, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.FISHING_ENCHANTABLE),
                WEIGHT, WranglerPull.MAX_LEVEL,
                Enchantment.dynamicCost(22, 20), Enchantment.dynamicCost(72, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(WRANGLER.identifier()));

        context.register(DOUBLE_HOOK, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.FISHING_ENCHANTABLE),
                WEIGHT, DoubleHookChance.MAX_LEVEL,
                Enchantment.dynamicCost(24, 20), Enchantment.dynamicCost(74, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(DOUBLE_HOOK.identifier()));

        context.register(FURROW, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.HOES),
                WEIGHT, FurrowArea.MAX_LEVEL,
                Enchantment.dynamicCost(20, 20), Enchantment.dynamicCost(70, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(FURROW.identifier()));

        context.register(REPLANTER, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(REPLANTER_ENCHANTABLE),
                items.getOrThrow(REPLANTER_ENCHANTABLE),
                WEIGHT, SINGLE_LEVEL,
                Enchantment.dynamicCost(18, 20), Enchantment.dynamicCost(68, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(REPLANTER.identifier()));

        context.register(TIMBER, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.AXES),
                WEIGHT, TimberChance.BASE_MAX_LEVEL,
                Enchantment.dynamicCost(20, 20), Enchantment.dynamicCost(70, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(TIMBER.identifier()));

        context.register(HARVESTER, Enchantment.enchantment(
            Enchantment.definition(
                items.getOrThrow(ItemTags.HOES),
                WEIGHT, HarvestArea.MAX_LEVEL,
                Enchantment.dynamicCost(22, 20), Enchantment.dynamicCost(72, 20),
                4, EquipmentSlotGroup.MAINHAND)).build(HARVESTER.identifier()));
    }

    private static ResourceKey<Enchantment> key(String path) {
        return ResourceKey.create(Registries.ENCHANTMENT, AetherialEnchanting.id(path));
    }
}
