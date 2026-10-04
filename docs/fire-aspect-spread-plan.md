# Fire Aspect III spread

Goal: Add one 4-second fire spread within 1.5 blocks after vanilla Fire Aspect III ignites a primary mob. If the primary is hostile, only nearby hostile mobs qualify; if it is non-hostile, any nearby non-allied mob qualifies. Never propagate from the spread itself. Preserve vanilla Fire Aspect I/II, the over-cap III ceiling and 12-second primary burn, and the existing self-ignite backlash.

Decision source: Cellar `10cb1d2c`, including clarification `2b432fcd` that the primary's native ignition anchors the spread. Echo and Arcing damage calls do not dispatch vanilla `post_attack`; they do not acquire synthetic Fire Aspect ignition. Vanilla sword sweep effects that do dispatch native Fire Aspect still qualify.

Scope: Stage `AeFireAspectSpread.java`, `FireAspectPostAttackMixin.java`, and `FireAspectSpreadTests.java` under `build/intake-wip/fire-aspect-spread/` at their eventual source-relative paths. This plan is the only tracked file changed by this task. Parent owns mixin JSON, game-test registration, any shared config/data/language wiring, build, commit, and Cellar completion.

Validation: Pinned Minecraft 26.2 / NeoForge 26.2.0.63 source shows Fire Aspect is a direct-source `post_attack` Ignite (4 seconds plus 4 per level), and `Enchantment.doPostAttack` dispatches it. Review staged diff; parent runs build and GameTests, including a falsification that disables the spread hook and fails the radius/target tests. No Gradle run while staging.

Branch base: current shared `feat/cellar-enchantments` checkout. Intended commit after parent integration and verification: `feat: spread Fire Aspect III from ignited targets`.

Verified: 610 unit tests and 491 required game tests pass. Disabling only the spread hook fails both hostile/passive neighbor regressions; the restored full suite passes. Actual forced self-ignite backlash retains cancelled primary and spread behavior.
