package aetherial.ritual;

/** Presentation identities are independent of the six server transactions. */
public enum RitualScene {
    GLYPH_LOOM, LIVING_FOLIO, UNBINDING_THREAD, BORROWED_CROWN, CROWN_SUNDERING,
    WARDED_SEVERANCE, STITCHWORK, SEALED_CONSTELLATION, RUNE_WEAVING;

    public static RitualScene forKind(RitualKind kind) {
        return switch (kind) {
            case EXTRACTION -> UNBINDING_THREAD;
            case OVER_CAP_EXTRACTION -> CROWN_SUNDERING;
            case CURSE_REMOVAL -> WARDED_SEVERANCE;
            case INSCRIPTION -> GLYPH_LOOM;
            case REPAIR -> STITCHWORK;
            case ENCHANTING -> SEALED_CONSTELLATION;
        };
    }

}
