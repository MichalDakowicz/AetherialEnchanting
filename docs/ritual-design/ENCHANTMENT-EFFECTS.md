# Enchantment particle identities

## Change plan - 2026-10-03

- Goal: give every shipped enchantment a recognizable particle signature; Fire Aspect burns while
  Protection surrounds the raised item with a ward. This chat authorizes implementation of the
  completed ritual-design direction tracked by Cellar entry `318b8fc3`.
- Base: `feat/creative-altar-actions` at `636e6ab`; branch `feat/enchantment-particle-identities`.
- Scope: game-free motif catalogue and geometry, client particle bridge, selected-power snapshots
  for inscription/extraction/over-level/curse/fourth-offer rites, regression fixtures, preview tools/docs.
- Decisions: cover all 43 pinned vanilla and 41 mod enchantments. Use different paths and movement,
  not color alone. Keep task silhouettes as a quieter supporting layer. Mixed selections cycle their
  actual selected signatures on the same server clock; unselected powers never affect visuals.
  Freeze the immutable selection in update-only state; unknown external powers keep their task scene.
  Preserve tier durations, lift, result-driven infusion/descent, Creative costs and transaction rules.
- Validation: catalogue coverage against live registries, geometry distinctness, bounded finite emissions,
  inward infusion and fading return, mixed selection and late-viewer snapshots; falsify new live tests;
  build and headless gametests; regenerate deterministic motion studies and inspect sampled frames.
- Intended commit: `Give every enchantment a distinct ritual particle signature`.

Motion studies approximate vanilla physics; they do not verify Minecraft rendering or client performance.

## Implemented behavior

Every one of the **101 shipped enchantments** (43 vanilla and 58 mod powers) has an explicit identity.
The original 84-power design now includes seventeen [Cellar additions](../enchantment-review/05-new-enchantments.md).
Different powers use different
positions and velocities, not just a different tint. Fire Aspect wraps the item in two rising flame
tongues; Protection builds a mint-colored shell. Fire Protection repels embers, Blast Protection expands
four ward panels, and Projectile Protection catches incoming traces on four intercept lanes.

The task still determines the supporting movement: book ribbons, outward extraction trails, borrowed
halos, curse wards and repair seams. For a recognized power that layer is thinner and muted, and only
neutral sparks/glyphs remain; a generic Borrowed Crown cannot add flames to Protection. Unknown external
powers retain the existing task scene. No purple paths between room blocks and altar return.

Inscription, extraction, over-level extraction, curse removal and the fourth enchanting offer all read
the actual selected enchantments. Mixed work visits their identities in sorted ID order across its work
phase and again during infusion. Unselected enchantments on the item do not enter this list. The server
freezes up to twelve identities in the update-only snapshot, alongside existing scene/timing/pose data.
A late viewer seeks the same clock; restarting a world does not replay effects. Legacy single-motif
update tags remain readable.

On success, the chosen power's own silhouette contracts toward the item. Every short-lived colored
spark reaches the item in six ticks with the existing drag, then the seal and gentle return follow.
The themed color accompanies descent. Failed, locked and interrupted work still dissipates without
successful infusion. Tier durations, Creative costs, item custody and gameplay effects are unchanged.

Existing native 16x16 spark/glyph sprites draw the new shapes. Sparse vanilla accents add flame, critical
hits, hearts, compost sparks, splash, nautilus curls or ash. No new bitmap or rendering dependency is
needed. The existing 96-emission budget and 1.8-block initial reach remain enforced.

[Animated identity comparison](art/enchantment-effects.gif) and [contact sheet](art/enchantment-effects.png)
show twelve representative powers. The Java planner supplies every frame and item pose; native sprites
use integer nearest-neighbor scaling. Vanilla motion is approximated, so these are review studies,
not Minecraft captures.

## Complete catalogue

Each row names a unique geometry variant. The executable planner lives in `EnchantmentEffects`; the
explicit ID selection lives in `RitualMotif`.

| Enchantment ID | Motion | Native accent |
| --- | --- | --- |
| `aetherial:aim_assist` | Turning aim reticle | glyph |
| `aetherial:airborn` | Rising lift lanes | colored spark only |
| `aetherial:arcing` | Four branching charge paths | electric |
| `aetherial:auto_smelt` | Four inward furnace bellows | flame |
| `aetherial:autoloader` | Split reload ratchet | scrape |
| `aetherial:bubblestream` | Forward bubble stream | nautilus |
| `aetherial:cinderline` | Rising lava hook | flame |
| `aetherial:climber` | Climbing ladder rungs | colored spark only |
| `aetherial:curse_of_burden` | Heavy sinking burden rings | colored spark only |
| `aetherial:curse_of_dusk` | Folding dusk curtain | ash |
| `aetherial:curse_of_fragility` | Descending fragile cracks | scrape |
| `aetherial:curse_of_overreach` | Buckling overreach spokes | smoke |
| `aetherial:curse_of_slippery_hands` | Dropping slippery loop | colored spark only |
| `aetherial:curse_of_the_risen` | Climbing risen tendrils | soul |
| `aetherial:curse_of_volatility` | Unsteady discharge branches | electric |
| `aetherial:double_hook` | Paired fishing hooks | splash |
| `aetherial:echo` | Delayed alternating echo rings | colored spark only |
| `aetherial:furrow` | Four moving plough rows | scrape |
| `aetherial:grounding` | Low grounding anchors | scrape |
| `aetherial:harvester` | Inward golden harvest rows | composter |
| `aetherial:highstep` | Ascending stair steps | colored spark only |
| `aetherial:landmark` | Ground landmark and impact stem | glyph |
| `aetherial:longreach` | Extending reach spokes | glyph |
| `aetherial:pearlshot` | Paired inward pearl gates | glyph |
| `aetherial:phantom_mantle` | Breathing paired wing outlines | snow |
| `aetherial:pilfer` | Rising pilfered coins | wax |
| `aetherial:pullback` | Lifting pullback loop | colored spark only |
| `aetherial:recall` | Tightening recall path | colored spark only |
| `aetherial:renewal` | Rising renewal roots | composter |
| `aetherial:replanter` | Lifting seed arches | composter |
| `aetherial:ricochet` | Four ricochet rebounds | crit |
| `aetherial:rocketeer` | Paired downward rocket exhaust | flame |
| `aetherial:siphon` | Inward life-siphoning knot | heart |
| `aetherial:soulbound` | Tall soulbinding knot | soul |
| `aetherial:stasis` | Motionless raised clock grains | glyph |
| `aetherial:suspend` | Held suspension platform | colored spark only |
| `aetherial:timber` | Spreading trunk and branches | spore |
| `aetherial:vein_mining` | Outward mineral seam branches | scrape |
| `aetherial:vision` | Opening eye with turning pupil | glyph |
| `aetherial:windbreaker` | Undulating wind collar | colored spark only |
| `aetherial:wrangler` | Tugging wrangler loop | colored spark only |
| `minecraft:aqua_affinity` | Crossing water waves | splash |
| `minecraft:bane_of_arthropods` | Eight-spoked web | colored spark only |
| `minecraft:binding_curse` | Alternating interlocked chain links | soul |
| `minecraft:blast_protection` | Four expanding ward panels | crit |
| `minecraft:breach` | Rising breach fractures | scrape |
| `minecraft:channeling` | Falling thunder filaments | electric |
| `minecraft:density` | Stacked falling density rings | crit |
| `minecraft:depth_strider` | Low counterflow ripples | splash |
| `minecraft:efficiency` | Turning toothed work wheel | scrape |
| `minecraft:feather_falling` | Falling feather lanes | snow |
| `minecraft:fire_aspect` | Two rising flame coils | flame |
| `minecraft:fire_protection` | Ember-repelling barrier | flame |
| `minecraft:flame` | Burning arched arrow trails | flame |
| `minecraft:fortune` | Four orbiting faceted gems | wax |
| `minecraft:frost_walker` | Six ice crystal spokes | snow |
| `minecraft:impaling` | Trident tine tracks | splash |
| `minecraft:infinity` | Flat endless figure eight | enchant |
| `minecraft:knockback` | Outward impact rings | crit |
| `minecraft:looting` | Turning loot coins | wax |
| `minecraft:loyalty` | Arched returning orbit | colored spark only |
| `minecraft:luck_of_the_sea` | Growing nautilus spiral | nautilus |
| `minecraft:lunge` | Rising spear thrusts | crit |
| `minecraft:lure` | Descending lure curl | splash |
| `minecraft:mending` | Opposed repair stitches | composter |
| `minecraft:multishot` | Fanned projectile lanes | crit |
| `minecraft:piercing` | Parallel piercing tracks | crit |
| `minecraft:power` | Focused charged arrow | crit |
| `minecraft:projectile_protection` | Four projectile intercept lanes | crit |
| `minecraft:protection` | Four latitude ward shell | colored spark only |
| `minecraft:punch` | Vertical punch fronts | crit |
| `minecraft:quick_charge` | Fast reversed charging gear | electric |
| `minecraft:respiration` | Four rising air pockets | nautilus |
| `minecraft:riptide` | Climbing water vortex | splash |
| `minecraft:sharpness` | Paired turning blade arcs | crit |
| `minecraft:silk_touch` | Twisted silk thread | colored spark only |
| `minecraft:smite` | Ascending holy cross | soul |
| `minecraft:soul_speed` | Fast soul wake lanes | soul |
| `minecraft:sweeping_edge` | Broad horizontal sweep | crit |
| `minecraft:swift_sneak` | Low quiet slipstreams | colored spark only |
| `minecraft:thorns` | Four lifting thorn spines | colored spark only |
| `minecraft:unbreaking` | Four-rib reinforced shell | scrape |
| `minecraft:vanishing_curse` | Shrinking vanishing veil | ash |
| `minecraft:wind_burst` | Rising wind fronts | colored spark only |

## Verification

Final restored `gradlew build runGameTestServer` passes **586 unit tests and 399 required gametests**.
The unit suite compares every power's positions/velocities with color removed, checks every
scene/power/timing combination against finite bounds and the emission budget, and verifies inward
infusion reaches the item before fade. Protection never inherits generic fire from another task.

Live fixtures cover every shipped registry entry, all five enchantment-bearing rite inputs, and a real
mixed extraction on the altar ticker. They verify selected-only identities, late-viewer reconstruction
through work and success, unchanged payment/result custody and omission from disk persistence.

Falsification temporarily removed Fire Aspect lookup: the exact new coverage and rite-input tests failed.
Separately changing the motif-list update key made the mixed late-viewer test fail. Each production source
was restored in a `finally` block before the final successful build. Logs live in
`build/enchantment-effects-catalogue-falsification.log`, `build/enchantment-effects-sync-falsification.log`
and `build/enchantment-effects-final.log`.

Reproduce motion studies with Java 25 and Python/Pillow:

```powershell
python tools/render_ritual_particles.py
python tools/render_ritual_particles.py --enchantments
./gradlew build runGameTestServer
```

Inspected work, infusion and descent frames show different silhouettes and themed inward energy while
retaining the raised item and smooth return. Actual Minecraft rendering, occlusion, minimal-particle
settings and concurrent altar performance remain client checks; the studies cannot establish them.
