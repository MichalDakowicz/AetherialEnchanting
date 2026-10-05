# Quickstripper held-input correction — 2026-10-05

Goal: fix the user's reported failure after the initial strip and shorten the held gesture from three
seconds to one second (20 ticks). Preserve the immediate native strip, 16-log same-family cap, native wear,
and release/movement/aim/held-stack/root cancellation. No new enchantments or controls.

Branch base: local main `abea999`; work alongside Frostbite corrections on `fix/frostbite-mob-tint`.
Files: `AeQuickstripper.java`, `QuickstripperTests.java`, only necessary Quickstripper mixins; current
lookup/reference/checklist and verified API notes. Root owns shared files, builds, commits and deployment.

Source finding: `LivingEntity.getViewYRot(1)` uses head yaw, while movement packets update body yaw/pitch.
The existing mock-player fixtures assigned both the same value and could conceal premature aim cancellation.
Use packet-driven player angles for the pending hold's block ray, then prove this case with diverging head
and camera rotation. This remains an inferred cause of the user's client symptom until their next playtest.

Validation: explicit 20-tick boundary, real item-use dispatch and stale-head-yaw regression; preserve cancel,
cluster cap and durability tests. Deliberately restore the bad ray and old duration to ensure regressions fail,
then run the final build, normal and JEI game suites with Minecraft closed.

Intended commit: `Fix Quickstripper camera aim and one-second hold`. Merge locally and deploy the combined
jar after checks. Client physical input remains a playtest row.

Verification: final combined build passed with 616 unit, 518 normal game and 519 JEI game tests.
Restoring `Player.pick` broke the stale-head-yaw held-click regression; restoring `HOLD_TICKS = 60` broke
the explicit one-second duration regression. All mutations were restored before final checks. Cluster
cap, one wear per log, real use ticks and all existing cancellation regressions passed.
