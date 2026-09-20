package aetherial.registry;

import net.neoforged.neoforge.registries.DeferredRegister;
import aetherial.AetherialEnchanting;

/**
 * Item registry.
 *
 * <p>Empty so far, and that is the point of the base layer: the register exists, it is attached to the bus, and
 * the creative tab already reads from it, so the first item costs one line here and nothing anywhere else.
 *
 * <p>Everything registered here shows up in the mod's creative tab automatically, because
 * {@link AeCreativeTab} is fed from {@link #ITEMS}'s entry list rather than from a hand-maintained second list.
 */
public final class AeItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(AetherialEnchanting.MOD_ID);

    private AeItems() {}
}
