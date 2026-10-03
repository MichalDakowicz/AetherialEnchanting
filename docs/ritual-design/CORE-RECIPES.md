# Core preparations: costs sized for a loadout

[Recipe catalogue](RECIPES.md) · [Loadout balance](LOADOUT-BALANCE.md) · [Ritual catalogue](README.md) · [Reviewed core powers](../enchantment-review/01-core-powers.md) · [Artifact authority](../enchantment-review/04-artifacts.md) · [Overview](../OVERVIEW.md)

**Status: docs-only cost proposals, revised 2026-10-03.** Preparation should be a meaningful investment
without charging an exceptional expedition bill for every armor piece and tool. This revision reduces
repeat costs most for Renewal and Soulbound, while keeping larger single-slot survival and wing investments.
The [loadout balance review](LOADOUT-BALANCE.md) explains expected copies and proposed artifact supply.
Reviewed effects, item support, carriers, levels, backlash and artifact gates remain unchanged.

The full bill shows the physical carrier, final artifact, additional materials and currency together.
The artifact focuses the transformation; the blank Rune becomes the transport carrier. Distinct material
roles keep the ritual interesting without requiring a large pile of rare resources in every offering slot.

## Carrier and artifact rules

The [reviewed core powers](../enchantment-review/01-core-powers.md) and
[artifact authority](../enchantment-review/04-artifacts.md) define this exact mapping:

| Power          | Carrier to prepare | Final artifact consumed on fresh preparation | Levels / supported target                |
| -------------- | ------------------ | -------------------------------------------- | ---------------------------------------- |
| Phantom Mantle | 1 blank Rune       | 1 Skybound Heart                             | I; chestplates                           |
| Stasis         | 1 blank Rune       | 1 Still Hourglass                            | I–III; chestplates and elytra            |
| Aim Assist     | 1 blank Rune       | 1 Hunter's Prism                             | I–III; bows and crossbows                |
| Soulbound      | 1 blank Rune       | 1 Soul Anchor                                | I; supported Vanishing-enchantable items |
| Ricochet       | 1 ordinary Book    | 1 Rebound Core                               | I–III; bows and crossbows                |
| Renewal        | 1 blank Rune       | 1 Essence Vessel                             | I–III; durability-enchantable items      |

- Prepare the five Rune powers at the altar on their physical Rune carrier. A Rune power cannot be
  crafted onto a Book or directly onto equipment there. Apply its prepared Rune at the separate Rune Inscriber.
- Ricochet stays Book-carried. Its paid Book can use the existing Book application route. A permitted
  direct inscription onto equipment pays the full fresh recipe but uses that equipment as the target,
  without also charging an ordinary Book. Ricochet is not promoted to Rune because its recipe is expensive.
- One named artifact is consumed when a fresh preparation first enters its gate. Every listed core gate
  begins at I. A fresh II/III preparation therefore still needs one artifact, not two/three/four.
- Upgrading a paid carrier or paid item already inside that gate does not charge its artifact again.
  Applying, extracting or transporting that paid power does not refund or duplicate the original artifact.
- A blank Rune becomes one prepared Rune; application consumes that prepared Rune once. There is no
  second blank Rune or artifact bill at application. Extraction uses its matching blank carrier as usual.
- An Aetherial Tome is a separate progression payment for an actual permitted over-cap step. It is not
  an artifact, a Rune, or a substitute for either. Normal Stasis/Aim Assist/Ricochet/Renewal II–III are
  within their reviewed ranges and do not gain a Tome requirement merely for having a higher numeral.
- Finding an already prepared Rune/Book remains finding a paid power. The new craft price is not charged
  retroactively to that reward, a transported bond or existing gear.

Skybound Heart, Still Hourglass and Rebound Core remain find-only. Hunter's Prism, Soul Anchor and Essence
Vessel retain direct find routes and optional artifact-crafting alternatives. All artifacts remain
findable. [Loadout balance](LOADOUT-BALANCE.md#artifact-supply-proposals) proposes greater supply where
several copies are useful; the [recipe catalogue](RECIPES.md#eight-craftable-artifacts-candidate-recipe-revisions)
reduces repeated Anchor/Vessel construction costs. The find/craft split and eligibility rules stay intact.

## Complete fresh level-I preparations

Each row lists **all physical inputs** for a fresh carrier. Its carrier and artifact come from the mapping
above; the remaining materials are additional inputs to the power itself, not a repeat of an artifact's
construction bill. A found artifact and a crafted artifact satisfy the same final-artifact slot.
Vanilla ingredient keys mean `minecraft:<key>`; named artifacts use the existing registered items.

| Power          | Physical carrier and artifact    | Additional consumed materials at I                                         | Proposed essence / XP preparation multiplier |
| -------------- | -------------------------------- | -------------------------------------------------------------------------- | -------------------------------------------- |
| Phantom Mantle | 1 blank Rune + 1 Skybound Heart  | 1 `elytra` + 2 `diamond` + 4 `phantom_membrane` + 4 `string` + 1 `end_rod` | ×2                                           |
| Stasis         | 1 blank Rune + 1 Still Hourglass | 1 `totem_of_undying` + 1 `clock` + 2 `gold_ingot` + 4 `sand`               | ×2                                           |
| Aim Assist     | 1 blank Rune + 1 Hunter's Prism  | 8 `arrow` + 4 `amethyst_shard` + 1 `ender_pearl`                           | ×1.5                                         |
| Soulbound      | 1 blank Rune + 1 Soul Anchor     | 1 `iron_chain` + 2 `crying_obsidian` + 2 `soul_sand` + 2 `bone`            | ×1                                           |
| Ricochet       | 1 ordinary Book + 1 Rebound Core | 4 `slime_ball` + 1 `breeze_rod` + 2 `iron_ingot`                           | ×1.5                                         |
| Renewal        | 1 blank Rune + 1 Essence Vessel  | 2 `prismarine_shard` + 2 `honeycomb` + 4 `glow_berries` + 2 `gold_nugget`  | ×1                                           |

Apply each multiplier to that power's current fresh-preparation essence and XP formula, after its existing
rarity and level calculation. Round the cumulative result up to whole points before calculating upgrade
credit. Both currencies remain point-based internally and use the existing player-scaled level preview.
×1 retains the ordinary currency bill, rather than making preparation free. These multipliers do not change
transfer/application, extraction or upkeep prices.
No universal diamond/netherite requirement is added to ordinary enchantments.

### Phantom Mantle — original wing bond

The recipe has one physical elytra and one Skybound Heart, not a choice between them. The elytra supplies
the actual wings; its current wear is captured when the Rune is prepared. Membranes and thread build the
binding seams; two diamonds reinforce its frame; an End Rod establishes the broad wing outline.
Those materials do not repair the donor elytra or copy its existing enchantments.

The blank Rune receives the completed bond and becomes a **Phantom Mantle Rune I carrying that wing wear**.
The chestplate is not an input to this altar preparation. At the Rune Inscriber, the player supplies the
paid Rune and a supported chestplate, pays the existing transfer currency and consumes the Rune once.
No second elytra, Skybound Heart or diamond is demanded there.

Later extraction preserves the bond and its current wing wear in a Rune. Moving it onto another chestplate
does not repeat the original expensive ritual or turn worn wings into fresh ones. Wing repair remains the
existing separate membrane/essence operation; it does not repay this preparation recipe.

### Other core transformations

- **Stasis:** the Hourglass arrests the falling sand. One totem-shaped trace holds the instant open;
  gold rings and clock outlines mark its beats. The totem is a fixed first-preparation input, not a new
  sacrifice at every level. Saves still consume their existing integrity, not another totem.
- **Aim Assist:** the Prism aligns separate arrow paths through an amethyst field. Pearl traces fold their
  sight lines together while crystal planes hold the alignment. These are crafting materials, not added damage,
  ammunition duplication, obstacle routing or a new per-shot pearl cost.
- **Soulbound:** the Anchor draws soul-sand traces through a crying-obsidian boundary. An iron chain
  closes around a bone-marked returning knot. The completed Rune remains inert cargo until applied;
  rescue and its reviewed integrity/durability backlash are unchanged.
- **Ricochet:** the Core sets a returning impulse; slime compresses between iron planes; Breeze Rod traces
  drive successive rebounds and the iron frame fixes their paths onto a Book glyph. It remains the reviewed
  arrow-redirection mechanic, not a Rune or a new duplication source.
- **Renewal:** the Vessel supplies the reservoir focus. Prismarine traces, living light, wax and a small
  golden network distribute its pulses into the Rune. No second rare reservoir seed is charged outside the
  artifact. It still repairs existing integrity on held/worn supported gear, paid from personal essence.

## Multilevel preparation and upgrade credit

Phantom Mantle and Soulbound remain single-level. Do not create II/III recipes for them.
For the four I–III powers, scale **renewable working materials linearly**, rather than doubling again at III.
A fixed first-preparation input is paid once and never multiplied with the working vector.

| Power      | Fixed additional input per fresh preparation | Working materials at I; multiply by requested level                       |
| ---------- | -------------------------------------------- | ------------------------------------------------------------------------- |
| Stasis     | 1 `totem_of_undying`                         | 1 `clock` + 2 `gold_ingot` + 4 `sand`                                     |
| Aim Assist | None                                         | 8 `arrow` + 4 `amethyst_shard` + 1 `ender_pearl`                          |
| Ricochet   | None                                         | 4 `slime_ball` + 1 `breeze_rod` + 2 `iron_ingot`                          |
| Renewal    | None                                         | 2 `prismarine_shard` + 2 `honeycomb` + 4 `glow_berries` + 2 `gold_nugget` |

| Requested level | Cumulative working-material factor | Fresh carrier / artifact              | Upgrade working-material difference                                    |
| --------------- | ---------------------------------- | ------------------------------------- | ---------------------------------------------------------------------- |
| I               | ×1                                 | 1 matching carrier + 1 named artifact | Fresh I also pays any fixed input                                      |
| II              | ×2                                 | 1 matching carrier + 1 named artifact | I → II adds ×1; no new fixed input/carrier/artifact                    |
| III             | ×3                                 | 1 matching carrier + 1 named artifact | II → III adds ×1; I → III adds ×2; no new fixed input/carrier/artifact |

The factor applies only to working materials. Currency still uses the existing cumulative level formula
and the power's listed premium, not this linear material factor. Upgrade credit is the target cumulative
price minus the current cumulative price. Direct III and staged I → II → III cost the same preparation
materials and currency from the same blank target; Stasis uses one totem on either route.

Concrete fresh II and III additional inputs, each with one matching carrier and one named artifact:

| Power / level  | Additional materials                                                       |
| -------------- | -------------------------------------------------------------------------- |
| Stasis II      | 1 `totem_of_undying` + 2 `clock` + 4 `gold_ingot` + 8 `sand`               |
| Aim Assist II  | 16 `arrow` + 8 `amethyst_shard` + 2 `ender_pearl`                          |
| Ricochet II    | 8 `slime_ball` + 2 `breeze_rod` + 4 `iron_ingot`                           |
| Renewal II     | 4 `prismarine_shard` + 4 `honeycomb` + 8 `glow_berries` + 4 `gold_nugget`  |
| Stasis III     | 1 `totem_of_undying` + 3 `clock` + 6 `gold_ingot` + 12 `sand`              |
| Aim Assist III | 24 `arrow` + 12 `amethyst_shard` + 3 `ender_pearl`                         |
| Ricochet III   | 12 `slime_ball` + 3 `breeze_rod` + 6 `iron_ingot`                          |
| Renewal III    | 6 `prismarine_shard` + 6 `honeycomb` + 12 `glow_berries` + 6 `gold_nugget` |

A paid Stasis I Rune upgrading to II pays one clock, two gold ingots and four sand, plus the quoted
preparation-currency difference. It pays no new totem, Still Hourglass or blank Rune. A fresh Stasis II Rune
pays one totem, two clocks, four gold ingots and eight sand, plus one Still Hourglass and one blank Rune.
A paid Renewal I → III upgrade pays four Prismarine Shards, four Honeycomb, eight Glow Berries and four
Gold Nuggets; it does not repeat the Vessel or carrier payment.

Rune upgrade paths still respect the separate workstation. A prepared Rune I can be upgraded to II at the
altar for its credited additional-material/currency difference. If the power is already on equipment,
extract it into a matching blank Rune first, upgrade that Rune at the altar, then apply it again at the
Rune Inscriber. Existing extraction and application prices remain separate, including extraction's blank
Rune. A direct altar Rune-power upgrade onto gear is not part of this proposal.

Applying a separately prepared higher-level Rune follows the existing Inscriber route. That new Rune paid
its own full fresh bill; owning a lower level on another item does not discount a separate new copy.
Ricochet's permitted direct equipment upgrades use their existing altar route with level credit.
Applying any already paid carrier never charges its preparation bill again.

## Payment and room presentation

The preview shows the carrier, artifact, every additional input and both currency prices explicitly.
Bulk materials occupy real offerings; the spectacle cannot stand in for absent inventory. Phantom Mantle
has six distinct offering types, including its Heart and elytra, with the blank Rune in the worked-item slot.
The room needs actual offering capacity, not a new symmetrical pattern or a new diminishing pedestal-count gate.
Unstackable inputs occupy separate offering slots. Stasis III uses one totem; level growth does not duplicate
that fixed focus. Bulk quantities respect actual stack sizes and available pedestal capacity.

Currency and ordinary ritual materials follow the existing checkpoint-payment model. The final artifact
is consumed with successful preparation; Phantom Mantle's physical elytra likewise moves only when the bond
completes. Interruption preserves the target and every input not yet consumed. These deterministic preparations
do not acquire a new failure roll, item destruction, permanent curse lock or gameplay backlash merely because
their ceremonies are expensive.

The working artifact stays visibly at the focal source until committed into the completed power. For Phantom
Mantle, other offerings build the wing frame first, the physical wing outline unfolds, and the Heart's final
pulse closes the bond into the Rune. At later Rune application, show the paid glyph's imprint; do not animate
another sacrificed Heart or donor elytra that is neither required nor present.

Integrity refill, Renewal's operating essence and ordinary durability/wing repair remain recurring upkeep.
They get no netherite, diamond, totem, Heart of the Sea or replacement-artifact fee from these recipes.

## Review boundary

The user has selected moderate preparation costs sized for how often a power is applied. The bills and
[loadout budget](LOADOUT-BALANCE.md) make that direction reviewable. Exact quantities, ×1/×1.5/×2 currency
premiums and artifact supply remain tuning proposals; no recipe JSON, loot chance, effect or balance
constant changes here. Reviewed core and artifact pages remain authorities for behavior, carriers and
gates; this candidate design owns the proposed preparation costs and linked acquisition revision.
