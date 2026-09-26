[← Overview](../OVERVIEW.md)

## 5. Extraction

**`/unenchant <enchantment>` is a gamemaster command for the held item.** It removes the named enchantment
directly, including one stored on an enchanted book. It does not run an altar ritual, spend essence or XP, or
create a transport book. Removing Unbreaking also lifts an altar-owned unbreakable seal; removing the last
dangerous enchantment clears an unused integrity pool. It is an admin edit, not a player route around the
prices below.

Phantom Mantle's bonded elytra is an exception to direct stripping: `/unenchant` refuses it. Altar extraction
returns a single-enchantment transport book carrying the glider's current wear, so the physical elytra is not
lost. Grindstones likewise refuse bonded chestplates and books.

**Lossless.** The player gets exactly what was on the item, and the price is paid in **essence** rather
than in degradation. Ordinary vanilla levels cost no XP to remove; levels above the vanilla cap and this mod's
own enchantments also cost XP. Applying an enchantment still costs both essence and XP. Lossy extraction was
rejected: it reads as punitive, and players respond by never
extracting anything, which kills the feature and the library with it.

The risk this accepts, and which the numbers must watch: enchantments become fully liquid, and the vanilla
enchanting table stops mattering once a player's library is stocked.

### It is built, and here is what the numbers do about that risk

**The price scales with the level being pulled.** A flat price would make stripping a maxed item the cheapest
route to a top-tier book, which is precisely the liquidity the paragraph above warns about; a scaling one makes
the library a place to keep what you earned rather than a laundry for it. The constants are provisional and live
in `ExtractionCost`.

**When XP is charged, it is charged in points, not levels** (decided 2026-09-22). A level is not a fixed quantity — the bar
from 29 to 30 is 109 points and the bar from 0 to 1 is 7 — so a price in levels costs a late-game player roughly
eight times what it costs a new one for the same service. Vanilla accepts that for its own surfaces; this mod
does not have to, and the altar's price is the same wherever a player sits on the curve.

**It is *shown* in levels, scaled to the player** (settled 2026-09-22, the user's own call), and that is not a
reversal of the sentence above. The charge stays flat in points; what the panel states is **how many levels this
price costs you from where you are standing** — eleven at level 30, five at level 40, for the same 850 points.
Charging the flat thing and showing the player what it means to them is the whole of it: the balance decision is
kept and made *legible* instead of being hidden behind a unit nobody's HUD displays. `ExperiencePoints.
levelsToSpend` is the conversion, and **nothing charges through it**. **Essence is shown the same way**, and wants it more than experience does: `EssenceLevels`' own first sentence is that essence is *read, spent and lost in levels* — the HUD tank shows a level and so does the room page — so a price in points was the one figure on the altar in a unit the player never otherwise meets. A price too small to drop a level reads
`<1` rather than `0`, for the same reason the lock warning has bands: a figure that rounds a real cost away
teaches players to stop reading figures. When the current balance cannot pay at all, the panel instead shows
the first whole level whose starting balance can cover the fixed point cost. That inverse is rounded up so a
price partway through a level never claims the lower boundary is enough.

**A batch costs the sum of its parts, with no discount for doing several at once.** The stones already pay for
themselves in tempo, and a price break would mean the same four enchantments cost different amounts depending on
how the player happened to click.

### How many come off at once is the room's answer

Section 14 gives extraction to the **Unbinding Stone**, and it is the **count** rather than the presence that
matters: `steps(UNBINDING_STONE)`, the same whole-steps curve Braziers use for over-cap depth. One clear stone is
one enchantment per ritual, so the role means something from the first block placed and keeps meaning something
after the fourth. A room with none can take nothing at all.

Available ordinary books are the other limit. Each enchantment pulled consumes one book and returns one
enchanted book to the player; extraction never silently files it into a shelf.

### What the altar refuses, and in what order

A refusal is a sentence rather than a greyed button, and **which** sentence is a decision the code makes in one
place (`ExtractionVerdict`). The rule extends section 7's: **say what is true of the item, then what is true of
the room, then what is true of the player's pockets**, because each of those sounds more like a promise than the
one before it.

Two orderings inside that were chosen rather than fallen into:

- **A curse is named before an over-cap level.** Both are "not through this door" and each has a different other
  door; the curse goes first because it is the one a player most often selects by accident, having ticked
  everything on a found item.
- **No blank books is named before "too many chosen".** Unticking cannot fix empty Book Storage, so offering
  that as the fix is the same mistake as telling someone to build a Brazier that would not have helped.

**An item whose every enchantment is refused is told why, not told it is empty.** A cursed-only sword used to
answer "nothing on this to take", which is false in the way that matters: there *is* something on it, and the
player needs to know which other door to go and find. A gametest found that.

**Curses are refused here on purpose** — section 6's forced removal is their operation, and letting an ordinary
lossless extraction launder one into the library would delete that whole design before it is written.

### Extracting over-cap levels

Over-cap levels **can** be moved — but doing so is **an expensive ritual with a real failure chance**, not a
routine operation.

**On failure, nothing is removed and nothing is destroyed. The player loses the XP and essence the ritual
cost, and that is all.** The item and its enchantments come through untouched.

This is the shape that gates over-cap trade without forbidding it. Forbidding extraction entirely was
considered and rejected as too blunt; free extraction was rejected because over-cap books would become the
server economy and bypass the altar's cost curve — the thing gating the whole mod — by trade. A costly,
fallible ritual keeps the curve meaningful while still letting a player move a hard-won enchantment onto better
gear if they are willing to gamble resources on it.

Failure costing resources but never the item is deliberate: it is a gamble the player can afford to lose, so
they will actually take it.

#### It is built, and here is what the paragraphs above turned into

**The player is never in a mode.** There is no ritual-mode toggle or separate over-cap page: the operation is *derived from the rows
that are ticked*, and an over-cap row cannot be ticked beside an ordinary one. A hidden mode is the shape of
every accidental gamble ever shipped, and the alternative chosen instead of a confirmation dialog is that the
button's **label**, the **price** and the **stated odds** all change in front of the player before they can
press it. The screen cannot build a mixed selection and a packet can, so both operations refuse one by name —
`OVER_CAP_NEEDS_RITUAL` on the ordinary side and `NOT_OVER_CAP` on the ritual's.

**One enchantment per ritual**, and the failure chance is the whole argument. The Unbinding Stone's *count* is
ordinary extraction's batch rule and buys nothing here, because a batch would have to be either one roll
deciding four of the most expensive prices in the mod at once — the worst thing a gamble can feel like — or four
rolls, which produces a partial outcome. Section 5 forbids those outright. Its *presence* still gates the
operation, because §14 gives extraction to that role and this is extraction.

**The room's Brazier reach gates it, and this section's own stated risk is the proof.** The one danger named
above is that *over-cap books would become the server economy and bypass the altar's cost curve — the thing
gating the whole mod — by trade*, and that curve is gated by Brazier reach and by nothing else (§14,
`UpgradeVerdict.NEEDS_MORE_BRAZIERS`). Without this rule a player with one Brazier buys a Sharpness VIII from a
trader, pulls the VIII into a book, and owns a level their room could never have made. That is the bypass,
verbatim. Measured with `steps` rather than `has`, so a walled-in Brazier barely answers it.

**The price is a multiplier on the ordinary one, not a second curve.** Two independent formulas would drift
apart on the first tuning pass; a multiplier means every future edit to the ordinary slope reaches both
operations, so a level that got dearer to pull cannot quietly get cheaper to gamble on. It climbs with depth —
five times at depth one, nine at depth three — because depth is where liquidity does the most damage: a deep
level is the mod's whole progression curve wearing a book's shape. The numbers are in `ExtractionCost` and are
provisional.

**Ambience buys better odds, and it is the first consumer the `PROCESS` contribution has ever had.** §14 gives
the free tier three jobs — rituals are *faster, cheaper and better* — and this is "better". It is the right one
of the three to build first because it is the only one needing no ritual staging to be felt: speed needs §3's
ticks, cost needs a second opinion about every price in the mod, and odds are one multiplication.
**Multiplicative, not subtractive**, for the reason Grounding's term in `BacklashChance` is: a flat subtraction
would take a shallow ritual to exactly zero at a *different* amount of ambience than it would a deep one.

**`RitualRisk.MIN_FAILURE` is a rule, not a tuning number.** A room decorated far enough to drive the chance to
nothing would delete this section rather than tune it — a gamble with no losing side is a purchase. It is the
same standing `BacklashChance.MAX_CHANCE` has, pointing the other way: that one forbids certain failure of a
*use*, this one forbids certain success of a *ritual*. Note it is **not** the mirror of `MIN_GROUNDING_FACTOR`,
which was a rule this file's author inferred and the user then overturned; this one is a sentence the section
actually contains. If a perfectly safe ritual is ever wanted, that constant is where the decision lands and
these paragraphs have to change with it.

**The order of operations is the whole of the correctness.** Decide against the real world and verify a blank
book is available, take the price, *then* roll; only success consumes the book and creates the enchanted
transport book. Rolling last is not cosmetic: rolling first and paying after
would mean a failed roll followed by a purse that refuses — a ritual that failed and cost nothing, which is a
free retry and therefore no gamble at all. Every ordering that is not this one leaks somewhere.

**Failure is told, not shown, and that is labelled a placeholder.** §3 requires the ritual to close the screen
and play out in the world, where the loss is visible; none of that staging exists. The alternative to an
action-bar line is *silence*, and a player who stakes several hundred essence, loses the roll and is shown
nothing at all has been handed a bug rather than a gamble. §3 replaces it.

**Eight gametests, each falsified** — every gate removed in turn fails exactly its own case and nothing else,
and one of them was rewritten because the falsification caught it passing for the wrong reason: the mixed-
selection case fed the verdict a list that had already been filtered to over-cap rows, so it could never have
contained the ordinary one it existed to refuse. **Nothing of this has been seen in a client.**
