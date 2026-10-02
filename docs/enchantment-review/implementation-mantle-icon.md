# Phantom Mantle inventory icon plan

Goal: automatically draw the bonded elytra behind a Phantom Mantle chestplate in inventory GUI slots, preserving the chestplate's live item model, color, trim, glint, and model supplied by resource packs or mods. Show the layer only for a chestplate with both the Phantom Mantle enchantment and its bound wing-wear component.

Scope: new client rendering helper and a client-only hook or mixin in new files; main integration adds any event or mixin registration. No replacement of vanilla assets, item models, registries, or world and hand rendering. Reuse vanilla's existing 16px elytra item art; add no raster source.

Validation: inspect pinned Minecraft 26.2 renderer signatures and model definition, verify conditions with focused code tests where practical, then compile and check inventory, tooltip/drag, armor trims, dyed/modded chestplates, unbound/exhausted wings, and other display contexts in the main client integration. Main integration owns Gradle and commits.

Base: `feat/reviewed-enchants-runes-artifacts` working tree. Intended commit: `feat: show Phantom Mantle wings in inventory icon` as part of main integration.

Pinned 26.2 API facts: `ItemModelResolver.updateForTopItem(ItemStackRenderState, ItemStack, ItemDisplayContext, Level, ItemOwner, int)` clears output, sets its display context, then calls public `appendItemLayers(...)`. `ItemStackRenderState.submit` submits appended layers in order. Vanilla's `elytra` item definition selects `item/elytra_broken` through `minecraft:broken`; both models are generated from the vanilla 16px item sprites. The native elytra silhouette extends beyond a vanilla chestplate at the shoulder gap and side edges, so the underlay remains visible without enlarging either source. These facts were verified against `build/moddev/artifacts/minecraft-patched-26.2.0.63-sources.jar`.
