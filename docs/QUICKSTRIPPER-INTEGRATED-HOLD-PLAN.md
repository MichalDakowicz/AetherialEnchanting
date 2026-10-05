# Quickstripper integrated-client hold failure — 2026-10-05

Goal: fix the user's continuing failure after the initial strip in their actual dev client. Keep the
approved one-second hold, native wear, 16-log cap, same-family connectivity and cancellation behavior.

Branch: `fix/quickstripper-integrated-hold`, based on local main `1f22f43`. Cellar: `d41f7a88`, reopened
for the user's explicit request. Client closure question is in Cellar; no builds/deployment while it runs.

Confirmed source finding: `Entity.equals` compares only numeric entity IDs and `hashCode` returns that ID.
The integrated server and local client share a JVM and mirror the same player's ID. Quickstripper's static
`WeakHashMap<Player, Pending>` consequently treats those distinct player objects as the same key. Client
and server holds can overwrite each other's stack reference or remove each other's pending record. The
mock-player tests only ran one logical side and never exercised equal-ID player objects.

Files: `AeQuickstripper.java`, `QuickstripperTests.java`, verified API notes and current playtest checklist.
Use weak identity keys so pending use belongs to the actual player instance, with weak lifetime retained.
No new packets, input controls or enchantments. Keep existing client prediction and server batch ownership;
identity isolates their records without changing the held-input lifecycle.

Validation: reproduce colliding native player IDs with distinct stacks and pending holds, interleave actual
item-use ticks/cancellation, and prove each hold remains independent. Deliberately restore the equality-keyed
map and observe the exact new regression fail. Build and world suite after Minecraft closes; merge locally
and deploy the tested jar. Physical mouse input remains a client check, reported separately from world tests.

Intended commit: `Isolate Quickstripper holds by player identity in integrated clients`.

Reproduction: both new equal-ID fixtures passed with weak identity keys. Restoring the old synchronized
`WeakHashMap` failed exactly those two tests: one player overwrote the other hold, and a mirror with only
native item use erased the server hold. The rest of the 520-test suite still passed. The production source
was restored in `finally`; final `build runGameTestServer` passed with 616 unit tests and all 520 world
tests. Physical input is still a client check, not claimed as automated by these native-player fixtures.

Closure: the Cellar response had not arrived after the requested five-minute wait, but the native process
list and `run/logs/latest.log` both confirmed Minecraft shutdown before building. The rebuild condition
was resolved by direct observation; no user answer was fabricated in Cellar.
