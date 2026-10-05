# Playtest tool fixes

- **Goal:** Shepherd backlash keeps four health damage over ten seconds as four pulses spaced 50 ticks apart and does not impart knockback. Quickstripper's real client right-click hold reaches the server batch after 60 ticks while preserving native stripping and cancellation. Magnet pulls faster in a straight line, with ordinary entity collision and pickup rules.
- **Base and decisions:** `fix/enchantment-playtest-feedback` from `main` at `a451ae0`. User playtest feedback supersedes the Shepherd and Magnet descriptions in `docs/enchantment-review/05-new-enchantments.md`; main session will update that shared spec and Cellar. Quickstripper keeps its reviewed three-second, 16-log behavior.
- **Files:** `AeShepherdRules`, `AeShepherdBleeding`, Shepherd tests and (if needed) the Shepherd damage type tag; `AeQuickstripper`, Quickstripper mixins/tests, plus a client input hook if the vanilla interaction lifecycle requires it; `AeMagnet`, Magnet route/path code and tests. No shared registration, config, mixins JSON, or shared spec edits here.
- **Validation:** Focused unit and game regressions for pulse cadence, no knockback, real Quickstripper interaction lifecycle and cancellation, straight faster Magnet pull and native restrictions. Main session owns build, gametest, falsification, and rendered client follow-up after all concurrent edits land.
- **Intended commits:** Main session commits each requested fix separately after verification; this delegated task makes no Git mutations.

## Rocketeer test isolation

- **Goal:** Keep Rocketeer assertions scoped to rockets spawned for the active fixture when neighboring empty-structure tests run at close positions.
- **Files and decision:** Only `RocketeerTests.java`. Its rocket lookup currently scans a 16-block inflation around the mock wearer, while adjacent fixtures in the failing batch are 14 blocks apart; tighten the query to the immediate attached-rocket area and retain the owner identity predicate and all production assertions.
- **Validation and commit:** Main session will rerun the full game suite and falsify the narrowed lookup against a deliberately missing rocket; no local Gradle or Git mutation. Intended commit remains main-session managed after verification.
