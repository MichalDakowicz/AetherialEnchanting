# Prospector implementation plan

Goal: implement Cellar `32702f1c` as an Aetherial altar-only pickaxe Book, I–III. Mining stone or deepslate has a 5/10/15% chance to outline ores within eight blocks for three seconds, visible through walls only to the miner. Successful activations share a five-second cooldown. One base backlash roll per activation adds one false ore outline on a random non-ore solid block while retaining the real outlines, with the ordinary integrity cost.

Branch: `feat/cellar-enchantments`. Scope: server mining/reveal helper and game-free rules, owner-only snapshot payload and client outline rendering, enchantment/profile and backlash definitions, timing/item tags, registration, language and ritual motif, game/unit tests and current references.

Implementation: use the successful block-drop path rather than the cancellable pre-break event, keep bounded loaded-chunk scanning server-side, and send only one immutable expiring snapshot to the miner. Fake outlines share real outline presentation and never mutate blocks. A distinct derived reveal action prevents ordinary block-breaking cancellation or a second Unbreaking roll. Client extraction reads active positions; geometry submission reads only extracted state and uses an explicitly depth-free line pipeline.

Validation: verify pinned APIs; build and full game tests for real stone/deepslate mining, tier chance boundaries, eligible tool, cooldown, actual ore tag scan, fake non-ore addition and integrity spend, owner-only payload data, expiry and category. Falsify the server reveal path and restore before final verification. Rendered through-wall outline appearance and network delivery remain manual client checks.

Intended commit: `Add Prospector ore reveals and false-ore backlash`.

Verified: 608 unit tests and 481 required game tests passed; disabling the reveal listener failed all three positive reveal/backlash/cooldown regressions, and the restored full suite passed. Through-wall appearance and connected-client delivery remain manual checks.
