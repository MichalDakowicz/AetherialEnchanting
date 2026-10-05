# Frostbite fire compatibility correction

Goal: honor the approved exclusion of every fire-dealing enchantment. Pinned vanilla `Entity.thunderHit` ignites victims for eight seconds, so Lightning Strike must also conflict with Frostbite.

Scope: Frostbite exclusive enchantment tag, definition game test, reviewed enchantment reference, this plan. Branch: `feat/cellar-enchantments`.

Validation: build and full game tests; definition rejects Fire Aspect, Flame, and Lightning Strike while accepting Echo. Nested-damage tests may deliberately force incompatible combinations to exercise command-created items.

Intended commit: `Exclude Lightning Strike from Frostbite compatibility`.
