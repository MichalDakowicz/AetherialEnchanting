# Enchantment lookup — client checks

The lookup compiles and its registry/odds model is checked headlessly. Its rendered layout and input
behavior still need a client. K is the default; Controls → Inventory can change it.

| Check                                                                  | Expected                                                                                  |
| ---------------------------------------------------------------------- | ----------------------------------------------------------------------------------------- |
| Press K in the world, including while holding an enchanted item        | Full searchable catalogue; **cursor appears**, search box empty and unfocused             |
| Close the lookup opened from the world                                 | Cursor captured again; walking and looking work at once, with no key stuck down           |
| Hover an enchanted inventory or altar slot and press K                 | Only that item's enchantments; **no `k` typed into the search box**                       |
| Hover an enchanted book                                                | Stored enchantments; detail says the book itself cannot backlash                          |
| Hover a plain stick                                                    | Empty item view with an option to browse everything                                       |
| Press K over empty inventory space                                     | Full catalogue                                                                            |
| Type K into a focused inventory search field                           | Text entry, not lookup                                                                    |
| Close lookup over a chest/altar, including with a carried stack        | Same container and slot contents; no transaction or item loss                             |
| Search a translated name, `minecraft:`, or `aetherial siphon`          | Matching names/identifiers; all search words must match                                   |
| Switch between item-only and all                                       | Filter changes without changing the item snapshot                                         |
| View Sharpness V, then VI                                              | Safe at V; over-cap warning at VI                                                         |
| View Siphon I and Grounding                                            | Siphon is dangerous at I; Grounding has no own backlash                                   |
| View a curse                                                           | Curse description without claiming the enchantment is harmless                            |
| Inspect a multi-enchantment item with Grounding and depleted integrity | Individual preview and original whole-item odds are labelled separately                   |
| Change the binding to another key or a mouse button                    | Shortcut works in world and inventory                                                     |
| Use GUI scale giving 320×240; scroll long details; use Tab/Enter       | Search, rows, details and footer remain accessible — **Tab still reaches the search box** |
| Resize while viewing an entry or return to results                     | Selection, filter and search text survive                                                 |

Examples:

```mcfunction
/give @s diamond_sword[enchantments={"minecraft:sharpness":7,"aetherial:siphon":1,"aetherial:grounding":2}]
/give @s enchanted_book[stored_enchantments={"minecraft:sharpness":7,"aetherial:grounding":2}]
/give @s netherite_chestplate[enchantments={"aetherial:stasis":1},aetherial:integrity={current:0,max:40}]
```
