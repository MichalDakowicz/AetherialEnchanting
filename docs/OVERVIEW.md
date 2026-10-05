# Aetherial Enchanting — overview

Decided across the design sessions of 2026-09-20. Everything in the numbered section pages is
confirmed by the user unless it sits under [Still open](overview/OPEN-QUESTIONS.md). The Cellar
entries for this repo are the _work items_; the section pages are the reasoning behind them, so a
Cellar line should stay one sentence and point to the relevant section.

> **Find sections by title, not by number.** The spec was restructured once already and the numbers
> moved; several Cellar lines written before that still quote the old ones. New sections are appended
> at the end rather than inserted, so existing numbers stay put from here on — but the title is the
> reliable reference.

## Enchantment design reference

[Enchantment design reference](enchantment-review/README.md) separates Standard/Aetherial enchantments,
book/rune carriers, backlash, and acquisition routes. [Core powers](enchantment-review/01-core-powers.md)
records the reviewed designs; [Power and utility](enchantment-review/02-power-and-utility.md) contains all
18 powers in that group. [Cellar additions](enchantment-review/05-new-enchantments.md) records eighteen further
implemented powers, including Aetherial Frostbite, Lightning Strike, Shepherd and Prospector. Other additions are Standard,
as are the ten in [Standard enchantments](enchantment-review/03-standard-enchantments.md) and
seven curses. All 59 current categories are settled: 28 Aetherial and 31 Standard. Remaining carrier and
tuning choices are recorded separately.
Renewal belongs to the core Rune group. The [roster](enchantment-review/CATALOG.md) preserves remaining powers
and future additions. Safe Aetherial enchantments keep no backlash unless a tailored consequence is agreed.

Minecraft enchantments above their vanilla cap are **Aetherial tier**, not Aetherial enchantments, and stay
outside this classification review. They may return for artifact requirements later. Reviewed entries in
the reference supersede older design prose for their subjects; implementation differences are recorded
separately. The [artifact reference](enchantment-review/04-artifacts.md) is the current design review:
20 directly findable relics, eight optional crafting recipes, world loot entities, rare mob drops, chest
finds, and selected enchantment/rune gates.
Its direct find routes, acquisition rates, eight existing recipes and one-use gates are implemented.
Further optional recipe revisions remain separate proposals.

## Ritual design candidates

[Ritual identities and magical spectacle](ritual-design/README.md) explores distinct tasks, material roles,
artifact ceremonies, flames and power surges for Cellar `318b8fc3`. It is a docs-only candidate catalogue,
separate from the confirmed numbered specification. Scene choices and any later gameplay changes remain open.

[Recipe identities](ritual-design/RECIPES.md) proposes distinct thematic offerings for all 41 mod and 43
vanilla enchantments, optional artifact-recipe revisions, and supporting-item directions. Known recipes
replace the generic gem mix in this candidate design; current implemented recipes remain unchanged.

[Core preparations](ritual-design/CORE-RECIPES.md) gives the six powers complete carrier/artifact bills,
moderate working materials and credited upgrades. Five powers retain Runes; Ricochet retains its Book.
[Loadout balance](ritual-design/LOADOUT-BALANCE.md) scales costs by expected equipment copies, including a
nine-item Renewal III budget and acquisition balance for all 20 artifacts. The acquisition rates are
implemented in the artifact reference; enchantment costs and optional crafting-recipe revisions remain
docs-only proposals. Their broad maintenance/protection budgets avoid repeated late-adventure material costs.

---

## Sections

| Section                                                                                                                                                          |
| ---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| [1. What the mod is](overview/01-what-the-mod-is.md)                                                                                                             |
| [2. The altar, and the structure around it](overview/02-the-altar-and-the-structure-around-it.md)                                                                |
| [3. Rituals: the GUI decides, the world performs](overview/03-rituals-the-gui-decides-the-world-performs.md)                                                     |
| [4. The library](overview/04-the-library.md)                                                                                                                     |
| [5. Extraction](overview/05-extraction.md)                                                                                                                       |
| [6. Curse removal](overview/06-curse-removal.md)                                                                                                                 |
| [7. Over-cap levels](overview/07-over-cap-levels.md)                                                                                                             |
| [8. Instability, backlash and integrity](overview/08-instability-backlash-and-integrity.md)                                                                      |
| [9. New enchantments](overview/09-new-enchantments.md)                                                                                                           |
| [10. Economy](overview/10-economy.md)                                                                                                                            |
| [11. Tooltip](overview/11-tooltip.md)                                                                                                                            |
| [12. The magician — a new villager profession](overview/12-the-magician-a-new-villager-profession.md)                                                            |
| [13. The in-game guide](overview/13-the-in-game-guide.md)                                                                                                        |
| [14. The component roster](overview/14-the-component-roster.md)                                                                                                  |
| [15. Enchantment lookup](overview/15-enchantment-lookup.md)                                                                                                      |
| [16. Inscription: choose the glyph, build the rite](overview/16-inscription-choose-the-glyph-build-the-rite.md)                                                  |
| [17. The enchanting page: vanilla's table, with the room as its bookshelves](overview/17-the-enchanting-page-vanillas-table-with-the-room-as-its-bookshelves.md) |
