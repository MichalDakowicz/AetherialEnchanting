# Reviewed powers change plan

Goal: Implement reviewed category and rune classification, core backlash changes, Airborn and Vision behavior, and generated enchantment support while preserving unrelated mechanics.

Files: `src/main/java/aetherial/enchant/` power and backlash rules, owned projectile/flight mixins, `AeEnchantments`, generated enchantment and tag resources, focused unit and game tests, and this decision record. No shared registries, root registration, lookup, or menu files.

Validation: Inspect local 26.2 sources for changed API calls; compile and run focused tests through the root integration pass, including headless game tests for live effects. I will not run Gradle concurrently with integration work.

Base: `feat/reviewed-enchants-runes-artifacts`. Intended commit: `feat: implement reviewed enchantment powers and backlash` (root agent owns commits).

## Reversible choices and current behavior

- Stasis uses the chest slot only. Its ready, funded fatal save has no Stasis roll; an unfunded save does not spend a partial cost. During cooldown, a roll occurs in `LivingDamageEvent.Pre`, after armor and enchantment reduction. The 1.5 multiplier is skipped if it would exhaust health plus absorption hearts; this skips both the consequence and its integrity drain. The chest item supplies the sole cooldown and pool.
- Aim Assist has no pathfinder or wall detour. A backlash chooses one uniformly distributed yaw offset in `[-30°, +30°]` and pitch offset in `[-15°, +15°]` per volley. Every arrow keeps its own Multishot spread and speed under that shared offset. It still fires with normal ammunition use and no target lock.
- Soulbound brings durability wear to at least rounded 75% of maximum, capped one point short of breakage; an already more-worn item is not repaired. Integrity becomes floor(maximum / 10), with a minimum of one point when the maximum is positive. Rune carriers are inert cargo during death rescue and backlash.
- Ricochet rolls only after finding the first eligible target. A failure leaves the original impact intact, sets remaining redirects to zero, and creates no successor. A live firing-weapon reference pays the drain while the arrow stays loaded. The weapon's persistent UUID and the projectile's optional saved UUID reconnect that source after a projectile reload when it remains in the shooter's inventory; an unrelated same-type bow cannot be selected. If the source is unavailable, the saved weapon snapshot pays the roll instead, so the physical weapon's integrity cannot change in that case.
- Airborn backlash starts the eligible hover, ends it at half its normal duration unless the player exits first, and prevents automatic gliding at that exit. The signed recharge timestamp carries the unsafe-exit mark through the existing owner-synced attachment codec. Recharge begins at the actual end. Level I has no hover roll.
- Vision blackout is 30 game ticks. Standard mod enchantments, including curses, remain ineligible for instability backlash even if a datapack gives one an extended ceiling. Vanilla over-cap enchantments retain their established behavior.

No ordinary enchanting-table or random-book access has been inferred from Standard category. Rune enchantments remain absent from those registry tags in the shipped data; access is read from the loaded table tag.

Final integration passes the build, all 553 unit tests and all 361 required game tests, including the
reviewed power cases and corrected Rune wire fixtures. Saved-arrow and offhand Ricochet regressions were
falsified before the restored final run. [Consolidated verification](IMPLEMENTATION.md) records the checks.
Client movement prediction and visual blackout still need an interactive client check.

## Canonical reference update plan

Goal: align the reviewed core, Airborn, and Vision entries with implemented behavior and record bounded tuning choices. Files: this decision record, `01-core-powers.md`, and only the Airborn and Vision sections of `02-power-and-utility.md`. Validation: compare each edited claim against the reviewed implementation, check the diff for unrelated changes and stale language, and leave build/game validation to root. Intended commit: `docs: align reviewed power reference with implementation` (root owns commits).

## Rune lookup preview correction plan

Goal: show an applied enchantment's reference backlash odds when the hovered stack is a rune carrier, while keeping the actual rune inert. Files: `AeEnchantmentInspection.java`, `EnchantmentInspectionTests.java`, and this record. Validation: game-test comparison of Stasis previews from rune, empty context, and book; forced roll and read-only checks on a prepared rune; root runs Gradle. Intended commit: `fix: show reference backlash odds for rune cargo` (root owns commits).

## Reference status consolidation plan

Goal: align the review index, roster, Standard entries, and remaining power/utility entries with the implemented 24/17 classification, five Rune and 36 Book carriers, altar-only current access, and artifact lifecycle. Files: `README.md`, `CATALOG.md`, `02-power-and-utility.md`, `03-standard-enchantments.md`, and this plan; the artifact reference remains with root. Validation: search for stale draft/unimplemented/access-later claims, compare with source and `IMPLEMENTATION.md`, and check the documentation diff. Intended commit: `docs: align enchantment review with implemented carriers and artifacts` (root owns commits).

## Saved-projectile Ricochet payment plan

Goal: keep a restored Ricochet arrow linked to its exact firing weapon so the original bow pays integrity on an eligible redirect roll, without charging an unrelated same-type bow. Files: `RicochetState.java`, `AeRicochet.java`, `AeDataComponents.java`, the Ricochet attachment codec in `AeAttachments.java`, `RicochetTests.java`, and this record. Validation: inspect local Minecraft UUID codecs and projectile save/load APIs; add a runtime save/load regression for a retained firing bow plus an unrelated bow; parent runs the game tests. Intended commit: `fix: retain ricochet firing weapon across projectile reload` (root owns commits).

The pinned local API uses `UUIDUtil.CODEC` for persistent UUIDs (already used by the Aim Assist attachment) and `UUIDUtil.CODEC.optionalFieldOf` for backward-compatible Ricochet projectile state. Existing projectile game tests use `saveWithoutId` with `TagValueOutput`, followed by `load` with `TagValueInput`; the focused Ricochet test uses the same path. Old projectile states without `weapon_id` decode to an empty identity and retain snapshot fallback.

## Identical held bows correction plan

Goal: identify the actual firing stack before `AbstractArrow` snapshots it, including an offhand shot with identical bows in both hands. Files: `AeBacklashHandler.java`, `AeRicochet.java`, `RicochetTests.java`, and this record. Validation: use the pinned 26.2 event ordering and `ArrowLooseEvent.getBow()` reference documented in `API-NOTES-26.2.md`; add a game test firing identical main/offhand bows and force an eligible Ricochet backlash, then check only the offhand pool was spent. Root runs Gradle. Intended commit: `fix: bind ricochet arrows to the firing bow` (root owns commits).

The 26.2 source notes confirm `ArrowLooseEvent.getBow()` is the live firing stack for bows and crossbows and fires before arrow construction. The handler now assigns the UUID there. Ricochet reads that UUID from the arrow's weapon snapshot and resolves only an exact identity in the shooter's inventory; an unmarked or unavailable source uses the snapshot. No item-type or component-equality guess can select a different held bow.
