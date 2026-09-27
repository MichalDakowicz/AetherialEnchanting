package aetherial.enchant;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.entity.projectile.FishingHook;

/** Server-side link between a cast's primary bobber and its second independent bobber. */
public interface AeDoubleHook {
    void aetherial$setCompanion(@Nullable FishingHook companion);

    @Nullable FishingHook aetherial$getCompanion();

    boolean aetherial$hasBite();
}
