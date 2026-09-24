[← Overview](../OVERVIEW.md)

## 17. The enchanting page: vanilla's table, with the room as its bookshelves

**Built 2026-09-24**, from one dumped line — *max power enchanting costs 5 levels but doesn't need 30, but if
the player has 30 it costs 3* — and the four answers it needed. It is **a new tab on the altar that works like
the vanilla enchanting table, with more ease of use**: three offers, a reroll, and every enchantment each offer
will give shown in full rather than vanilla's single clue.

- **The offers are vanilla's own.** `getEnchantmentCost` and `selectEnchantment`, in the order vanilla's menu
  calls them, from the player's own enchantment seed — so an offer here is exactly one the table would have made,
  and every datapack that changes the table changes this page the same way.
- **No level requirement, a premium instead.** Each offer costs vanilla's levels (1, 2, 3) to a player who meets
  that offer's vanilla requirement, and **two more** to one who does not. So the top offer is 3 levels at 30 and
  5 below. Lapis is vanilla's, one per position.
- **A reroll costs 3 lapis** and moves the enchantment seed on exactly as enchanting does, so a vanilla table
  beside the altar shows the rerolled set too.
- **Lapis comes from a well on the page; when it runs out, from the room's ritual storage.** The well is kept in
  the altar, like the worked item, and drops when the altar breaks — the fourth offer draws on it after the screen
  has closed.
- **A fourth offer, the altar's own** (the user's addition). It is rolled as if the table stood among more than
  vanilla's fifteen bookshelves — power plus five, up to twenty, so a full room asks level 40 where the third offer
  asks 30 — and **it can raise one enchantment a level past the vanilla cap**: an enchantment sitting at its cap
  with a declared ceiling above it, drawn from the offer's own random, so the page shows it. That is borrowing, so
  **it needs a Brazier** to appear at all, the raise needs the Braziers to reach one level, and the backlash rules
  apply to the result. It costs **4 levels and 4 lapis on the same premium rule, plus essence**, and it **plays out
  as a quick ritual** (two seconds) rather than in the click: levels are charged as the experience points they are
  worth at the commit, and everything is taken in instalments like any other rite. Pulling the Brazier out stops
  it. Its numbers — the bonus, the chance of a raise, the essence — are provisional, in `EnchantingTab`.
- **The power is the room's**, 0 to vanilla's 15, with **custom weights per role**: a vanilla bookshelf is worth
  one, exactly what it is worth at a table; each of the mod's blocks is worth two or three. Obstruction dims it as
  it dims everything; a shelf is counted whole, as storage always is. The weights are provisional, in
  `EnchantingTab`.
- **Vanilla bookshelves count toward rituals too, as ambience** — better odds, nothing unlocked. They join the
  ambience tag by vanilla's own `#minecraft:enchantment_power_provider`, which is also how they reach the page's
  power, at a bookshelf's worth.

**Vanilla's three are instant**: they are the table, and the table has always been a button. Only the fourth is a
rite. The client draws
each offer's list itself from the synced seed and costs with the same function the server enchants with; the
server recomputes on the click and refuses, with the offers redrawn, if the room changed under an open screen.
Only an unenchanted item can take an offer, as at the table. **Nothing of the page has been seen in a client.**

