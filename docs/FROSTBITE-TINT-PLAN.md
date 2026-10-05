# Frostbite tint correction — 2026-10-05

Goal: the user's latest feedback replaces the zombie-only ice texture overlay with progressive icy-blue
color tint on all affected mobs. Preserve their native textures, geometry, animation, transparency and
existing freeze/boss/ally rules. Keep the already implemented physical shards.

Scope: Frostbite server visual snapshot; client state extraction and native model color submission;
remove the ice overlay layer; client mixin/registration; game-free color math; live non-zombie snapshot
regression; lookup text, current reference and checklist; verified render API notes.

Validation: verify pinned model-submission signatures and tint composition; unit checks for progressive
RGB and preservation of native alpha/color; live skeleton, spider, creeper and passive/boss snapshots;
falsify the species gate; full build and game tests after the dev client closes. Rendered tint remains
a client check. Closure question is in Cellar only. No build, datagen or deployment under the running client.

Intended commit: `Tint all Frostbite mobs through their original model colors` on `fix/frostbite-mob-tint`.
Merge locally and deploy only after required checks pass and Minecraft is closed. No new enchantments.

The user then explicitly corrected shatter to an instant kill on the next blow against a fully frozen
non-boss. This overrides the older approved four-extra-damage decision. Separate follow-up scope covers
native attributed lethal damage, removal of obsolete shatter damage tuning, durable/armored target and
freeze-expiry regressions, and updated reference/lookup. Keep eight physical shards and boss freeze exclusion.
Tint and lethal shatter share the same Frostbite files and user correction. Commit them together as one
Frostbite feature correction: `Correct Frostbite mob tint and lethal frozen-target shatter`.

A second independent task fixes the still-broken Quickstripper client hold and reduces duration to one
second. Delegated to one Sol high agent as permitted by AGENTS.md; root coordinates shared files and builds.

Verification: final combined `build runGameTestServer runJeiGameTestServer` passed with 616 unit tests,
518 normal game tests and 519 JEI game tests. White/no-op tint broke both new color tests; restoring the
zombie-only visual gate broke non-zombie and boss snapshots. Replacing lethal shatter with four damage
broke three combat tests; restoring the health-loss-only gate broke the armored/absorbed durable fixture.
All deliberate mutations were restored before final checks. Rendered tint remains a user client check.
