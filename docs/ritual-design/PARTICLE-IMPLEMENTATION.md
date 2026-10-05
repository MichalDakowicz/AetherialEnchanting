# Particle ritual replacement

## Change plan — 2026-10-03

- Goal: replace the rejected GeckoLib trace experiment with richer Minecraft particle rituals and remove
  the purple flashes between room components and the altar, including the idle diagnostic tethers.
- Base: `feat/ritual-visuals-geckolib` at `8c4bf57`; branch `feat/ritual-particle-spectacle`.
- Files: particle catalogue/drawing tools and review assets; game-free ritual choreography; client particle
  providers and registry; altar presentation and outcomes; GeckoLib dependency/model/tool removal; related
  documentation and regression fixtures. Machine-installed Blockbench tools are independent of mod runtime.
- Decisions: preserve task identities, transactions, prices, risks, durations and real items. Stop all
  component-to-altar lines. Use local moving shapes and material-specific particles rather than rigid rigs.
  Inspect every pinned vanilla particle registration, its provider and sprites before selecting effects.
  Add deterministic native 16x16 sprites only for visual roles vanilla cannot supply cleanly.
- Validation: catalogue completeness against the pinned registry; sprite regeneration; bounded emissions,
  phase transitions and distinct choreography; compile/build; staging gametests with falsification of new
  behavior assertions. Review simulations are labelled approximations; Minecraft rendering remains manual.
- Intended commit: `Replace GeckoLib traces with native particle ritual spectacle`.

## Findings and implementation

GeckoLib renderer, dependency, metadata, assets and authoring sources are removed. The rejected experiment
remains recoverable in Git history. Installed Blockbench tools are independent of the mod runtime.

Reviewed all **125 vanilla particle types and 486 sprite references** in the pinned artifact. The
[complete catalogue](VANILLA-PARTICLES.md) records providers and options; [JSON](vanilla-particle-catalogue.json)
includes every sprite reference. The [sprite sheet](art/vanilla-particle-catalogue.png) shows first/middle/last
frames. Special, terrain and item providers require their own rendering and do not reduce to sprite samples.

Selected vanilla roles: enchant characters, small flames, wax flecks, soul fire, sculk soul/pop, electric
sparks, scrape, snowflakes and spore-blossom air. Source review checked motion, lifetime, lighting and alpha.
Long-lived End Rod/dust clouds are unsuitable for precise ribbons. Full-screen flash, explosion emitters
and sonic-boom sheets are unnecessary here.

Two custom families fill the remaining roles: a 9-tick full-bright spark and a 22-tick drifting glyph with
four sigil variants. All five sprites are native 16x16, neutral-colored for runtime tinting and drawn by
`tools/generate_ritual_particles.py`. Overlapping fades provide continuous light without rigid geometry.
Both providers use Minecraft's normal particle engine and respect its limiter.

| Task | Motion |
| --- | --- |
| Glyph Loom | Three rising braids and drifting glyphs |
| Living Folio | Two turning page ribbons |
| Unbinding Thread | Four staggered comets peel outward |
| Borrowed Crown | Six flame fountains rise toward a gold halo |
| Crown Sundering | Outward comets and expanding high embers |
| Warded Severance | Three ward halos around soul fire and sculk bursts |
| Stitchwork | A light needle crosses successive seams |
| Sealed Constellation | Five orbiting heads leave light tails |

[Enchantment identities](ENCHANTMENT-EFFECTS.md) now give all 84 shipped powers distinct geometry and
movement, including separate Fire Aspect, Protection and Fire Protection signatures. Mixed selections
cycle actual selected powers. Mappings are in `RitualMotif`; unknown powers keep their task identity. Recipes and artifact requirements
are unchanged. The opening seal, work movement and gathering beat fit existing durations. Gathering never
claims success: the server alone sends the conclusion. The [infusion finale](PARTICLE-FINALE.md) draws
successful energy into the raised item, seals it, then eases it back to the altar with a fading wake.
Failure draws smoke inward; interruption lets smoke rise; a permanent lock draws soul particles inward.
Existing outcome sounds, costs, custody and rolls remain unchanged. [Tier timing](TIER-TIMING.md)
now scales work and its finale by the selected enchantment's importance.

Purple structure tethers are removed, including their client listener and world scan. Active rituals emit
no component-to-altar paths. Retained source-position snapshot data is unused by particle emission. GUI
room diagnostics remain available; idle in-world pulses are retired by the explicit user request.

The planner caps emission at 96 particles per tick, with initial positions within 1.8 blocks of the item.
The item rises 1.05 blocks above its idle center early in the ritual; the shared pose places particles
at that same center. Its finite render bound includes the full climb. Success adds a tier-scaled infusion,
seal and descent after the selected work deadline. Rotation carries
through all transitions, so the item no longer resets its height or angle when work resolves.
Custom particles have no gravity/collision. Minecraft particle settings and engine limits still apply.
These bounds are not a rendered-client performance measurement.

## Reproduction and verification

From the repository root with Java 25 and Python/Pillow:

```powershell
python tools/catalogue_particles.py
python tools/generate_ritual_particles.py
python tools/validate_ritual_particles.py
python tools/render_ritual_particles.py
./gradlew build runGameTestServer
```

The [animated motion study](art/particle-motion-study.gif) uses emission plans dumped from the actual
game-free Java planner. Native sprites use integer enlargement; vanilla physics are approximated. It is
not a Minecraft screenshot. Preview source is kept in `tools/`.

The live registry fixture round-trips both particle types/tints through vanilla's particle codec and
checks their limiter. Falsification deliberately changed the limiter; that exact fixture failed on tick
zero. Source was restored in a finally block. Final `gradlew build runGameTestServer` passes:
**583 unit tests and 382 required gametests**, including the [infusion follow-up](PARTICLE-FINALE.md)
and [tier timing](TIER-TIMING.md).
Five sprites and both particle definitions regenerate
byte-for-byte; the full catalogue matches every pinned vanilla registration. The built jar contains the
new particle assets and no GeckoLib assets or required dependency.

Minecraft review remains required: infusion reaching the item, gentle return, high-item visibility,
silhouettes, fire/charge/wing/time/soul signatures, minimal particles,
concurrent altars, arrival halfway through, all outcomes, item readability and absence of purple lines
when inspecting an idle altar. The motion study cannot prove frame cost, occlusion or final visual quality.
