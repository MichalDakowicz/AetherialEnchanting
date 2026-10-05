# Insight implementation plan

- Goal: approved Insight I–III on swords and axes pays 25/50/75% extra mob XP on a direct killing melee blow with at least 90% charge. Extra XP also produces essence through the existing mob XP conversion. No extra loot, self-backlash, or non-altar route.
- Decision source: Cellar `83d6a39a` and the reviewed Standard/Book category rules in `docs/enchantment-review/README.md`.
- Branch base: shared `feat/cellar-enchantments`; the main agent owns existing uncommitted integration.
- Scoped files: this plan; new Java under `build/intake-wip/insight/src/main/java/` for a game-free bonus calculation, a short-lived primary-hit/death-source context, mixins at the verified vanilla call sites, and gametests. A unit test is staged under `build/intake-wip/insight/src/test/java/`.
- Shared integration owned by main: `AeEnchantments.INSIGHT`, JSON/profile/category/Book/altar data, mixin JSON, `AeGameTests`, localization, config, generated resources, and roster counts.
- Configuration: runtime reads one `IntToDoubleFunction` rate source, defaulting to 0.25/0.50/0.75. Main can bind this source to three config getters without changing staged Java.
- Validation: inspect Minecraft 26.2 and NeoForge source signatures. Main moves Java into `src`, runs `./gradlew build` and `./gradlew runGameTestServer`, and falsifies charge/kill/payout tests by temporarily disabling the Insight event handler before restoring it.
- Intended commit: one Insight feature commit after shared integration and green checks, owned by main.

## Verified call path

The inspected Minecraft source jar's `version.json` states `26.2`. `Player.attack(Entity)` reads `getAttackStrengthScale(0.5F)`, then calls `Entity.hurtOrSimulate(DamageSource, float)` for its primary target at line 1045, and only resets its attack ticker at the end through `onAttack()`. Sweeps run in a separate `doSweepAttack` method; stab attacks use `stabAttack` instead. `LivingEntity.die(DamageSource)` invokes `dropAllDeathLoot(ServerLevel, DamageSource)`, which calls `dropExperience`. That posts NeoForge's `LivingExperienceDropEvent`, then vanilla awards its final experience. The mod's `AeEssenceSources` listens to that same event at default priority and derives essence from `getDroppedExperience()`.

The pinned NeoForge `26.2.0.63-sources.jar` confirms `LivingExperienceDropEvent` exposes `getOriginalExperience()`, `getDroppedExperience()`, `setDroppedExperience(int)`, and `getAttackingPlayer()`. `EventHooks.getExperienceDrop` posts the event and returns its final amount; cancellation returns zero. Vanilla does not post the event for a mob with no eligible XP or when `MOB_DROPS` prevents it, so Insight never creates XP in either case. The high-priority Insight listener increases only this event's dropped XP. The existing default-priority essence listener converts the increased total once.
