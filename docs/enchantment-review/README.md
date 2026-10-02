# Enchantment design reference

[Overview](../OVERVIEW.md) · [Roster](CATALOG.md) · [Core powers](01-core-powers.md) · [Power and utility](02-power-and-utility.md) · [Standard enchantments](03-standard-enchantments.md) · [Artifacts](04-artifacts.md)

Persistent design reference for this mod's enchantments. Each entry contains its category, carrier, supported
items, levels, effect, limits, and backlash. Reviewed designs and draft designs are marked separately.
Implementation differences are recorded beside the relevant entry.

## Scope

- **Included:** all 41 registered Aetherial Enchanting enchantments, including seven curses, and an intake
  list for future enchantments.
- **Excluded:** Minecraft enchantments above their vanilla cap. Those are vanilla enchantments at
  **Aetherial tier**, not Aetherial enchantments. Their ceilings, balance, and backlash are outside this review.
- **Artifacts:** [editable proposals](04-artifacts.md) cover selected mod enchantments, with separate optional
  gates for Minecraft Aetherial-tier upgrades. Artifact names, sources, recipes, and consumption remain draft.
- **Current work:** design reference and code-drawn sprite assets. Gameplay, data, recipes, and lookup filters
  are unchanged. [Sprite reference and generator](art/README.md).

## Classification

| Field                 | Definition                                                                                                                                                            |
| --------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Standard enchantment  | Enchantment outside the agreed Aetherial groups, including bounded utility, numerical bonuses, and curses. Does not introduce Aetherial instability backlash.         |
| Aetherial enchantment | A major change to combat, survival, movement, harvesting, or progression. Backlash is available but is specified individually; safe Aetherial enchantments can exist. |
| Book                  | Enchantment carrier available to both Standard and Aetherial enchantments.                                                                                            |
| Rune                  | Carrier reserved for the most transformative Aetherial mechanics; a subset of Aetherial enchantments.                                                                 |
| Aetherial tier        | Over-cap enchantment level. For Minecraft entries, this does not turn the enchantment into an Aetherial enchantment.                                                  |
| Access                | Acquisition and application routes, specified independently of category and carrier.                                                                                  |
| Origin                | Registry namespace/mod. Does not determine category, carrier, or access.                                                                                              |

**Classification is settled for the current roster:** entries in [Core powers](01-core-powers.md) and
[Power and utility](02-power-and-utility.md) are Aetherial; every other enchantment is Standard, including
the seven curses. This gives **24 Aetherial and 17 Standard** registered enchantments. Future entries start
as Standard unless reviewed into one of the Aetherial groups.

**Pullback is Standard. Ricochet is Aetherial.** Phantom Mantle, Aim Assist, and Renewal use runes.
Recall, Double Hook, Auto-Smelt, Vision, Suspend, and Longreach are Aetherial enchantments.
Classification follows the effect, rather than namespace, altar access, or tooltip color.
These labels introduce no separate per-item tier axis.

An item can have instability backlash from its eligible enchantments. Adding a Standard enchantment does not
create that risk; another enchantment or a vanilla Aetherial-tier upgrade can still make the item dangerous.
The existing vanilla-tier system is preserved outside this review.

## Carriers and application

- Runes can be crafted at an altar or obtained through exploration.
- Rune application requires a separate special block. Whether that block is a multiblock remains open.
- Books can carry Standard or Aetherial enchantments; book transport does not settle enchanting-table access.
- Individual acquisition routes, application costs, and rune storage/extraction rules follow the enchantment list.
- Every artifact must be findable as a finished item; selected artifacts can also be crafted. The
  [artifact reference](04-artifacts.md) proposes adventure loot entities, rare mob drops, chest finds,
  optional recipes, and selected enchantment/rune requirements.

## Backlash reference

An entry specifies its trigger, consequence, and integrity cost. Category and carrier do not supply an
automatic consequence. A currently safe enchantment keeps no backlash unless a tailored consequence fits
its mechanic and is agreed; classification alone never forces a penalty.

Existing provisional tuning, before Grounding:

| Parameter                                     | Current value                           |
| --------------------------------------------- | --------------------------------------- |
| Base chance while integrity remains           | 5%                                      |
| Added chance per level above the ordinary cap | 5 percentage points                     |
| Chance at zero integrity                      | At least 75%, capped at 95%             |
| Ordinary drain                                | 1 integrity per firing                  |
| Multiple eligible enchantments                | Separate rolls on the applicable action |

These values describe the existing shared system, not a new balance decision. Grounding alters the chance.
Specific damage or wear consequences are listed in the entries rather than hidden inside a generic penalty.
Minecraft upgrade-specific consequences are outside this document.

## Sections

| Section                                              | Contents                                                                                                                                                                         | Status                                                                         |
| ---------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------ |
| [Core powers](01-core-powers.md)                     | Phantom Mantle, Stasis, Aim Assist, Soulbound, Ricochet, Renewal                                                                                                                 | Reviewed design; changes not implemented                                       |
| [Power and utility](02-power-and-utility.md)         | Grounding, Vein Mining, Timber, Siphon, Arcing, Pilfer, Airborn, Pearlshot, Echo, Harvester, Longreach, Suspend, Autoloader, Cinderline, Vision, Auto-Smelt, Double Hook, Recall | All categories reviewed; unresolved carrier/tuning parameters marked per entry |
| [Standard enchantments](03-standard-enchantments.md) | Windbreaker, Pullback, Rocketeer, Bubblestream, Replanter, Wrangler, Landmark, Highstep, Climber, Furrow                                                                         | All Standard categories reviewed; carrier/tuning separate; no backlash         |
| Curses                                               | Seven curses, ordered by drawback severity                                                                                                                                       | Standard categories reviewed; severity/tuning review pending                   |
| New-enchantment intake                               | 36 named ideas and two support extensions                                                                                                                                        | Behavior review pending                                                        |
| Access and rune application                          | Per-enchantment acquisition plus the separate rune block                                                                                                                         | Later                                                                          |
| [Artifacts](04-artifacts.md) | 20 findable final artifacts (eight also craftable), three findable ingredients, 21 proposed gates, optional vanilla-tier reuse, and code-drawn sprites | Current review; all artifact choices are proposals |

Order reflects overall gameplay impact at the strongest available mechanic, not a numerical DPS score.
Each registered mod enchantment appears once; level-specific effects are described within its entry.
Ranks can be revised without changing category or strength. Keep each agreed group in one reference file;
small review batches do not create separate categories or documents.

## Entry structure

Use the same structure for additions:

| Field              | Content                                                          |
| ------------------ | ---------------------------------------------------------------- |
| Name / ID          | Stable enchantment identifier; Cellar ID until registered        |
| Design status      | Draft or reviewed, with unresolved parameters named explicitly   |
| Category / carrier | Standard or Aetherial; Book or Rune                              |
| Items / levels     | Supported equipment and normal/declared maximum                  |
| Effect             | Behavior and per-level values                                    |
| Limits             | Conditions, exclusions, costs, and interactions                  |
| Backlash           | Trigger, chance reference, consequence, integrity drain; or none |
| Presentation       | Item icon, targeting cues, or other player-visible requirements  |
| Implementation     | Difference between the documented design and current code        |

Fields remain directly editable. Completed sections retain their information as reference entries;
review questions stay in chat rather than becoming answer forms inside the specs.

## Cellar coverage

| Entry    | Design area                                                   | State                                                                                            |
| -------- | ------------------------------------------------------------- | ------------------------------------------------------------------------------------------------ |
| 72d3d0f7 | Standard/Aetherial classification and backlash eligibility    | All 41 registered categories settled: 24 Aetherial, 17 Standard; runtime filtering unimplemented |
| c86a7331 | Rune subset, exploration/crafting, separate application block | Core rune assignments recorded; application details later                                        |
| 53919e96 | Ordinary enchanting access versus altar-only lookup access    | Independent access review later                                                                  |
| 37ced4b4 | Artifacts for selected enchantments/runes | All artifacts findable; 20 final proposals, eight optional recipes; sources, gates, rarity, and consumption await review |

## Sources and authority

Baseline: main at e70fe27, 2026-10-01.

- [Existing enchantment spec](../overview/09-new-enchantments.md): implementation-era behavior and decisions.
- [Instability and integrity](../overview/08-instability-backlash-and-integrity.md): shared system.
- [Lookup](../overview/15-enchantment-lookup.md) and [Inscription](../overview/16-inscription-choose-the-glyph-build-the-rite.md): current access/application.
- [Registrations](../../src/main/java/aetherial/enchant/AeEnchantments.java),
  [backlash mapping](../../src/main/java/aetherial/enchant/BacklashFlavour.java),
  [chance tuning](../../src/main/java/aetherial/enchant/BacklashChance.java),
  and matching handlers/data: current implementation.

Reviewed entries here take precedence over older design prose for their subjects. Current category
assignments are settled. Unresolved carrier, tuning, severity, and access choices are identified separately;
classification confirmation does not settle them. Current implementation is labeled separately and is not
changed by documenting a design.

## Change record

| Field           | Record                                                                                                                                        |
| --------------- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| Goal | Draw vanilla-style artifact/ingredient sprites and reconstruct the supplied rune as an icon-free calcite tablet with an embedded amethyst vein through code; preserve the permanent code-only art rule |
| Files | AGENTS.md, CLAUDE.md, tools/generate_artifact_sprites.py, 24 item PNGs, art previews/references/reports, and artifact/index links |
| Base / branch   | main at e70fe27 / docs/enchantment-design-review                                                                                              |
| Validation | Study pinned vanilla textures; verify 23 native 16px sprites, rune-only 32px with coarse calcite/amethyst pixels and an opaque glyph face, binary alpha, bounded palettes, unique sprites, deterministic regeneration, links, and unchanged gameplay |
| Intended commit | art: draw vanilla-style artifact sprites in code |
| Delivery state | Design documentation and reproducible sprite assets; gameplay unchanged; Minecraft client appearance untested |
