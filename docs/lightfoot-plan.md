# Lightfoot implementation plan

- Goal: implement the approved single-level Standard Book enchantment for boots. A wearer does not activate ordinary or weighted pressure plates or tripwire. Their STEP and HIT_GROUND vibrations do not reach ordinary or calibrated sculk sensors; other game events remain audible. The enchantment is altar-only and has no self-backlash.
- Source of decisions: Cellar entry `7622f578` (including the answered Standard category choice), `docs/enchantment-review/README.md`, and `docs/enchantment-review/03-standard-enchantments.md`.
- Branch base: shared working branch `feat/cellar-enchantments`; the main agent owns its existing uncommitted integration edits.
- Scoped files: this plan; new Java files staged under `build/intake-wip/lightfoot/src/main/java/` at their intended package paths: `AeLightfoot.java`, mixins for `Entity.isIgnoringBlockTriggers`, `VibrationSystem.Listener.handleGameEvent`, and the sculk sensor's direct `stepOn` path, and `LightfootTests.java`. The main agent moves them into `src/main/java/` during integration.
- Shared integration owned by the main agent: enchantment key/data and Standard Book/altar registration, mixin JSON entries, gametest registration, language and generated resources. This implementation will reference `AeEnchantments.LIGHTFOOT`.
- Validation: inspect the pinned Minecraft 26.2 source jar for each intercepted signature and call path. The main agent runs `./gradlew build` and `./gradlew runGameTestServer`, then falsifies each gametest by temporarily disabling the relevant behavior and observing that exact test fail before restoring it.
- Intended commit: one Lightfoot feature commit after shared integration and both Gradle checks pass; commit is owned by the main agent.

## Verified Minecraft 26.2 hooks

The inspected `mergeWithSources_0141743bdb8450f444d29369a9ad05aeedc42952_output.jar` contains `version.json` with `id: 26.2` and Java 25. In its sources:

- `Entity.isIgnoringBlockTriggers(): boolean` is used by `BasePressurePlateBlock.getEntityCount(...)`, including ordinary and weighted plates, and by `TripWireBlock.checkPressed(...)`.
- `VibrationSystem.Listener.handleGameEvent(ServerLevel, Holder<GameEvent>, GameEvent.Context, Vec3): boolean` sees the source and event before scheduling a candidate. Its `VibrationSystem.User.isValidVibration` path otherwise uses `Entity.dampensVibrations()`, which would hide unrelated actions. The listener's `system` is checked for `SculkSensorBlockEntity`, covering calibrated subclasses without changing Warden listeners.
- `SculkSensorBlock.stepOn(Level, BlockPos, BlockState, Entity): void` separately calls `forceScheduleVibration` for `GameEvent.STEP`; it bypasses `handleGameEvent`. The base `Block.stepOn` is empty.
- `Entity.applyEffectsFromBlocks(Vec3, Vec3): void` traverses block collision effects and calls `entityInside`, so the gametest can drive physical plate and tripwire behavior. The pressure plate queries entities in the world, so its mock wearer is added to the level.
- `SculkSensorBlockEntity.getVibrationData()` exposes the selector; its `chosenCandidate(long)` returns a candidate when the supplied tick is later than the emission tick. The gametests use this to assert sensor acceptance without waiting for activation.
