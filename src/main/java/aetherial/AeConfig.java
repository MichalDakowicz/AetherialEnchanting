package aetherial;

import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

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
     * Registers the spec against the mod container.
     *
     * <p>Called from the constructor rather than an event listener because a spec has to exist before the
     * config file is read, and that happens during loading well before any bus this mod listens on fires.
     */
    public static void register(ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, SPEC);
    }
}
