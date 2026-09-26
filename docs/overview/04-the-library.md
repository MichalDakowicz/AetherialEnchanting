[← Overview](../OVERVIEW.md)

## 4. The library

**The altar presents the library as searchable data; shelves hold its books as real items.** Each Aetherial
Shelf currently has 16 physical slots for single-enchantment enchanted books, and the altar's search indexes
those nearby slots rather than keeping a second copy. Sixteen is the current slot layout, while final
books-per-shelf capacity remains provisional (still-open 13). A library holding a thousand enchantments is a
list that can be searched and sorted; a chest holding a thousand enchanted books is a thousand item stacks
nobody can find anything in.

A book is both the **physical unit of shelf storage and the transport format**. Extraction consumes an ordinary
book from nearby Book Storage and returns a one-enchantment book to the player's inventory. Book Storage
currently has four ordinary-book slots; Ritual Storage has 16 slots, four each for lapis, amethyst, diamond
and Tome. Along with the shelf's 16 book slots, these are current inventory layouts rather than settled
capacity decisions; all three counts remain provisional (still-open 13). Book Storage and Ritual Storage are
standalone inventories with separate right-click screens and can be opened without an altar. A nearby altar
reads those inventories for its flows, including ritual reagent supply.

A Phantom Mantle book retains the consumed elytra's wear as an item component through extraction, shelf filing,
withdrawal and altar transfer. The shelf returns the actual physical book for transfer; its searchable row is
only an index and does not replace the book's component data.

An Aetherial Shelf opens its own inventory screen only when an altar is within its 8-block component range.
Filing through that screen targets the clicked shelf directly. When the filed enchanted book carries multiple
enchantments, the connected altar supplies the n−1 ordinary blank books needed to split it into
single-enchantment books; the filing is atomic, so a short supply or lack of shelf space leaves the source
book intact.

**The search data structure is built** — `library/Library.java`, game-free and unit-tested. It is a counted
view of the shelf slots: two identical Sharpness V books become one row reading "×2", not two entries.
**Level is part of the identity, not a quantity**: nothing merges two IVs into a V, because the mod runs on
transfer (section 1) and extraction is lossless (section 5). This aggregate is a search view, not a second
storage authority; the physical shelf slots own the books and enforce capacity. Physically breaking a shelf
returns that shelf's contents as enchanted-book drops.

**The books are in the shelves. The altar is only the surface** (settled 2026-09-21). Your library room is a
place you go to, its capacity comes from its own shelves, and what is filed there stays there — so **breaking an
altar does nothing to a player's books**, because the altar never held them. This section's comparison to the
essence pool is therefore about *storage being a system rather than a container*, and not about where it lives:
essence went the other way and follows the person, because capacity is a fact about a room in a way a bank
balance is not.

That makes section 14's linear-capacity rule a **description rather than a formula**. A room holds what its
shelves hold, so "count shelves and know your capacity" is not arithmetic the altar performs — it is simply
where the books are. **Each shelf currently has 16 physical book slots**, provisional (still-open 13); capacity
is enforced by the shelf inventory itself rather than by a cached altar total.

**One book goes in one physical shelf slot.** Direct filing goes to the shelf the player opened, so the player
can choose where it lives. For browsing across the room, the altar indexes the connected shelves rather than
asking the player to open each shelf in turn.

**The stored codec is deliberately lenient row by row.** A strict one fails the whole list on a single bad entry,
and a failed decode reaches the block entity as "nothing stored" — indistinguishable from a shelf that never
held anything, which is the contents gone. One malformed row costs that row.

**Breaking a shelf drops every stored entry as a physical enchanted book.** A book is this section's transport
format, and section 6 conserves enchantment substance unless someone chooses otherwise, so relocating storage
never silently deletes its contents.
