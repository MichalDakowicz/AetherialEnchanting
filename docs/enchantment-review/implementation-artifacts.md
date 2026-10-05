# Artifact acquisition implementation

## Acquisition balance plan — 2026-10-03

Goal: implement the authorized acquisition rates from `LOADOUT-BALANCE.md`, preserving direct finds for
all 20 artifacts, eligibility, placement checks and persistent shared claims. Scope: artifact mob/chest
rules, a game-free extraction of the existing encounter selection hash, focused unit/game tests, the
artifact reference and this note. Base: `81d9dd3`; branch: `feat/artifact-acquisition-balance`. Validate
exact probabilities and exclusive boundaries, eligible sources, independent first-generation chest draws,
all six saved claims and breaking/revisit refusal; run `gradlew build` and `gradlew runGameTestServer`,
falsifying the new runtime regressions before trusting them. Intended commit:
`feat: balance artifact acquisition and encounters`.

Enchantment prices and optional recipe revisions remain docs-only. The existing eight artifact recipes,
prepared-Rune probabilities and 21 gate thresholds are outside this acquisition change. Cellar lookup
was blocked by automatic approval review; local references and the explicit user authorization define scope.

## Implemented acquisition balance — 2026-10-03

One uniform draw per eligible player-credited actual death selects at most one listed rare outcome.
The limits in `ArtifactRewardPool` are cumulative: Shulker/Phantom `.06, .18` and Breeze `.18, .28`,
so the second outcomes retain their absolute shares rather than becoming conditional rolls. Looting
does not affect these chances. Pilfer's pre-death entity-table rolls, returned mobs and medium/small
Magma Cube descendants remain excluded.

| Source | Absolute rare outcomes |
| --- | --- |
| Shulker | 6% Hunter's Prism OR 12% Seeker's Eye |
| Evoker | 20% Soul Anchor |
| Breeze | 18% Rebound Core OR 10% Forked Stormstone |
| Ravager | 12% Usurper's Coin |
| Phantom | 6% Stormglass OR 12% Storm Plume |
| Enderman | 5% Rift Pearl |
| Large Magma Cube | 10% Emberheart |
| Guardian | 8% Abyssal Iris |
| Blaze | 12% Furnace Ember |

`ArtifactChestRules` retains the existing Minecraft loot-table filters and draws independently per
listed reward at initial generation. Mansion chests can award both artifacts. Vanilla clears the pending
loot table before filling the chest; reopening or reloading its saved inventory never repeats these draws.

| Chest family | Finished-artifact draws |
| --- | --- |
| Buried treasure | 35% Essence Vessel |
| Woodland mansion | Independent 20% Verdant Spindle and 15% Crimson Chalice |
| Stronghold library | 40% Horizon Dial |
| Existing `chests/trial_chambers/` prefix | 20% Clockwork Scarab |

Prepared Rune draws remain separate at 0.5% each, with their existing Ancient City, End-city, mansion
and buried-treasure sources. No Rune probability or optional artifact recipe changed.

`ArtifactEncounterRules` holds the existing world-seed/chunk-coordinate/kind hash and the revised
denominators. `AeArtifactEncounters` still queues only `ChunkEvent.Load#isNewChunk()` events and waits
for the following server tick. Existing biome, structure, indicator-block, height and open-space checks
are preserved. A winning selection can fail placement; these are not guaranteed spawn densities.

| Encounter | Selection trial | One reward per valid unclaimed relic |
| --- | --- | --- |
| Drifting Reliquary | 1/64 outer End chunks | Skybound Heart |
| Silent Reliquary | 1/12 Overworld chunks before Ancient City scan | Still Hourglass |
| Quiet Monolith | 1/96 Overworld chunks before cavern scan | Nullstone |
| Buried Reliquary | 1/12 Overworld chunks before mineshaft scan | Deepcore Geode |
| Ancient Root | 1/32 old-growth chunks | Heartwood Resin |
| Resonant Chime | 1/16 Overworld chunks before geode scan | Echo Bell |

All 20 finished artifacts remain directly findable. Relic claims remain shared and persistent; repeat
interaction, damage, reload and a second player cannot refill or duplicate them. Depleted names and
synced presentation remain intact. Existing explored chunks receive no retroactive generation.

Validation: `gradlew build` passes all 568 unit tests; `gradlew runGameTestServer` passes all 376 required
game tests. Exact uniform-draw shares, adjacent pool boundaries, source/size exclusions, chest rates,
independent mansion draws, unchanged Rune chances and deterministic encounter fixtures are covered.
Runtime regressions exercise real deaths (direct and remembered player credit), pre-death entity loot,
all qualifying artifact chest routes, emptied chest reopening/reloading, all 20 direct-find registrations,
and all six unclaimed/claimed save round trips including depleted presentation and damage refusal.

Falsification: temporary chest suppression, entity-table artifact leakage, missing Skybound Heart route
and discarded saved claims failed the corresponding runtime tests. Separately removing player-credit
and returned-mob exclusions failed the death test with `uncredited/returned death paid hunters_prism`.
All temporary faults were restored before final build and game tests.

Remaining client checks: explore newly generated eligible regions to measure actual relic density/time
to acquire equipment sets; check discovery cues, audible ranges and depleted rendering. Selection trials
are verified; survival acquisition times and rendered/audio appearance are not measured by these tests.
Enchantment costs and revised Soul Anchor/Essence Vessel crafts remain the separate docs-only proposals
in `LOADOUT-BALANCE.md` and `RECIPES.md`.

## Change plan — 2026-10-02

Goal: register the 20 final artifacts and three ingredients, give each its documented direct find route, add six persistent single-claim world encounters, and expose eight optional pedestal recipes and the 21 enchantment gates. Files in scope: new `aetherial.artifact` Java package, its dedicated client renderer and tests, dedicated item/loot resources, and this note. The main session owns existing registries, altar UI, datagen, integration, Gradle, and commits. Validate with focused rule tests, root-run build and game tests, plus in-game encounter and renderer checks. Intended commit: `feat: add findable artifacts and altar recipes`.

Defaults to tune after play: one artifact consumed when a fresh power first enters a gated range; absolute mob chances without Looting; rare deterministic eligible-chunk encounter rolls, once per chunk, with no retroactive generation. All optional recipes require the altar's pedestals and pay only on a successful craft.

Prepared rune exploration rolls are 0.5% each on first loot generation: Stasis I in ancient-city chests,
Phantom Mantle I and Aim Assist I in End-city treasure, Soulbound I in woodland-mansion chests, and
Renewal I in buried treasure. The found Phantom Mantle Rune carries the completed bond with zero wing wear.

The initial 2026-10-02 encounter rates, superseded by the balance above, were
1/128 outer End chunks for Drifting Reliquary, 1/24 Overworld chunks before an Ancient City sculk
scan for Silent Reliquary, 1/1024 deep-cave chunks for Quiet Monolith, 1/32 chunks before a mineshaft rail
scan for Buried Reliquary, 1/96 old-growth chunks for Ancient Root, and 1/32 chunks before a geode
amethyst scan for Resonant Chime. Indicator and open-space searches can decline a winning chunk. These are
starting values and do not generate encounters retroactively in already explored chunks.

Pinned API checks: NeoForge `ChunkEvent.Load#isNewChunk()` identifies generated chunks but fires before FULL
promotion; placement is delayed to `ServerTickEvent.Post`. `ChunkPos` is a record with `x()` and `z()`.
`Entity#interact(Player, InteractionHand, Vec3)` takes the hit location in 26.2; persistent entities save
through `saveWithoutId(ValueOutput)` and `load(ValueInput)`. `MagmaCube` lives in
`net.minecraft.world.entity.monster.cubemob` and inherits `getSize()` from `AbstractCubeMob`.
`LootContext#getQueriedLootTableId()` identifies a generated chest table for a global loot modifier.
NeoForge 26.2 `LootModifierManager` reloads each `data/<namespace>/loot_modifiers/*.json` as an individual
modifier with a `type` field. The older `data/neoforge/loot_modifiers/global_loot_modifiers.json` index is
parsed as a modifier and rejected; it was removed after the server logged `No key type`. The dedicated
game test now requests real buried-treasure loot from the server's table service and checks the artifact
appears across seeded generation trials while an unrelated chest stays free of it.

## Follow-up audit plan — 2026-10-02

Goal: verify that each encounter is reachable in its named region, stays single-claim after reload, and pays
only on a credited actual death; verify all 21 gate thresholds against the reference. Files in scope:
`aetherial.artifact` encounter/reward/gate code and focused tests, plus this note. Validation: root-run build
and game tests, with source-backed API checks and a client exploration checklist. Intended commit remains
`feat: add findable artifacts and altar recipes`.

## Initial implementation verification — 2026-10-02

The integrated build and both data generators pass, with all 553 unit tests and 361 required game tests.
The real registered chest-loot test was falsified by removing its modifier and then passed after restoration.
All eight recipes, 21 gate thresholds, persistent claims and mob-pool eligibility are covered. Discovery
cues compile and their bounded timing rules pass; rendered appearance and audible range remain client checks.
See [consolidated verification](IMPLEMENTATION.md).

Encounter cue APIs checked against the pinned 26.2 sources: `ServerLevel#sendParticles` supplies a vanilla
particle trail; `Entity#playSound(SoundEvent,float,float)` broadcasts the amethyst chime;
`Entity#gameEvent(Holder<GameEvent>, Entity)` publishes the Silent Reliquary opening;
`Entity#tick()` drives bounded approach cues. Quiet Monolith's visible motes reuse the vanilla amethyst-shard
item model and pause their client animation phase near a player. Client appearance and audible distance still
need a live-world check.

## Encounter presentation plan — 2026-10-02

Goal: restore the approved discovery cues for Drifting, Silent, Quiet, and Resonant encounters using pinned
vanilla particles, sounds, and item rendering. Files in scope: `AeRelicEntity`, `AeRelicRenderer`, a small
game-free cue-timing helper and focused tests, plus the artifact reference and this note. Validation: API
signature checks, timing tests, root-run build and game tests, and later client visual/audio checks. Intended
commit remains `feat: add findable artifacts and altar recipes`.

## Loot registration and reference correction plan — 2026-10-02

Goal: repair the 26.2 global loot modifier resource layout after the server rejected an old registry file,
verify a qualifying chest through the live loot service, and bring the artifact reference into line with
implemented one-use gates and discovery. Files in scope: artifact loot resources, dedicated artifact tests,
`04-artifacts.md`, and this note. Validation: root-run server test with no loot-registry parse error and a
runtime chest reward assertion; reference/source audit. Intended commit remains
`feat: add findable artifacts and altar recipes`.
