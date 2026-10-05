# Preparation costs and artifact supply across a loadout

[Core recipes](CORE-RECIPES.md) · [Recipe identities](RECIPES.md) · [Current artifacts](../enchantment-review/04-artifacts.md) · [Overview](../OVERVIEW.md)

**Status: docs-only balance revision, 2026-10-03.** The user wants meaningful preparation costs without
repeating an exceptional expedition bill on every armor piece and tool. This revision supersedes the
earlier core ×1/×2/×4 material growth and ×6/×8/×10 currency premiums. The linked core and optional artifact
recipes carry the revised quantities; the supply table below carries the proposed rarity changes.
No recipe data, loot table, encounter frequency or gameplay constant is changed.

## Price the equipment set, not only one inscription

Supported item breadth and expected copies are different. Ten chestplate materials still occupy one chest
slot; Renewal and Soulbound can justify separate copies on armor, weapons and working tools. Use a typical
loadout as the budget, then allow extra copies to cost the same per item. The copy counts below are tuning
benchmarks, not restrictions on legal targets or a requirement to enchant every supported item.

| Power          | Supported equipment                   | Copies to budget for                                      | Cost direction                                                                                    |
| -------------- | ------------------------------------- | --------------------------------------------------------- | ------------------------------------------------------------------------------------------------- |
| Phantom Mantle | Chestplates                           | 1 main chestplate                                         | Physical wings and End discovery already carry the progression cost; modest diamond reinforcement |
| Stasis         | Chestplates and elytra                | 1 main chest item; sometimes 2 alternatives               | One survival focus per preparation, modest level growth; no escalating totem stack                |
| Aim Assist     | Bows and crossbows                    | 1–2 ranged weapons                                        | Moderate precision supplies and an attainable Prism                                               |
| Soulbound      | Supported Vanishing-enchantable items | 6–10 selected carried items                               | No netherite or Echo Shard per protected item; the Anchor carries its survival investment         |
| Ricochet       | Bows and crossbows                    | 1–2 ranged weapons                                        | Renewable rebound materials and a repeatable combat artifact                                      |
| Renewal        | Durability-enchantable items          | 8–12 armor pieces, weapons and tools across a working set | Renewable ordinary supplies, a renewable Vessel craft and no extra core currency premium          |

Count only items on which the player wants the effect. Renewal repairs the enchanted item's existing
integrity while it is held or worn; one Renewal chestplate does not maintain every tool. It does not repair
ordinary durability or idle inventory. Its continuing personal-essence expense remains part of the price.
Soulbound likewise protects each enchanted carried item separately.

For the ordinary catalogue, retain its modest two-offering recipes and linear level growth. Grounding's
clay/copper and everyday armor enchantments' commodity supplies suit repeated copies. A single-slot utility
can carry a modest specialist ingredient; broad-use maintenance should not acquire a rare ingredient on
every level. Category and a long list of compatible item IDs do not independently multiply the bill.

Use these rules for later additions:

- Budget 8–12 copies of broad maintenance or protection, 1–3 copies of working tools or weapons, and one
  copy of a slot-specific utility. Adjust for the actual build, shared artifact and source availability.
- Put the exceptional input into one first-preparation focus. Scale renewable working materials with
  level; upgrade credit avoids repaying that focus. Keep one artifact for every independent fresh copy.
- Count artifact construction, enchantment materials, currency and application together. A found artifact
  skips construction; its ingredients are not also charged as enchantment offerings.
- A scarce source needs a higher reward chance than a plentiful mob source. A useful artifact should not
  require several rare sources before it can serve its one ordinary equipment slot.

## Core currency still has a level cost

The registered rarity band and existing sum-of-squares level curve already make III more expensive than I.
Use ×2 for Phantom Mantle/Stasis, ×1.5 for Aim Assist/Ricochet, and ×1 for Soulbound/Renewal. ×1 retains the
ordinary preparation price; it is not free preparation. Round cumulative prices up to whole points before
subtracting upgrade credit, so direct and staged preparation agree.

Current [InscriptionCost](../../src/main/java/aetherial/enchant/InscriptionCost.java) uses
`3 × rarity × (1² + … + L²)` essence and `4 × rarity × (1² + … + L²)` XP for fresh within-range preparation.
The generated [Renewal definition](../../src/generated/server/data/aetherial/enchantment/renewal.json)
currently gives rarity band 4. Fresh Renewal III therefore proposes **168 essence and 224 XP points**,
compared with 1,344 essence and 1,792 XP under the previous ×8 proposal. These are points, not XP levels.
Application and upkeep retain their existing separate prices; normal core I–III do not need Tomes.

## Nine-item Renewal III budget

Use four armor pieces plus a sword, pickaxe, axe, shovel and hoe as a concrete nine-copy check. This is a
budget example for a player who wants integrity maintenance on that set, not a mandatory build. Each copy
still needs its own Rune and Vessel; one already paid Rune cannot supply nine simultaneous enchantments.

| Payment                               | One fresh Renewal III                                                | Nine fresh copies                                                        |
| ------------------------------------- | -------------------------------------------------------------------- | ------------------------------------------------------------------------ |
| Carrier and artifact                  | 1 blank Rune + 1 Essence Vessel                                      | 9 blank Runes + 9 Essence Vessels                                        |
| Additional preparation materials      | 6 Prismarine Shards + 6 Honeycomb + 12 Glow Berries + 6 Gold Nuggets | 54 Prismarine Shards + 54 Honeycomb + 108 Glow Berries + 54 Gold Nuggets |
| If all Vessels are crafted            | 1 Nautilus Shell + 1 Ghast Tear + 4 Prismarine Crystals              | 9 Nautilus Shells + 9 Ghast Tears + 36 Prismarine Crystals               |
| If all blank Runes are crafted        | 1 Calcite + 1 Amethyst Shard                                         | 9 Calcite + 9 Amethyst Shards                                            |
| Preparation currency                  | 168 essence + 224 XP points                                          | 1,512 essence + 2,016 XP points                                          |
| Existing Rune application currency    | 144 essence + 108 XP points                                          | 1,296 essence + 972 XP points                                            |
| Preparation plus application currency | 312 essence + 332 XP points                                          | 2,808 essence + 2,988 XP points                                          |

Found finished Vessels replace the optional construction row, one for one. Existing owned blank Runes
likewise need no new blank-carrier craft. The equipment itself and later operating essence are separate.

The previous III proposal required **36 Hearts of the Sea, 72 Ghast Tears and 72 Gold Blocks** in the
enchantment offerings alone for this set. Crafting its nine Vessels added another nine hearts and tears.
The revised combined preparation and artifact bill needs **zero Hearts of the Sea, nine Ghast Tears and
six Gold Ingots' worth of nuggets** when all nine Vessels are crafted. The ocean/Nether supply work remains,
but completing more armor pieces no longer means repeating a treasure-only heart requirement.

## Ten-item Soulbound check

Ten fresh Soulbound preparations need ten separate Runes and Anchors. If all carriers and Anchors are
crafted, their combined construction and enchantment materials are **10 Totems of Undying, 10 Iron Chains,
20 Crying Obsidian, 40 Soul Sand, 20 Bones, 20 Iron Ingots, 10 Calcite and 10 Amethyst Shards**. This is an
aggregate supply budget, not an extra artifact-construction charge when using a found Anchor.

With current rarity band 4, preparation costs 120 essence and 160 XP points across the ten copies. Existing
Rune application adds 160 essence and 120 XP: **280 essence and 280 XP points combined**. One consumed
survival focus per protected item remains meaningful, without ten netherite ingots and ten Echo Shards
alongside it. The reviewed per-item rescue and returned wear remain unchanged.

## Artifact supply proposals

All 20 artifacts keep a direct finished-item find route. The same eight retain optional craft routes;
the other twelve remain find-only. Gates, one-use payment, actual-death eligibility, shared mob pools and
single-claim relics stay as reviewed. This table changes proposed supply, not power effects or carrier types.

The current column cites the [implemented artifact reference](../enchantment-review/04-artifacts.md) and
[encounter defaults](../enchantment-review/implementation-artifacts.md). Proposed rates are starting values
for later playtests. Copies count per enchantment: a Spindle spent on Timber cannot also pay Harvester.

| Artifact / use                               | Copies to budget for | Current direct-find default                                         | Proposed direct-find default                                                                  |
| -------------------------------------------- | -------------------- | ------------------------------------------------------------------- | --------------------------------------------------------------------------------------------- |
| Skybound Heart / Phantom Mantle              | 1                    | Drifting Reliquary: 1/128 outer End chunk trials                    | 1/64 trials; one guaranteed Heart per valid unclaimed reliquary                               |
| Still Hourglass / Stasis                     | 1–2                  | Silent Reliquary: 1/24 Overworld chunk trials before city scan      | 1/12 trials before the same Ancient City scan; one guaranteed Hourglass                       |
| Hunter's Prism / Aim Assist                  | 1–2                  | 1% per eligible Shulker death                                       | 6% finished Prism; separate 12% Seeker's Eye outcome in the same pool                         |
| Soul Anchor / Soulbound                      | 6–10                 | 3% per eligible Evoker death                                        | 20% finished Anchor; the revised optional craft remains the reliable repeat route             |
| Rebound Core / Ricochet                      | 1–2                  | 8% per eligible Breeze death                                        | 18% finished Core, in the shared Breeze artifact pool                                         |
| Essence Vessel / Renewal                     | 8–12                 | 8% per qualifying buried-treasure chest                             | 35% finished Vessel; renewable optional shell/tear/crystal craft for the remaining set        |
| Nullstone / Grounding IV                     | 6–10                 | Quiet Monolith: 1/1024 Overworld chunk trials before cavern scan    | 1/96 trials before the same cavern/open-space search; one guaranteed Nullstone                |
| Deepcore Geode / Vein Mining                 | 2–3                  | Buried Reliquary: 1/32 Overworld chunk trials before mineshaft scan | 1/12 trials before the same mineshaft scan; one guaranteed Geode                              |
| Verdant Spindle / Timber V and Harvester III | 2–3 combined         | 8% per qualifying mansion chest                                     | 20% finished Spindle; Ancient Root ingredient trials rise from 1/96 to 1/32 old-growth chunks |
| Crimson Chalice / Siphon III                 | 1–2                  | 8% per qualifying mansion chest                                     | 15% finished Chalice; retain the Ghast Tear/gold/wart craft                                   |
| Forked Stormstone / Arcing III               | 1–2                  | 4% per eligible Breeze death                                        | 10% finished Stormstone, in the shared Breeze artifact pool                                   |
| Usurper's Coin / Pilfer III                  | 1–2                  | 5% per eligible Ravager death                                       | 12% finished Coin; retain actual-kill-only access                                             |
| Stormglass / Airborn II–IV                   | 1–2                  | 1% per eligible Phantom death                                       | 6% finished Stormglass; separate 12% Storm Plume outcome in the same pool                     |
| Rift Pearl / Pearlshot                       | 1–2                  | 2% per eligible Enderman death                                      | 5% finished Pearl; keep the ordinary per-shot pearl expense separate                          |
| Echo Bell / Echo III                         | 1–2                  | Resonant Chime: 1/32 Overworld chunk trials before geode scan       | 1/16 trials before the same geode scan; one guaranteed Bell                                   |
| Horizon Dial / Longreach III                 | 1                    | 6% per qualifying stronghold-library chest                          | 40% finished Dial; a scarce library should offer a credible one-helmet reward                 |
| Clockwork Scarab / Autoloader II             | 1–3 crossbows        | 8% per qualifying Trial Chamber chest                               | 20% finished Scarab; retain the renewable rod/copper/redstone craft                           |
| Emberheart / Cinderline                      | 1                    | 5% per eligible large Magma Cube death                              | 10% finished Emberheart; medium/small descendants still do not roll                           |
| Abyssal Iris / Vision II                     | 1                    | 3% per eligible Guardian death                                      | 8% finished Iris; renewable ordinary Guardians remain the source                              |
| Furnace Ember / Auto-Smelt                   | 1–3 tools            | 5% per eligible Blaze death                                         | 12% finished Ember; renewable supply supports separate working tools                          |

Encounter denominators are **selection trials**, not the probability of a reward in every chunk or a
guaranteed number per structure. The existing biome, structure, block and open-space checks can reject a
selected trial. Valid relics still award one finished item, once. No refill, breaking reroll or per-player
duplicate is added. These revisions retain new-chunk generation; existing explored chunks are unchanged.

Mob percentages are absolute, without Looting. Shulkers have an 18% combined rare-reward pool, Breezes 28%,
and Phantoms 18%; each death awards at most one listed rare outcome. A Seeker's Eye or Storm Plume crafts
one artifact with the corresponding supplies, rather than paying an additional artifact fee. Mansion
artifact chest draws remain independent, so a chest can contain both different artifacts. Reopening any
chest never rerolls it. Prepared Rune discovery remains an optional shortcut at its current separate rate;
the loadout budget does not depend on winning that rarer reward.

For one repeated eligible source with chance `p`, `N / p` is the mean number of opportunities for `N`
direct drops, not a promise or a limit. Ten Anchors by the 20% find route alone average 50 eligible Evoker
deaths; ten Vessels by the 35% chest route alone average about 28.6 treasure chests. Those numbers explain
why their [optional recipes](RECIPES.md#eight-craftable-artifacts-candidate-recipe-revisions) also need to
work for repeated copies. A higher chest percentage alone would not fix Renewal's treasure-only craft.

## Review and validation

The revised Anchor uses one Totem of Undying, two Soul Sand and two Iron Ingots. The revised Vessel uses
one Nautilus Shell, one Ghast Tear and four Prismarine Crystals. Neither requires an Echo Shard or Heart of
the Sea. Their materials keep distinct survival and reservoir identities; acquiring them does not require
already owning Soulbound or Renewal. The other six optional recipes retain their current candidate rows.

Before implementation, test one chest-slot power, two ranged weapons, nine Renewal III copies and ten
Soulbound copies as complete bills. Include application, eligible-source scarcity, expected misses and
ordinary renewable supply; check single-focus upgrade credit and shared rare pools. Confirm actual relic
density and time to assemble these sets in play, especially Nullstone's broad demand. These are balance
targets and source-based arithmetic checks, not measured survival grind times.
