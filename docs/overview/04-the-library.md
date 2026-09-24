[← Overview](../OVERVIEW.md)

## 4. The library

**Enchantments are stored as searchable data, not as stacks of books.** This matches the essence pool being
GUI-stored rather than an item, and it is what makes storage a *system* instead of a container.

A book is the **transport format, not the storage format**. Extraction consumes an ordinary book from nearby
Book Storage and returns a one-enchantment book to the player's inventory. The altar's Book Storage tab
shows the nearby ordinary-book supply, shelved total and capacity, plus scrollable counts for every stored
enchantment; clicking a row withdraws one matching enchanted book. The same page shows the four nearby ritual
reagent totals and becomes the deposit surface: Shift-click files enchanted books, fills Book Storage with
ordinary books, and fills Ritual Storage with supported reagents while the worked-item well is hidden. A
library holding a thousand enchantments is a list that can be searched and sorted; a chest holding a thousand
enchanted books is a thousand item stacks nobody can find anything in.

**The data structure is built** — `library/Library.java`, game-free and unit-tested. It is a counted multiset
of (enchantment, level): two identical Sharpness V are one row reading "×2", not two entries, which is what
makes capacity mean what section 14 says it means — shelves hold a number of *books*. **Level is part of the
identity, not a quantity**: nothing merges two IVs into a V, because the mod runs on transfer (section 1) and
extraction is lossless (section 5). **Capacity is not stored in it**, but passed in at the moment of an add,
because capacity is derived from the room and holding a copy would be caching something already saved.
**A library over its capacity is a legal state**: a capacity-rule change keeps everything and merely refuses to
take more. Physically breaking a shelf returns that shelf's contents as enchanted-book drops.

**The books are in the shelves. The altar is only the surface** (settled 2026-09-21). Your library room is a
place you go to, its capacity comes from its own shelves, and what is filed there stays there — so **breaking an
altar does nothing to a player's books**, because the altar never held them. This section's comparison to the
essence pool is therefore about *storage being a system rather than a container*, and not about where it lives:
essence went the other way and follows the person, because capacity is a fact about a room in a way a bank
balance is not.

That makes section 14's linear-capacity rule a **description rather than a formula**. A room holds what its
shelves hold, so "count shelves and know your capacity" is not arithmetic the altar performs — it is simply
where the books are. **Books per shelf is 16**, provisional (still-open 13), chosen to be legible rather than
tuned: the argument for linear storage is that a player can count shelves and know their capacity, and 17 would
satisfy the arithmetic while defeating the reason for it. Each shelf enforces that limit itself, which is what
keeps the room's total honest without anyone adding the shelves up and comparing.

**One book goes on one shelf**, and the altar files into the first shelf with room in the scan's own order. Not
spread evenly: a player's books then fill the same shelves in the same order every time, so breaking a shelf
returns a predictable group rather than a random scattering of everything they own — and spreading would mean
one broken shelf spills every kind at once. A player never sees the distribution, which is the point; six shelves
with six screens would be the wall of chests this section exists to avoid.

**The stored codec is deliberately lenient row by row.** A strict one fails the whole list on a single bad entry,
and a failed decode reaches the block entity as "nothing stored" — indistinguishable from a shelf that never
held anything, which is the contents gone. One malformed row costs that row.

**Breaking a shelf drops every stored entry as a physical enchanted book.** A book is this section's transport
format, and section 6 conserves enchantment substance unless someone chooses otherwise, so relocating storage
never silently deletes its contents. Filing is reachable from the open altar: **Shift-right-click an enchanted book to file every stored enchantment
atomically**. Ordinary Shift-click keeps its container meaning and moves the book into the altar input slot.
