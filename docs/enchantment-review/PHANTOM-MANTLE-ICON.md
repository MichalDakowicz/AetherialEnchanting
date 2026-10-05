# Phantom Mantle inventory wing alignment

## Change plan - 2026-10-03

- Goal: remove the first visible horizontal row of the inventory Elytra underlay and move the remaining
  wings down one native 16x16 pixel, as requested in this chat.
- Base: `feat/enchantment-particle-identities` at `1c6e912`; branch `fix/phantom-mantle-icon-offset`.
- Scope: `PhantomMantleIcon`, a client render-state accessor, mixin registration, deterministic preview tool,
  this note, the core-power inventory specification and verified project API notes.
- Decisions: adjust only the newly appended GUI wing geometry. Keep vanilla healthy/broken model selection,
  resource-pack texture lookup, the foreground chestplate and its tint/glint, and the worn wing model.
  The pinned vanilla wing art first becomes visible at texture row 2; crop that visible row, not empty row 0.
  Related completed subsystem entry: Cellar `97b5be4f`.
- Validation: regenerate and inspect native-pixel comparisons for healthy/broken wings and representative
  chestplates; compile and run the existing unit suite with `gradlew build`. Live client appearance remains
  a client check. No gameplay changes require new world fixtures.
- Intended commit: `Align Phantom Mantle inventory wings below the chestplate`.

## Result and validation

Only copied underlay quads move down 1/16 of an item model. Generated sprite geometry is clipped at the
first visible row plus one native pixel, with matching UV interpolation; shared vanilla quads remain intact.
Resource-pack generated textures retain their live artwork, including animated alpha bounds. Arbitrary
3D replacement geometry receives the offset without applying the flat sprite crop assumption.

`tools/preview_mantle_icon.py` verifies every output pixel against the pinned healthy/broken sprites and
generates [the before/after sheet](art/phantom-mantle-icon.png) by integer nearest-neighbor enlargement.
The sheet is a flat texture composition, not a Minecraft screenshot. `gradlew build` passed, including
the existing 586 unit tests. Final client rendering remains a visual check.
