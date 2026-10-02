# Artifact acquisition implementation

## Change plan — 2026-10-02

Goal: register the 20 final artifacts and three ingredients, give each its documented direct find route, add six persistent single-claim world encounters, and expose eight optional pedestal recipes and the 21 enchantment gates. Files in scope: new `aetherial.artifact` Java package, its dedicated client renderer and tests, dedicated item/loot resources, and this note. The main session owns existing registries, altar UI, datagen, integration, Gradle, and commits. Validate with focused rule tests, root-run build and game tests, plus in-game encounter and renderer checks. Intended commit: `feat: add findable artifacts and altar recipes`.

Defaults to tune after play: one artifact consumed when a fresh power first enters a gated range; absolute mob chances without Looting; rare deterministic eligible-chunk encounter rolls, once per chunk, with no retroactive generation. All optional recipes require the altar's pedestals and pay only on a successful craft.

Prepared rune exploration rolls are 0.5% each on first loot generation: Stasis I in ancient-city chests,
Phantom Mantle I and Aim Assist I in End-city treasure, Soulbound I in woodland-mansion chests, and
Renewal I in buried treasure. The found Phantom Mantle Rune carries the completed bond with zero wing wear.

New-chunk encounter trials are deterministic from world seed, chunk coordinates, and encounter kind. Initial
rates are 1/128 outer End chunks for Drifting Reliquary, 1/24 Overworld chunks before an Ancient City sculk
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

## Final verification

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
