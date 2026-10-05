# Free altar actions in Creative

## Change plan — 2026-10-03

- Goal: every altar action is free while the acting player has Creative's infinite-material ability,
  as requested in this chat. Base `f47c3d0`; branch `feat/creative-altar-actions`.
- Scope: altar-specific purse policy, commit/client verdicts, staged charges and final consumption,
  extraction/curse blank carriers, inscription offerings and library source, repair, artifact recipes,
  automatic offering preparation, Mending filing and split-book filing, screen prices and gametests.
- Decisions: waive essence, XP, lapis, reagents, artifacts, elytra and blank carriers. Creative library
  inscription copies its actual stored carrier, preserving components. Keep required room roles/counts,
  valid items/selections, enchantment compatibility/ceilings, risk, library presence/capacity and ritual
  timing. Explicit storage transfers still move their items. Keep exemption local to the altar;
  Survival and other crafting surfaces retain their existing costs. Recheck current abilities on server.
- Validation: zero-balance/zero-material menu commits through real ritual ticks; retained stocked
  resources; Rune/Mantle craft, library transfer, extraction and curse carriers, item/wing repair,
  instant offers/reroll, artifact recipes, Mending/split filing; Survival refuses unavailable payment;
  required room and item restrictions still apply; falsify new live regressions; build and gametests.
- Intended commit: `Make altar actions free in Creative mode`.

No matching open Cellar entry exists; this explicit chat request authorizes the change.

## Implemented behavior

The altar checks `Player.hasInfiniteMaterials()` on the server and uses the same ability for previews.
Creative commits need no essence, XP, lapis, pedestal reagents, artifact, elytra, blank book or blank Rune.
Staged work retains its normal timing, particles and outcomes without taking installments. Extraction
still removes the selected power and hands over its correct carrier; curse risk and lock rules remain.

Creative inscription from a shelf retains the actual stored carrier. Required library entries still
need to exist. Copies preserve all carrier components; no temporary withdrawal/reinsert can lose a
bond or race a shelf mutation. Creative Phantom Mantle crafting copies an offered elytra's wear without
spending it, or starts with fresh wings if none is offered. Item and wing repair fully restore the
selected pool without materials, leaving the other pool alone. All eight artifact recipes work on
empty pedestals. Offering preparation reports ready instead of moving unnecessary stock.

Split-book filing and owed-Mending filing waive their extra blank books. Explicit filing, withdrawal
and supply transfers still move the selected physical items. Shelf capacity, room role/count gates,
compatibility, one-item checks, level ceilings and recipe IDs remain enforced. Ordinary Survival
prices and resources remain unchanged; an open Creative menu cannot authorize a later Survival click.

The screen displays **Free in Creative**, suppresses waived ingredient shortages and shows zero row
prices. Vanilla-style instant offers still call `onEnchantmentPerformed` to reseed, but pass zero:
the pinned 26.2 method subtracts its argument even for Creative players.

## Verification

`gradlew build runGameTestServer` passes **583 unit tests and 396 required gametests**. Fourteen new
live fixtures use real connected players with Creative abilities, server menu clicks and actual altar
ticks. They cover all three extraction profiles/carriers, curse-to-book, reagent retention, zero-stock
Phantom Mantle Rune craft, retained shelf carrier/components, both repair pools, every table offer and
reroll, all eight artifact recipes, Mending and split filing, and server mode/item restrictions. A
Survival repair quote followed by a switch to Creative retains even changed pedestal material.

Deliberate falsification produced the expected failures: six fixtures rejected charged Creative
checkpoints; five caught broken repair, artifact, blank-book and XP exemptions; one caught stale
Creative authorization; one caught consumed library cargo; one caught repair material consumption
after switching to Creative. Each mutation was restored in a finally block before the final successful
build. Logs live in `build/creative-falsification-*.log` and `build/creative-altar-final.log`.

Existing Survival, carrier, ritual timing, risk and custody checks remain in the passing suite. Screen
compilation and localization are verified; rendered client layout remains a manual check.
