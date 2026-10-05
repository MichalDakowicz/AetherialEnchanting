package aetherial;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

import aetherial.curse.CurseRemoval;
import aetherial.enchant.FrostbiteRules;

/**
 * The mod's configuration — the first of it, and deliberately small.
 *
 * <p><b>Why this exists at all.</b> Two things in the spec were promised a config key long before one was
 * built: section 6's permanent curse lock, which is the harshest outcome anywhere in the mod and was declared
 * disablable as a requirement rather than a courtesy, and this — Grounding at its ceiling cancelling backlash
 * outright. This class is the spine both hang off, so the second key does not have to reinvent the first.
 *
 * <p><b>{@link ModConfig.Type#SERVER} rather than {@code COMMON} or {@code CLIENT}</b>, and that is forced.
 * Every value here changes what a use of an item does, so it has to be the world's answer and not the
 * player's: two players on one server disagreeing about whether an item can backlash would be a desync of the
 * only kind this mod can produce. A server config is also synced to connecting clients, which the lookup
 * screen of section 15 genuinely needs — it states odds, and a client computing them from its own defaults
 * would confidently show a player numbers the server was never going to roll.
 *
 * <p><b>Read live, not snapshotted.</b> §9 of the workspace API notes records that {@code ConfigValue#get()}
 * caches until a reload clears it, so a hot path may call it directly; holding a copy here would instead mean
 * a {@code /reload} changed the file and not the game, which is the bug the caching exists to make
 * unnecessary.
 *
 * <p><b>No {@code defineInList} anywhere in this file, ever.</b> §16 of the workspace API notes: its validator
 * is {@code acceptableValues::contains}, {@code correct()} passes {@code null} for a key the file on disk does
 * not have yet, and {@code List.of(...).contains(null)} throws — so adding such a key crashes every world that
 * was saved before it existed. {@code define} and {@code defineInRange} are both null-safe by contrast.
 */
public final class AeConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    /**
     * Whether Grounding at the level where its curve reaches zero cancels backlash outright.
     *
     * <p><b>Default true, which is a decision and not an accident.</b> It makes immunity the mod's shipped
     * stance rather than an accommodation, and the key exists for servers that want
     * {@link aetherial.enchant.BacklashChance#MIN_GROUNDING_FACTOR} back — the older rule, under which the
     * loan is always owed and no amount of Grounding ever buys silence.
     *
     * <p>Turning it off does not disable Grounding or change any other number: the stabiliser still takes its
     * quarter of the danger per level, and the only difference is that the last quarter clamps to a tenth
     * instead of reaching nothing. So a world can be flipped either way at any point without an item on it
     * becoming invalid, which is the property that made a config key the right shape for this rather than a
     * datapack entry.
     */
    public static final ModConfigSpec.BooleanValue FULL_GROUNDING_CANCELS_BACKLASH = BUILDER
        .comment(
            "Whether Grounding at its ceiling cancels backlash outright on items whose integrity pool still",
            "has something in it. A dry pool keeps a small residual chance either way, so an item can always",
            "still turn on you. Set false to restore the older rule, where the deepest Grounding leaves a",
            "tenth of the danger rather than none of it."
        )
        .define("full_grounding_cancels_backlash", true);

    /**
     * Whether a failed curse purge can lock the curse onto the item for ever.
     *
     * <p><b>Default true, and the class javadoc above has been promising this key since it was written.</b>
     * Section 6 calls the lock the harshest outcome anywhere in the mod and says so deliberately — a curse
     * should be something a player is genuinely afraid of rather than a chore with a known price — and in the
     * same breath makes it disablable, because not every server or player wants a permanent-loss outcome and
     * this one is severe enough that forcing it would cost the mod users.
     *
     * <p>Turning it off changes nothing else about the ritual: it still fails at the same rate, a failure still
     * keeps the price, and the Warding Obelisk still buys better odds. So a world can be flipped either way at
     * any point without an item on it becoming invalid — and a curse already locked stays locked, because the
     * component is a record of something that happened rather than a rule being applied.
     */
    public static final ModConfigSpec.BooleanValue PERMANENT_CURSE_LOCK = BUILDER
        .comment(
            "Whether a failed curse purge at the altar can lock that curse onto the item permanently, so that",
            "no further ritual will ever remove it. Warding Obelisks cut the chance. Set false for a world",
            "where a failed purge only ever costs the price. Curses already locked stay locked either way."
        )
        .define("permanent_curse_lock", true);

    /**
     * How often a <b>failed</b> curse purge locks the curse on, before Warding Obelisks cut it.
     *
     * <p><b>A second key beside {@link #PERMANENT_CURSE_LOCK} rather than a replacement for it</b>, and the two
     * are not the same question. The boolean is <i>should this outcome exist in my world at all</i>, which is
     * what section 6 requires a server to be able to answer; this is <i>how rare should it be</i>, which is a
     * tuning dial. Folding them into one number would have meant a server owner turning the feature off by
     * finding and trusting a zero, and a zero in a tuning field reads as "unset" to everyone who did not write
     * it.
     *
     * <p><b>It is the conditional chance, not the one the GUI shows.</b> The lock is rolled only on a purge
     * that has already failed, so the chance of <i>committing</i> a purge and losing the curse for ever is this
     * multiplied by the failure chance — at the default, and one Obelisk, about a tenth of a per cent. The GUI
     * states that product, because that is the number a player is being asked to accept.
     *
     * <p>Ranged rather than free, because a probability outside zero-to-one is not a tuning choice but a bug,
     * and a config value must never be able to make a world behave in a way no code path was written for.
     */
    public static final ModConfigSpec.DoubleValue CURSE_LOCK_CHANCE = BUILDER
        .comment(
            "How often a FAILED curse purge locks the curse onto the item for ever, before Warding Obelisks",
            "cut it. This is the chance given a failure, not the chance of committing a purge and losing the",
            "curse -- the altar shows that product, which at the default and one Obelisk is about 0.1%.",
            "Set permanent_curse_lock to false to turn the outcome off entirely rather than setting this to 0."
        )
        .defineInRange("curse_lock_chance", CurseRemoval.BASE_LOCK, 0.0, 1.0);

    // These world-owned values are read on each Frostbite hit. The defaults mirror the approved tier curve,
    // while servers can tune the combat window without changing enchantment data or touching existing items.
    public static final ModConfigSpec.DoubleValue FROSTBITE_SLOW_I = BUILDER
        .comment("Frostbite I movement slow as a fraction.")
        .defineInRange("frostbite_slow_i", FrostbiteRules.DEFAULT_SLOW_I, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue FROSTBITE_SLOW_II = BUILDER
        .comment("Frostbite II movement slow as a fraction.")
        .defineInRange("frostbite_slow_ii", FrostbiteRules.DEFAULT_SLOW_II, 0.0, 1.0);
    public static final ModConfigSpec.DoubleValue FROSTBITE_SLOW_III = BUILDER
        .comment("Frostbite III movement slow as a fraction.")
        .defineInRange("frostbite_slow_iii", FrostbiteRules.DEFAULT_SLOW_III, 0.0, 1.0);
    public static final ModConfigSpec.IntValue FROSTBITE_SLOW_TICKS = BUILDER
        .comment("How many ticks Frostbite slows a struck target.")
        .defineInRange("frostbite_slow_ticks", FrostbiteRules.DEFAULT_SLOW_TICKS, 1, 1200);
    public static final ModConfigSpec.DoubleValue FROSTBITE_FREEZE_CHANCE = BUILDER
        .comment("Chance per successful Frostbite III melee hit to freeze a non-boss target.")
        .defineInRange("frostbite_freeze_chance", FrostbiteRules.DEFAULT_FREEZE_CHANCE, 0.0, 1.0);
    public static final ModConfigSpec.IntValue FROSTBITE_FREEZE_TICKS = BUILDER
        .comment("How many ticks a Frostbite III freeze lasts without a shatter.")
        .defineInRange("frostbite_freeze_ticks", FrostbiteRules.DEFAULT_FREEZE_TICKS, 1, 1200);
    public static final ModConfigSpec.DoubleValue FROSTBITE_SHATTER_DAMAGE = BUILDER
        .comment("Additional raw damage dealt to the frozen target by the next successful melee hit.")
        .defineInRange("frostbite_shatter_damage", (double) FrostbiteRules.DEFAULT_SHATTER_DAMAGE, 0.0, 100.0);
    public static final ModConfigSpec.DoubleValue FROSTBITE_SHARD_DAMAGE = BUILDER
        .comment("Raw damage dealt when a physical Frostbite ice shard hits an enemy.")
        .defineInRange("frostbite_shard_damage", (double) FrostbiteRules.DEFAULT_SHARD_DAMAGE, 0.0, 100.0);
    public static final ModConfigSpec.DoubleValue FROSTBITE_SHARD_RADIUS = BUILDER
        .comment("Distance in blocks from the shattered target reached by ice shards.")
        .defineInRange("frostbite_shard_radius", FrostbiteRules.DEFAULT_SHARD_RADIUS, 0.0, 32.0);

    public static final ModConfigSpec.DoubleValue STONECRUSHER_SPEED_I = BUILDER
        .comment("Stonecrusher I mining speed multiplier for correctly harvested blocks with hardness at least 20.")
        .defineInRange("stonecrusher_speed_i", 2.0, 1.0, 16.0);
    public static final ModConfigSpec.DoubleValue STONECRUSHER_SPEED_II = BUILDER
        .comment("Stonecrusher II hard-block mining speed multiplier.")
        .defineInRange("stonecrusher_speed_ii", 3.0, 1.0, 16.0);
    public static final ModConfigSpec.DoubleValue STONECRUSHER_SPEED_III = BUILDER
        .comment("Stonecrusher III hard-block mining speed multiplier.")
        .defineInRange("stonecrusher_speed_iii", 4.0, 1.0, 16.0);

    public static double stonecrusherMultiplier(int level) {
        return switch (level) {
            case 1 -> STONECRUSHER_SPEED_I.get();
            case 2 -> STONECRUSHER_SPEED_II.get();
            default -> level >= 3 ? STONECRUSHER_SPEED_III.get() : 1.0;
        };
    }

    public static final ModConfigSpec.DoubleValue INSIGHT_BONUS_I = BUILDER
        .comment("Insight I extra mob XP fraction on a direct killing blow with at least 90% melee charge.")
        .defineInRange("insight_bonus_i", 0.25, 0.0, 10.0);
    public static final ModConfigSpec.DoubleValue INSIGHT_BONUS_II = BUILDER
        .comment("Insight II extra mob XP fraction.")
        .defineInRange("insight_bonus_ii", 0.50, 0.0, 10.0);
    public static final ModConfigSpec.DoubleValue INSIGHT_BONUS_III = BUILDER
        .comment("Insight III extra mob XP fraction.")
        .defineInRange("insight_bonus_iii", 0.75, 0.0, 10.0);

    public static double insightBonus(int level) {
        return switch (level) {
            case 1 -> INSIGHT_BONUS_I.get();
            case 2 -> INSIGHT_BONUS_II.get();
            default -> level >= 3 ? INSIGHT_BONUS_III.get() : 0.0;
        };
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private AeConfig() {}

    /**
     * The live value, as the plain boolean the game-free classes want.
     *
     * <p>Exists so that {@link aetherial.enchant.BacklashChance} can stay free of {@code net.minecraft} and of
     * NeoForge both — it takes the flag as an argument and never learns where it came from. That is the same
     * separation the workspace rule asks for and the reason the curve is unit-testable against both settings
     * without a game: a test passes {@code false} where the world passes this.
     */
    public static boolean fullGroundingCancelsBacklash() {
        return FULL_GROUNDING_CANCELS_BACKLASH.get();
    }

    /**
     * The live value, as the plain boolean the game-free classes want.
     *
     * <p>Read at the moment the roll is taken rather than snapshotted, for the reason the class javadoc gives:
     * {@code ConfigValue#get()} already caches until a reload clears it, so holding a copy here would mean a
     * {@code /reload} changed the file and not the game.
     */
    public static boolean permanentCurseLock() {
        return PERMANENT_CURSE_LOCK.get();
    }

    /**
     * The live value, as the plain double the game-free curve wants.
     *
     * <p>Exists so {@link CurseRemoval} can stay free of {@code net.minecraft} and of NeoForge both — it takes
     * the base as an argument and never learns where it came from, which is the same arrangement
     * {@code BacklashChance} has with Grounding's flag and the reason both unit-test without a game.
     */
    public static double curseLockChance() {
        return CURSE_LOCK_CHANCE.get();
    }

    /**
     * Registers the spec against the mod container.
     *
     * <p>Called from the constructor rather than an event listener because a spec has to exist before the
     * config file is read, and that happens during loading well before any bus this mod listens on fires.
     */
    public static void register(ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, SPEC);
    }
}
