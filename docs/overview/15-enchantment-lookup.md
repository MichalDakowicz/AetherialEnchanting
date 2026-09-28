[← Overview](../OVERVIEW.md)

## 15. Enchantment lookup

**A shortcut opens the full catalogue unless an item is hovered; then it filters to that item's
enchantments** (decided 2026-09-22, Cellar `ff852680`). Holding an item is not hovering it, so opening
from the world still shows the full catalogue. An unenchanted hovered item produces an empty item view,
not an unexplained switch to the full list. Enchanted books show their stored enchantments.

The initial binding is **K**, rebindable under Controls → Inventory. It works in the world and in
container screens, including the altar. Text fields retain their ordinary typing behavior. The lookup
opens as a screen layer: closing it returns to the underlying inventory without closing its menu or
disturbing its slots. The item is a snapshot taken when the shortcut is pressed.

The catalogue searches translated names and identifiers, and the item filter can be switched off to
browse everything. Each entry opens a scrolling detail page with its effect, normal maximum, altar
ceiling, backlash timing, triggering actions and consequence. Level controls allow inspection through
the declared ceiling, or through the actual item's level if it is higher. The two pages fit within
vanilla's minimum 320×240 scaled window; long descriptions scroll rather than growing the screen.

Results are grouped by origin mod in collapsible sections. Aetherial Enchanting comes first, then
Minecraft, then other mods by displayed name. Minecraft enchantments whose declared altar ceiling
exceeds their normal maximum come first, then names sort alphabetically; other sections sort by name.
Sections start expanded and retain their collapsed state while the screen remains open. Editing the
search reopens sections so matching entries stay visible. Section accents distinguish Minecraft,
Aetherial, and other mods. Each entry's name uses its tooltip color, while a separate badge names
and colors its role: regular, treasure, or curse (curse takes precedence if tags overlap). An up-arrow
marks enchantments whose effective declared altar ceiling exceeds their normal maximum; a legend and
keyboard narration explain the mark.

**The warning describes the actual roll.** Both the timing predicate and the registered consequence
must allow it. A timing declaration without a consequence does not create a warning about danger the
game cannot produce. Individual preview odds go through `AeBacklashRoll.chanceFor` on a private copy
containing the selected enchantment and the original item's Grounding and integrity. They do not grant
a pool, roll dice, or write to the inspected stack.

Whole-item odds retain the original levels and are shown **per action**. Multiplying mining odds by
incoming-hit odds would describe no actual event. A book's stored enchantments can be described as
applied enchantments, but the book itself has no active backlash; its reference odds assume integrity
remaining and no Grounding.

Descriptions for vanilla and this mod ship as resource-pack translation keys
`enchantment.<namespace>.<path>.desc`. Other mods' entries remain searchable and may supply the same
key; missing prose is stated explicitly. "No Aetherial backlash" does not promise that a curse or
another mod's enchantment has no drawbacks. The catalogue does not attempt to translate arbitrary
effect JSON into an invented explanation.

This is the after-application half of section 9's warning. It does not settle the structure guide's
opening method (still-open 18), and adds no paragraph to the item tooltip.
