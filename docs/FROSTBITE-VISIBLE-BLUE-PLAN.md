# Frostbite visible-blue correction — 2026-10-05

Goal: correct the user's report that affected mobs barely become blue. Keep gradual buildup, stronger
full-freeze feedback, all-mob state, native textures/models, transparency, lethal shatter and physical shards.

Branch: `fix/frostbite-visible-blue`, based on local main `da122d3`. Cellar `a3b948aa` reopened for this
explicit visual correction. Minecraft is closed; verify that again before any build or deployment.

Confirmed limitation: vertex tint multiplies the original texture RGB. Pale blue cannot turn a green/brown
texel blue or brighten dark spider pixels. The pinned native `entity.fsh` instead blends its overlay RGB
into the sampled color and preserves texture alpha. `entity.vsh` fetches overlay texels by integer UV.

Use a deterministic extra palette in the native overlay atlas, leaving all original 16 rows intact. Compose
frost blue with native red hurt and white-flash overlays, so repeated hits do not suppress frost feedback.
Reserve one normal row, one hurt row and 15 white-flash rows. Extend runtime atlas height from 16 to 33;
draw the original model once with new overlay coordinates. Do not add geometry, ice-block textures or shaders.

Files: `FrostbiteColors`, its tests, `FrostbiteTint`, the native submission mixin, one client overlay-atlas
mixin and registration; verified API notes, reviewed reference and checklist. The combat clock remains as
approved; strength is visible RGB blending capped at 85 percent with source detail remaining underneath.

Validation: original shader equation applied to representative green, brown, pink, yellow and dark texels
must become blue during slow and stronger while frozen; alpha/detail must survive. Test coordinate selection,
gradual clock/expiry, native hurt/white composition, clamp and all palette rows. Deliberately disable the new
RGB blend and require the colored-texture regression to fail. Run build and world tests, then merge
locally and deploy a matching jar. GPU appearance and physical rendering remain user client checks.

Intended commit: `Blend visible Frostbite blue into native mob texture colors`.

Validation completed: disabling the palette's RGB blend failed the colored-skin, gradual-strength and
hurt/white-composition fixtures (three of four palette tests), then source was restored in `finally`.
Final restored `build runGameTestServer`: 618 unit tests, zero failures/errors; all 520 world tests passed.
Pinned shader and overlay allocation/upload signatures were checked locally. Client GPU appearance remains
unverified; restart Minecraft and check green/brown/pink/dark mobs in daylight/shade using the playtest checklist.
