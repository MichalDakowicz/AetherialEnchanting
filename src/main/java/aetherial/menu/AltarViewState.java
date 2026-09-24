package aetherial.menu;

import aetherial.enchant.AeInscription;

/** The small piece of navigation state that belongs to one altar rather than one screen instance. */
public record AltarViewState(AltarLayout.Page page, String enchantmentId, int level,
                             AeInscription.Source source) {
    public static final AltarViewState DEFAULT = new AltarViewState(
        AltarLayout.Page.ROOM, "", 1, AeInscription.Source.CRAFT);

    public AltarViewState {
        page = page == null ? AltarLayout.Page.ROOM : page;
        enchantmentId = enchantmentId == null ? "" : enchantmentId;
        level = Math.clamp(level, 1, 255);
        source = source == null ? AeInscription.Source.CRAFT : source;
    }
}
