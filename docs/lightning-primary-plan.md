# Lightning Strike primary-hit scope

Goal: Make Lightning Strike proc only during the actual primary `Player.attack` damage call, while preserving its weather, sky, cooldown, attribution, and nested-power guards. Reuse Insight's existing primary-hit frame and identify the attacker, target, and exact damage source.

Scope: Stage copies of `AeInsight.java`, `AeLightningStrike.java`, and `LightningStrikeTests.java` under `build/intake-wip/lightning-primary/` at their source-relative paths. This plan is the only production-tree document changed by this task; shared registration and unrelated sources are outside scope.

Validation: Inspect the pinned 26.2 `Player.attack` and damage-event call paths; review the staged diff. The parent will move sources into place, compile, run unit/GameTests, and falsify the new guard. Positive GameTests will use `Player.attack`; a direct `hurtServer` call with `playerAttack` must not summon a bolt. Existing secondary-power and cooldown assertions must remain meaningful. No Gradle run in this staging task.

Branch base: current shared `feat/cellar-enchantments` checkout. Intended commit after parent integration and verification: `fix: restrict Lightning Strike to primary melee hits`.
