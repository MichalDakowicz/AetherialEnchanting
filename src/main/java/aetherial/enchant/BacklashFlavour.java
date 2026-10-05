package aetherial.enchant;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The backlash table: what each dangerous enchantment's backlash actually does, and which use it attaches to.
 *
 * <p>Deliberately free of {@code net.minecraft} imports, per the workspace rule, and keyed by the enchantment's
 * id as a plain string for the same reason. That keying is what lets a test assert the table covers exactly the
 * enchantments made dangerous by a ceiling or a base-timing entry — a gap here is invisible at runtime, because
 * a firing with no flavour still fizzles and still drains, so it reads as a working backlash with a missing
 * sentence rather than as a bug.
 *
 * <p><b>The flavour and the action are separate properties, and Fortune and Looting are why.</b> Section 7
 * gives them the same consequence — the drop is consumed, nothing falls — but Fortune's drop comes off a block
 * and Looting's off a mob, so one belongs to {@link BacklashAction#BLOCK_BREAK} and the other to
 * {@link BacklashAction#MELEE_ATTACK}. A table that hung the action off the flavour would have had to split
 * them into two consequences that mean the same thing, and the thing a player is told would then depend on
 * which of the two synonyms was looked up.
 *
 * <p><b>This is code, not data, and that is deliberate.</b> The other three per-enchantment facts — the
 * ceiling, the widenings, the coexistence pardons — are datapack registries because they are numbers and lists.
 * A backlash consequence is behaviour: there is no JSON for <i>the wielder ignites</i>. Making it a registry
 * would mean inventing an effect language, which is a mod of its own.
 *
 * <p><b>Mending is absent on purpose.</b> Section 7 excludes it by construction — it is the thing the integrity
 * pool routes around — so it has no ceiling, never reaches the roll, and must not acquire a consequence here
 * by someone tidying the table up to match vanilla's enchantment list.
 */
public enum BacklashFlavour {
    /** The blow lands on the wielder instead of the target. Sharpness, Smite, Bane of Arthropods. */
    STRIKE_SELF,

    /** The wielder ignites. Fire Aspect. */
    IGNITE_SELF,

    /** The wielder is launched, not the target. Knockback. */
    LAUNCH_SELF,

    /** The bow misfires and the arrow is consumed. Power, Punch. */
    MISFIRE,

    /** The shot fires with one shared off-course angular error and no target lock. */
    AIM_ASSIST_LOST,

    /** The thorns turn inward. Thorns. */
    THORNS_INWARD,

    /** A burst of mining fatigue, and the block survives. Efficiency. */
    MINING_FATIGUE,

    /** The drop is consumed — nothing falls. Fortune off a block, Looting off a mob. */
    CONSUME_DROP,

    /** The incoming hit lands unreduced. Protection. */
    UNREDUCED_HIT,

    /**
     * The item survives death and arrives at 10% maximum integrity with about 75% durability wear. Soulbound.
     *
     * <p><b>The user's own answer, and it is a better one than the obvious alternative.</b> "The item is lost"
     * would have made a backlashing Soulbound strictly worse than no Soulbound at all — the one row in the
     * table that punishes a player for having the enchantment rather than for leaning on it. Coming back spent
     * keeps the promise and charges for it: the item is there, and it is in the state the mod already has a
     * word for; the reviewed partial integrity and heavy wear impose a repair cost.
     *
     * <p>It is applied rather than merely named, so unlike {@link #CONSUME_DROP} this one does reach
     * {@link BacklashEffects}.
     */
    RETURNED_SPENT,

    /**
     * The heal reverses onto the wielder. Siphon.
     *
     * <p>The first of section 9's four, and they are a different kind of row from the thirteen above: each of
     * these is <b>the power inverted</b> rather than a consequence chosen for it. That is what earned them
     * their place in the spec, and it is also why their magnitudes scale with level and not with depth past
     * the cap — see {@link NativePowers}.
     */
    SIPHON_REVERSED,

    /** The echo lands on the wielder. Echo. */
    ECHO_INWARD,

    /** The chain earths through the wielder. Arcing. */
    ARC_EARTHED,

    /**
     * During Stasis cooldown, one safe nonfatal hit lands at 1.5 times its mitigated damage.
     *
     * <p><b>The second flavour that is not a thing done to the world but a change to an event</b>, like
     * {@link #UNREDUCED_HIT} beside it — and the two are close cousins: one stops armour's enchantments
     * helping, this one raises damage while the chest item's save is unavailable.
     */
    STASIS_FAILED,

    /**
     * Integrity drains double for that tick. Unbreaking, and section 7 calls it ironic.
     *
     * <p><b>The one flavour that is arithmetic rather than a thing done in the world</b>, which is why it is
     * resolved inside the roll instead of by whatever applies the others. Leaving it to the world layer would
     * mean the outcome reported one drain and the pool lost another.
     */
    DOUBLE_DRAIN,

    /** Incoming damage blinds the wearer briefly. Vision. */
    VISION_BLACKOUT,

    /** Airborn starts a shortened hover whose exit falls instead of restarting flight. */
    HOVER_LOST,

    /** First eligible Ricochet redirect fails and the impact proceeds normally. */
    RICOCHET_LOST,

    /** Shearing cuts the wielder for four health over ten seconds. Shepherd. */
    BLEED_SELF,

    /** Real ores remain visible, with one matching false outline on a solid non-ore block. */
    FALSE_ORE;

    /** One enchantment's row of the table: what its backlash does, and which uses it can happen on. */
    public record Effect(BacklashFlavour flavour, Set<BacklashAction> actions) {
        public Effect {
            actions = Set.copyOf(actions);
        }

        public boolean appliesTo(BacklashAction action) {
            return this.actions.contains(action);
        }
    }

    private static final Effect MELEE_STRIKE = new Effect(STRIKE_SELF, Set.of(BacklashAction.MELEE_ATTACK));

    /**
     * The table, keyed by full enchantment id.
     *
     * <p>Full id rather than the bare path, so another mod's {@code somemod:sharpness} cannot silently inherit
     * vanilla Sharpness' consequence.
     */
    private static final Map<String, Effect> TABLE = Map.ofEntries(
        Map.entry("aetherial:prospector", new Effect(FALSE_ORE, Set.of(BacklashAction.ORE_REVEAL))),
        Map.entry("aetherial:shepherd", new Effect(BLEED_SELF, Set.of(BacklashAction.SHEAR))),
        Map.entry("aetherial:airborn", new Effect(HOVER_LOST, Set.of(BacklashAction.HOVER))),
        Map.entry("minecraft:sharpness", MELEE_STRIKE),
        Map.entry("minecraft:smite", MELEE_STRIKE),
        Map.entry("minecraft:bane_of_arthropods", MELEE_STRIKE),
        Map.entry("minecraft:fire_aspect", new Effect(IGNITE_SELF, Set.of(BacklashAction.MELEE_ATTACK))),
        Map.entry("minecraft:knockback", new Effect(LAUNCH_SELF, Set.of(BacklashAction.MELEE_ATTACK))),
        Map.entry("minecraft:power", new Effect(MISFIRE, Set.of(BacklashAction.PROJECTILE_LOOSE))),
        Map.entry("minecraft:punch", new Effect(MISFIRE, Set.of(BacklashAction.PROJECTILE_LOOSE))),
        Map.entry("minecraft:thorns", new Effect(THORNS_INWARD, Set.of(BacklashAction.INCOMING_DAMAGE))),
        Map.entry("minecraft:efficiency", new Effect(MINING_FATIGUE, Set.of(BacklashAction.BLOCK_BREAK))),
        Map.entry("minecraft:fortune", new Effect(CONSUME_DROP, Set.of(BacklashAction.BLOCK_BREAK))),
        // Same consequence as Fortune, different action -- the drop Looting eats comes off a mob, and a mob is
        // killed by a swing. This pair is the reason the action is a property of the row rather than of the
        // flavour above it.
        Map.entry("minecraft:looting", new Effect(CONSUME_DROP, Set.of(BacklashAction.MELEE_ATTACK))),
        Map.entry("minecraft:protection", new Effect(UNREDUCED_HIT, Set.of(BacklashAction.INCOMING_DAMAGE))),
        // Section 9's four native powers and Vision. They sit in the same table as section 7's thirteen on
        // purpose: the roll asks one question -- what does this enchantment do when it turns -- and an
        // enchantment of ours that had to be looked up somewhere else would be an enchantment the roll could
        // forget about.
        Map.entry("aetherial:siphon", new Effect(SIPHON_REVERSED, Set.of(BacklashAction.MELEE_ATTACK))),
        Map.entry("aetherial:echo", new Effect(ECHO_INWARD, Set.of(BacklashAction.MELEE_ATTACK))),
        Map.entry("aetherial:arcing", new Effect(ARC_EARTHED, Set.of(BacklashAction.MELEE_ATTACK))),
        Map.entry("aetherial:stasis", new Effect(STASIS_FAILED, Set.of(BacklashAction.INCOMING_DAMAGE))),
        Map.entry("aetherial:vision", new Effect(VISION_BLACKOUT, Set.of(BacklashAction.INCOMING_DAMAGE))),
        Map.entry("aetherial:aim_assist", new Effect(AIM_ASSIST_LOST, Set.of(BacklashAction.PROJECTILE_LOOSE))),
        Map.entry("aetherial:ricochet", new Effect(RICOCHET_LOST, Set.of(BacklashAction.PROJECTILE_REDIRECT))),
        // Section 9's utility powers, and the two rows in this table that needed no new consequence at all.
        // Both are CONSUME_DROP on a block break -- the same row Fortune has -- which the user settled as a
        // slip: the block survives, its progress is lost, the tool takes a cooldown. That is exactly what
        // "the vein is consumed, nothing drops" means once section 8's rule that the block does not break is
        // kept, and it is the reason section 9 says the backlash is what earns these two their place.
        Map.entry("aetherial:vein_mining", new Effect(CONSUME_DROP, Set.of(BacklashAction.BLOCK_BREAK))),
        Map.entry("aetherial:auto_smelt", new Effect(CONSUME_DROP, Set.of(BacklashAction.BLOCK_BREAK))),
        // Timber's level V, the only level past its cap. The same slip again: the log stays, the swing is lost,
        // and so no tree falls -- which is what "the fell is consumed" comes to once a backlash fizzles the break.
        Map.entry("aetherial:timber", new Effect(CONSUME_DROP, Set.of(BacklashAction.BLOCK_BREAK))),
        // The only row on ON_DEATH, and the only utility power whose backlash is a thing done rather than a
        // thing withheld. See the flavour: the item comes back, and it comes back spent.
        Map.entry("aetherial:soulbound", new Effect(RETURNED_SPENT, Set.of(BacklashAction.ON_DEATH))),
        // Every item use, because Unbreaking is on everything and its consequence is a multiplier rather
        // than an event. A later projectile redirect is an arrow impact, not another use of its bow.
        // An arrow impact is not another use of the bow: only Ricochet rolls at this new action.
        Map.entry("minecraft:unbreaking", new Effect(DOUBLE_DRAIN, Set.of(
            BacklashAction.MELEE_ATTACK, BacklashAction.PROJECTILE_LOOSE, BacklashAction.BLOCK_BREAK,
            BacklashAction.INCOMING_DAMAGE, BacklashAction.ON_DEATH, BacklashAction.HOVER, BacklashAction.SHEAR))));

    /** This enchantment's row, or empty when nothing in the table claims it. */
    public static Optional<Effect> forEnchantment(String enchantmentId) {
        return Optional.ofNullable(TABLE.get(enchantmentId));
    }

    /**
     * Whether this enchantment's backlash belongs to this use at all.
     *
     * <p><b>An enchantment with no row answers {@code false} for every action</b>, and that is the safe
     * direction rather than an oversight. An enchantment this mod has not written a consequence for is one it
     * cannot explain to a player, and fizzling somebody's swing with no explanation is worse than not fizzling
     * it. It also means a datapack that files a ceiling for an enchantment the table has never heard of extends
     * it without making it dangerous, which is the same direction {@link BacklashTiming#DEFAULT} chose.
     */
    public static boolean appliesTo(String enchantmentId, BacklashAction action) {
        Effect effect = TABLE.get(enchantmentId);
        return effect != null && effect.appliesTo(action);
    }

    /** Every enchantment id the table carries. For the coverage test, and for datapack-facing diagnostics. */
    public static Set<String> covered() {
        return TABLE.keySet();
    }
}
