# Infusion and return finale

The subsequent [tier timing](TIER-TIMING.md) scales this finale and the preceding work by enchantment
importance. The universal durations in the original plan below are historical; the shared pose and
server-reported outcome rules remain current.

## Change plan — 2026-10-03

- Goal: resolve the user's abrupt-ending report by drawing the ritual into the worked item, sealing it,
  and returning it slowly to the altar. Raise the working item higher to give the effects more room.
- Base: `feat/ritual-particle-spectacle` at `260a852`; branch `feat/ritual-infusion-finale`.
- Scope: game-free presentation/particle plans; altar runtime snapshots and client renderer; staged-world
  and continuity regressions; deterministic motion-preview tools and related ritual documentation.
- Decisions: preserve operation deadlines, prices, rolls, item custody and menu access. The server's actual
  conclusion starts the visual finale. Success gets inward infusion and a seal; failure/interruption/lock
  dissipate and lower the item without successful infusion. Runtime presentation travels in update tags,
  never saved state. No purple tethers or GeckoLib. The same pose drives item and particle origins.
- Timing: lift roughly one block above the idle pose, hold through work, then 18 ticks of infusion,
  6 ticks of sealing and 32 ticks of eased descent. Short overlapping particles taper throughout the return.
- Validation: game-free lift/rotation continuity and inward-energy bounds; live success/interruption,
  late-viewer snapshot and no-save checks; falsify the new live fixture; `gradlew build runGameTestServer`;
  regenerate the Java-driven preview. Actual Minecraft rendering remains a manual review.
- Intended commit: `Give particle rituals an item infusion and gentle return finale`.

The relevant Cellar entry is the completed ritual-design thought `318b8fc3`; the explicit follow-up in this
chat authorizes this implementation. The transaction rules in the ritual overview remain authoritative.

## Implementation

Every successful staged operation now finishes with six inward streams of motif-colored sparks and glyphs.
Sparks reach the item's center in six ticks, before their nine-tick fade ends. A tight seal closes around
the item, then a diminishing wake follows its tier-scaled smooth return. The item rises early and holds 1.05
blocks above its old idle center: approximately 2.23 blocks above the altar's block origin. Item rotation
decelerates continuously instead of jumping back to the idle clock.

`RitualPresentation` is the single game-free pose clock for the item renderer and particle bridge.
`AltarBlockEntity.Ending` records the real result, original work and resolution time; update tags let late
viewers seek the current ending without restarting it. The server stops active work on the selected
profile's work deadline. The visual tail cannot repeat payments or results. Removing/replacing the worked item retires
its tail; immediately starting another ritual carries its current lift and rotation into the new opening.
All presentation state is excluded from saves. A finite expanded render bound prevents the higher item
from disappearing when only the altar block is outside the camera view.

Failures, locks and interruptions dissipate smoke/souls and lower from the actual current pose, without
successful infusion. Breaking the altar retains the short server-reported smoke burst because a removed
block cannot tick a return. Existing sounds and action-bar outcomes remain unchanged.

The [motion study](art/particle-highlights.gif) and [finale frames](art/particle-finale-study.png) are drawn
from the actual Java pose/emission plans. Vanilla physics are approximated; they are not Minecraft captures.
Regenerate with `tools/render_ritual_particles.py` using Java 25 and Python/Pillow.

## Verification

Initial finale verification passed **579 unit tests and 380 required gametests**. The subsequent
[tier timing verification](TIER-TIMING.md) includes scaled deadlines and all finale profiles. New checks cover
continuous lift/angle transitions, early interruptions, item-centered inward travel, tapering emissions,
late-viewer reconstruction, actual-result timing, unchanged result custody, finale cleanup and disk omission.
Falsification omitted the synced outcome and forced an interruption to report success. Exactly the two
new live fixtures failed with their intended messages, then passed after restoring the original source.

Minecraft review: confirm item readability at the higher pose, visible energy absorption, seal/descent
timing, failure/lock behavior, minimal particles, and immediate reuse or item removal during the return.
The headless checks and motion study do not prove rendered appearance or frame cost.
