package aetherial.ritual;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import aetherial.ritual.EnchantmentEffects.Shape;
import aetherial.ritual.RitualChoreography.Brush;

/** Explicit power identities; geometry variants describe the power, never its registry hash. */
public enum RitualMotif {
    NONE("", Shape.NONE, 0xFFF0BA, 0, Brush.SPARK),
    FIRE_ASPECT("minecraft:fire_aspect", Shape.FIRE, 0xFF943C, 0, Brush.FLAME),
    FLAME("minecraft:flame", Shape.ARROW, 0xFFB14C, 0, Brush.FLAME),
    PROTECTION("minecraft:protection", Shape.SHIELD, 0x80F0DF, 0, Brush.SPARK),
    FIRE_PROTECTION("minecraft:fire_protection", Shape.SHIELD, 0xF8D992, 1, Brush.FLAME),
    BLAST_PROTECTION("minecraft:blast_protection", Shape.SHIELD, 0xEBC48B, 2, Brush.CRIT),
    PROJECTILE_PROTECTION("minecraft:projectile_protection", Shape.SHIELD, 0xB4DFFF, 3, Brush.CRIT),
    SHARPNESS("minecraft:sharpness", Shape.SLASH, 0xEBF5FF, 0, Brush.CRIT),
    SMITE("minecraft:smite", Shape.CROSS, 0xFFF2AC, 0, Brush.SOUL),
    BANE("minecraft:bane_of_arthropods", Shape.WEB, 0xC4E991, 0, Brush.SPARK),
    KNOCKBACK("minecraft:knockback", Shape.WAVE, 0xFFD590, 0, Brush.CRIT),
    SWEEPING("minecraft:sweeping_edge", Shape.SLASH, 0xC9E9FF, 1, Brush.CRIT),
    FEATHER_FALLING("minecraft:feather_falling", Shape.FEATHER, 0xE3F5FF, 0, Brush.SNOW),
    THORNS("minecraft:thorns", Shape.THORNS, 0xA4D68A, 0, Brush.SPARK),
    FROST("minecraft:frost_walker", Shape.CRYSTAL, 0x86CDFF, 0, Brush.SNOW),
    AQUA_AFFINITY("minecraft:aqua_affinity", Shape.WATER, 0x64DDFF, 0, Brush.SPLASH),
    RESPIRATION("minecraft:respiration", Shape.BUBBLES, 0x9CEBFF, 0, Brush.NAUTILUS),
    DEPTH_STRIDER("minecraft:depth_strider", Shape.WATER, 0x55BBD9, 1, Brush.SPLASH),
    SOUL_SPEED("minecraft:soul_speed", Shape.SPEED, 0x68E4D9, 0, Brush.SOUL),
    SWIFT_SNEAK("minecraft:swift_sneak", Shape.SPEED, 0x91BCCC, 1, Brush.SPARK),
    EFFICIENCY("minecraft:efficiency", Shape.GEAR, 0xFFE1A1, 0, Brush.SCRAPE),
    SILK_TOUCH("minecraft:silk_touch", Shape.WEAVE, 0xE2E9FF, 0, Brush.SPARK),
    FORTUNE("minecraft:fortune", Shape.GEMS, 0x81EFCD, 0, Brush.WAX),
    LOOTING("minecraft:looting", Shape.COINS, 0xFFCE66, 0, Brush.WAX),
    MENDING("minecraft:mending", Shape.WEAVE, 0x9EF5A4, 1, Brush.COMPOSTER),
    UNBREAKING("minecraft:unbreaking", Shape.SHELL, 0xB8D3FA, 0, Brush.SCRAPE),
    POWER("minecraft:power", Shape.ARROW, 0xFFE6A7, 1, Brush.CRIT),
    PUNCH("minecraft:punch", Shape.WAVE, 0xF5AD71, 1, Brush.CRIT),
    INFINITY("minecraft:infinity", Shape.EIGHT, 0x99D8FF, 0, Brush.ENCHANT),
    MULTISHOT("minecraft:multishot", Shape.ARROW, 0xDED2FF, 2, Brush.CRIT),
    PIERCING("minecraft:piercing", Shape.ARROW, 0xC3E9F0, 3, Brush.CRIT),
    QUICK_CHARGE("minecraft:quick_charge", Shape.GEAR, 0xFFDA73, 1, Brush.ELECTRIC),
    CHANNELING("minecraft:channeling", Shape.LIGHTNING, 0xE5F5FF, 1, Brush.ELECTRIC),
    RIPTIDE("minecraft:riptide", Shape.WATER, 0x63E8EB, 2, Brush.SPLASH),
    LOYALTY("minecraft:loyalty", Shape.RETURN, 0xB6D7FF, 0, Brush.SPARK),
    IMPALING("minecraft:impaling", Shape.TRIDENT, 0x6DD5E3, 0, Brush.SPLASH),
    LUCK_OF_THE_SEA("minecraft:luck_of_the_sea", Shape.SHELL, 0xC4F7ED, 1, Brush.NAUTILUS),
    LURE("minecraft:lure", Shape.HOOK, 0x8FD7EB, 0, Brush.SPLASH),
    DENSITY("minecraft:density", Shape.WEIGHT, 0xCBD0DD, 0, Brush.CRIT),
    BREACH("minecraft:breach", Shape.CRACK, 0xFFAE80, 0, Brush.SCRAPE),
    WIND_BURST("minecraft:wind_burst", Shape.WAVE, 0xD8F4FF, 2, Brush.SPARK),
    LUNGE("minecraft:lunge", Shape.ARROW, 0xFCDBB5, 4, Brush.CRIT),
    BINDING("minecraft:binding_curse", Shape.CHAINS, 0xCD9298, 0, Brush.SOUL),
    VANISHING("minecraft:vanishing_curse", Shape.DUSK, 0x8BA5C4, 0, Brush.ASH),
    FORGE("aetherial:auto_smelt", Shape.FIRE, 0xFFC15C, 1, Brush.FLAME),
    SURGE("aetherial:arcing", Shape.LIGHTNING, 0x74F5DA, 0, Brush.ELECTRIC),
    WINGS("aetherial:phantom_mantle", Shape.WINGS, 0x86CDFF, 0, Brush.SNOW),
    STILLNESS("aetherial:stasis", Shape.CLOCK, 0xFFF0BA, 0, Brush.GLYPH),
    SOUL("aetherial:soulbound", Shape.EIGHT, 0x74F5DA, 1, Brush.SOUL),
    VERDANT("aetherial:renewal", Shape.ROOTS, 0xB2F28F, 0, Brush.COMPOSTER),
    ECHO("aetherial:echo", Shape.WAVE, 0x86CDFF, 3, Brush.SPARK),
    GROUNDING("aetherial:grounding", Shape.ROOTS, 0xD3C89A, 1, Brush.SCRAPE),
    SIPHON("aetherial:siphon", Shape.EIGHT, 0xEC8C9E, 2, Brush.HEART),
    AIRBORN("aetherial:airborn", Shape.FEATHER, 0xABEBFF, 1, Brush.SPARK),
    WINDBREAKER("aetherial:windbreaker", Shape.WAVE, 0x93DBF0, 4, Brush.SPARK),
    ROCKETEER("aetherial:rocketeer", Shape.FIRE, 0xFFE0A0, 2, Brush.FLAME),
    VEIN_MINING("aetherial:vein_mining", Shape.CRACK, 0x86EDD0, 1, Brush.SCRAPE),
    VISION("aetherial:vision", Shape.EYE, 0xB4F3DC, 0, Brush.GLYPH),
    HIGHSTEP("aetherial:highstep", Shape.STAIRS, 0xEFDBAA, 0, Brush.SPARK),
    EMBERWALK("aetherial:emberwalk", Shape.FOOTSTEPS, 0xFFAE63, 0, Brush.FLAME),
    POWDERSTEP("aetherial:powderstep", Shape.FOOTSTEPS, 0xE2F4FF, 1, Brush.SNOW),
    LIGHTFOOT("aetherial:lightfoot", Shape.FOOTSTEPS, 0xBAEAD6, 2, Brush.SPARK),
    FROSTBITE("aetherial:frostbite", Shape.CRYSTAL, 0xA0E8FF, 1, Brush.SNOW),
    LIGHTNING_STRIKE("aetherial:lightning_strike", Shape.LIGHTNING, 0xDCEAFF, 3, Brush.ELECTRIC),
    STONECRUSHER("aetherial:stonecrusher", Shape.HAMMER, 0xB6A6CC, 0, Brush.SCRAPE),
    INSIGHT("aetherial:insight", Shape.INSIGHT, 0xA9ED87, 0, Brush.ENCHANT),
    STABLE_FOOTING("aetherial:stable_footing", Shape.FOOTSTEPS, 0xC1B2A0, 3, Brush.SCRAPE),
    SILENT_STEP("aetherial:silent_step", Shape.SILENCE, 0x869CBF, 0, Brush.SCULK_POP),
    CURATOR("aetherial:curator", Shape.BRUSH, 0xDBBD82, 0, Brush.SCRAPE),
    SHEPHERD("aetherial:shepherd", Shape.SHEARS, 0xE8DCC5, 0, Brush.SCRAPE),
    CLEARSTRIKE("aetherial:clearstrike", Shape.SLASH, 0xA7E282, 2, Brush.SPARK),
    QUICKSTRIPPER("aetherial:quickstripper", Shape.STRIP, 0xC9915D, 0, Brush.SCRAPE),
    MAGNET("aetherial:magnet", Shape.MAGNET, 0xDB879D, 0, Brush.ENCHANT),
    PROSPECTOR("aetherial:prospector", Shape.CRYSTAL, 0xFFE38E, 2, Brush.SPARK),
    SIFTING("aetherial:sifting", Shape.SIFT, 0xDECC98, 0, Brush.SCRAPE),
    STAGGER("aetherial:stagger", Shape.STAGGER, 0xCBB0D4, 0, Brush.SPARK),
    TAMED_FLAME("aetherial:tamed_flame", Shape.FIRE, 0xFFD074, 3, Brush.FLAME),
    LONGREACH("aetherial:longreach", Shape.REACH, 0xD4BCFF, 0, Brush.GLYPH),
    CLIMBER("aetherial:climber", Shape.LADDER, 0x9FDAAE, 0, Brush.SPARK),
    PILFER("aetherial:pilfer", Shape.COINS, 0xF0C066, 1, Brush.WAX),
    PULLBACK("aetherial:pullback", Shape.RETURN, 0xE2C69C, 1, Brush.SPARK),
    AIM_ASSIST("aetherial:aim_assist", Shape.TARGET, 0xB5F7C7, 0, Brush.GLYPH),
    BUBBLESTREAM("aetherial:bubblestream", Shape.BUBBLES, 0x7EE1FF, 1, Brush.NAUTILUS),
    AUTOLOADER("aetherial:autoloader", Shape.GEAR, 0xEBBD8D, 2, Brush.SCRAPE),
    RECALL("aetherial:recall", Shape.RETURN, 0xABCDF4, 2, Brush.SPARK),
    PEARLSHOT("aetherial:pearlshot", Shape.PORTAL, 0x79DFC7, 0, Brush.GLYPH),
    RICOCHET("aetherial:ricochet", Shape.BOUNCE, 0xE9D7FF, 0, Brush.CRIT),
    LANDMARK("aetherial:landmark", Shape.TARGET, 0xFFD489, 1, Brush.GLYPH),
    SUSPEND("aetherial:suspend", Shape.CLOCK, 0xB5DDFF, 1, Brush.SPARK),
    CINDERLINE("aetherial:cinderline", Shape.HOOK, 0xFFA763, 1, Brush.FLAME),
    WRANGLER("aetherial:wrangler", Shape.HOOK, 0xDCC58B, 2, Brush.SPARK),
    DOUBLE_HOOK("aetherial:double_hook", Shape.HOOK, 0xC4E6F5, 3, Brush.SPLASH),
    FURROW("aetherial:furrow", Shape.FURROWS, 0xCFB17A, 0, Brush.SCRAPE),
    REPLANTER("aetherial:replanter", Shape.SEEDS, 0x9FEB94, 0, Brush.COMPOSTER),
    TIMBER("aetherial:timber", Shape.TREE, 0xACD38C, 0, Brush.SPORE),
    HARVESTER("aetherial:harvester", Shape.FURROWS, 0xF2DB88, 1, Brush.COMPOSTER),
    FRAGILITY("aetherial:curse_of_fragility", Shape.CRACK, 0xD6ABB9, 2, Brush.SCRAPE),
    SLIPPERY_HANDS("aetherial:curse_of_slippery_hands", Shape.RETURN, 0x9DBFBC, 3, Brush.SPARK),
    RISEN("aetherial:curse_of_the_risen", Shape.ROOTS, 0x9ACBC0, 2, Brush.SOUL),
    VOLATILITY("aetherial:curse_of_volatility", Shape.LIGHTNING, 0xFCA195, 2, Brush.ELECTRIC),
    BURDEN("aetherial:curse_of_burden", Shape.WEIGHT, 0xB0A7C3, 1, Brush.SPARK),
    OVERREACH("aetherial:curse_of_overreach", Shape.REACH, 0xDDA0A4, 1, Brush.SMOKE),
    DUSK("aetherial:curse_of_dusk", Shape.DUSK, 0x9AABD5, 1, Brush.ASH);

    private static final Map<String, RitualMotif> BY_ID = Arrays.stream(values())
        .filter(motif -> motif != NONE).collect(Collectors.toUnmodifiableMap(RitualMotif::id, Function.identity()));
    private final String id;
    private final Shape shape;
    private final int color;
    private final int variant;
    private final Brush accent;

    RitualMotif(String id, Shape shape, int color, int variant, Brush accent) {
        this.id = id;
        this.shape = shape;
        this.color = color;
        this.variant = variant;
        this.accent = accent;
    }

    public String id() { return this.id; }
    public Shape shape() { return this.shape; }
    public int color() { return this.color; }
    public int variant() { return this.variant; }
    public Brush accent() { return this.accent; }

    public static RitualMotif forEnchantment(String id) { return BY_ID.getOrDefault(id, NONE); }

    public static List<RitualMotif> selection(List<String> ids) {
        return ids.stream().distinct().sorted().map(RitualMotif::forEnchantment).toList();
    }

    /** A single pass through selected powers, with first/last held through ignition/gathering. */
    public static RitualMotif active(List<RitualMotif> motifs, double progress) {
        if (motifs.isEmpty()) return NONE;
        double work = Math.clamp((progress - .18) / .60, 0, 1);
        return motifs.get(Math.min(motifs.size() - 1, (int) (work * motifs.size())));
    }
}
