# Aetherial Enchanting — overview

Decided across the design sessions of 2026-09-20. Everything on this page is confirmed by the user unless it
sits under **Still open**. The Cellar entries for this repo are the *work items*; this file is the reasoning
behind them, so a Cellar line should stay one sentence and point here.

> **Find sections by title, not by number.** This page was restructured once already and the numbers moved;
> several Cellar lines written before that still quote the old ones. New sections are appended at the end
> rather than inserted, so existing numbers stay put from here on — but the title is the reliable reference.

---

## 1. What the mod is

**Everything to do with enchantments, under two linked acts: *transfer* and *inscribe*.**

The mod's premise is that an enchantment is a **substance** — a thing with a location, which can be moved out
of an item, held somewhere, and put into something else. That single idea is what stops this being a toolbox of
unrelated blocks, and every feature is the same verb at a different setting:

| Feature | The same verb |
| --- | --- |
| Strip an enchantment to a book | extract: item → physical enchanted book |
| Split a multi-enchantment book | extract, one at a time |
| Enchantment storage | the library is *where extracted enchantments live* |
| Apply a stored enchantment | inject: library → item |
| Make a chosen enchantment | inscribe: pedestal reagents → item or book |
| **Extended levels past the cap** | inject *past what the item can hold* |
| **Curse removal** | forced extraction — the curse resists |

**Instability is not the spine; it is the consequence of the spine.** An item has a capacity for enchantment,
and pushing past it is what makes power unstable. That is why over-cap levels backlash and why curses fight
being pulled out: both are the material being forced. Inscription gathers that substance from physical
offerings. If a proposed feature does not involve moving or making enchantment substance, it probably belongs
in a different mod.

The mod must **feel magical**. That is a design constraint with teeth, not a polish note — see section 3.

**Tier means the enchantment level itself.** Sharpness VI is tier VI. There is no second per-item axis; that
idea was raised, liked, and deliberately parked in [IDEAS.md](IDEAS.md).

---

## 2. The altar, and the structure around it

**One block the player interacts with, and components placed around it that unlock what it can do.** This is
vanilla's enchanting-table-and-bookshelves logic scaled up, and it was chosen over both a set of separate
specialised blocks and a single mode-switching block.

- Separate blocks per job would read as a toolbox, and the magical staging would have to be rebuilt for each.
- One block with a dropdown makes the mod a menu, which is precisely what it must not be.

The surroundings — pedestals, pillars, shelves, braziers — are also **what lights up and channels during a
ritual**, so the structure earns its keep twice: as progression, and as the stage the spectacle plays out on.

### It is not a fixed pattern

**Components may be placed anywhere within a radius of the altar.** There is no required arrangement, no
offsets to memorise, no schematic. The stated goal is that players build **beautiful enchanting rooms**, and a
fixed pattern defeats that completely — it makes every player's altar room identical, and turns architecture
into a chore of reproducing a diagram.

Free placement also *improves* the spectacle rather than complicating it: the ritual beams travel to wherever
the components actually are, so a room the player designed produces a light show nobody else has.

Three rules follow, and they interlock:

**Obstruction dims a component, it never disables one.** A pedestal behind a wall still counts, for less. This
is the middle path between ignoring geometry entirely and vanilla's bookshelf line-of-sight rule. Ignoring
geometry would make room shape meaningless; requiring clear line would mean a decorative railing or a
chandelier silently kills a component, which punishes exactly the detailed building this is meant to encourage.
Dimming means **decoration has a price but never a failure** — the player is always told what a choice costs
rather than discovering later that it cost everything.

**Dimming is a rule about power, not about storage.** It scales what a component *contributes*, and storage is
not a contribution — a shelf holds the books it holds. An obstructed Aetherial Shelf carries its full share of
library capacity, and no geometry anywhere in the room changes that number. This is not an exception grudgingly
carved out of the rule above; the two are about different things, and the sentence that makes them one rule is
the one that is wrong. See section 14, which is where capacity is specified and where the reasoning lives.

**Diminishing returns, and no hard cap.** Each further component of a type adds less than the last, forever. A
cathedral genuinely is better than a closet, and there is no single number to min-max toward — which matters,
because a hard cap would mean every serious player builds to exactly N and stops. The cost accepted here is
that there is never a point at which a player can be certain they are done.

**Because of those two, feedback is mandatory, not a nicety.** A free-placement structure has no "pattern
complete" moment, and a structure where contribution varies by obstruction has no way for a player to reason
about it unaided. So the mod ships **both**:

- **In-world**: looking at the altar, or sneaking near it, makes every component in range show a visible tether
  or pulse back to it — **dimmed components visibly dimmer**. You diagnose the room by standing in it and
  looking, which is how you built it. It is also another excuse for magical visuals.
- **In the GUI**: a panel listing what is detected, what each type contributes, and what is still missing for
  the next capability. This answers the question in-world highlighting cannot — *what do I not have yet*.

### Progression: component types unlock operations

**A capability exists only once the components that grant it are present.** No extraction until the player has
built the thing that extracts; no curse purging until the thing that purges. Progression is legible, and each
new component is an event with a visible payoff rather than a number going up.

The known cost of this choice: **a bare altar does very little**, which is a poor first impression, and a
player can hit a wall without knowing which block they are missing. Two things answer that, and both are
load-bearing rather than optional:

- **The GUI panel** (above) must name what is missing for the next capability, not merely what is present. It
  does: an absent role's figure *is* what it would unlock — "no curse purging", "nothing can be applied". That
  used to be a second line under the row and is now the row's own figure, because **the altar's screen did not
  fit on a screen**: an automatically scaled window guarantees only 320×240, vanilla's tallest container is
  222, and a panel that grew a line per *absent* role reached 384 — giving a player in a bare room the tallest
  screen at the exact moment they had the least to look at. Nothing was cut; the qualifier moved.
- **The altar's screen is tabbed**, with Room, Book Storage, Extraction, Inscription and Guide pages. That follows from the same
  arithmetic: the room panel, one ritual and the player's own inventory come to more than 240 stacked, and any
  two of them fit. It is also the shape section 3 needs for the rituals still to be built, so it is built once
  rather than retrofitted around each of them.
- **The magician performs selected rituals the player cannot yet** (section 12). Some villages generate with a
  Magician and his Desk: finding one through ordinary village exploration should be reasonable, but no village
  is guaranteed to have one. That keeps him on the onboarding path without making every village identical.

### How it is implemented

**A radius scan must never run per tick.** The structure is a **cached aggregate**, recomputed only when
somebody asks and the held answer has gone off. Both halves are now built: `AltarScan` produces a `RoomSurvey`,
`SurveyCache` decides when one has gone off, and `AltarBlockEntity` is where a cache finally had somewhere to
live. **The altar does not tick** — it answers when asked, which is the whole reason the cache exists.

**What makes a cached survey go off is its age, not only a block update — and that is a correction to this
section rather than a shortcut.** The earlier wording said "invalidated by block updates inside the radius,
recomputed only when something actually changes", and that cannot be delivered completely at 26.2. NeoForge
publishes `BreakBlockEvent`, `BlockEvent.EntityPlaceEvent`, `PistonEvent` and `ExplosionEvent`, but **there is
no hook on `Level.setBlock` itself**, so a block changed by a command, by a falling block landing, by another
mod's builder, or by any of the vanilla paths that do not go through a player would leave the cache confidently
wrong with nothing ever to correct it. A room that counts a brazier somebody removed an hour ago is a worse
failure than one that takes a moment to notice, and it is the kind that gets reported as "the mod is broken"
rather than as a stale number.

So the guarantee is **time**, which nothing can bypass: a survey older than `SurveyCache.MAX_AGE_TICKS` is
rescanned on the next ask. An explicit `invalidateSurvey()` sits on top of that for callers that *do* know the
room changed and want it seen at once. The GUI reads a fresh survey when it opens; the in-world tethers scan
client-side while the player inspects the altar and refresh within 20 ticks. Neither surface currently calls
`invalidateSurvey()`. **The age is the correctness guarantee; the signal is only responsiveness.** Trusting the
signal and treating time as a backstop is the arrangement that looks identical until the day it is wrong.

The signal is deliberately **not yet wired to the block events that do exist**. The GUI takes a fresh reading on
open and the tethers bound their own staleness to one second, so those events would not improve either surface's
correctness. If the tethers ever need instant feedback with no gap at all, the honest way to get it is a mixin on
`Level.setBlock` — which is a real cost and should be paid deliberately, not assumed.

The aggregation itself — turning a list of (component type, position, obstruction factor) into capabilities and
capacities — is **pure arithmetic with no `net.minecraft` imports**, in line with the workspace rule. The
diminishing-returns curve and the dimming factor are exactly the kind of thing that must be unit-testable
without a game, because every balance complaint the mod ever receives will be about those two numbers.

---

## 3. Rituals: the GUI decides, the world performs

**The GUI is for the decision. The world is for the drama.** The player opens the altar, chooses what to
extract or inject, and commits — then **the GUI closes and the ritual runs in the world over several seconds**:
the item floating and turning, light travelling between pedestals, the enchantment visibly leaving one object
and entering another.

This is a structural decision, not a cosmetic one, and it constrains the implementation:

- An operation is **staged over ticks with server-authoritative progress that clients render**. It is not an
  instant GUI transaction with particles bolted on.
- **The wait is part of the cost.** A ritual you must stand near and protect is a different thing from a button.
- **Failure is visible** — it happens in the world, where the player can see what went wrong.
- The ritual can be **interrupted**, which is only meaningful because it takes time.

A progress bar in an open GUI was rejected: it makes the player stare at a menu while the spectacle happens
behind it, wasting the animation entirely. A ritual with no GUI at all was rejected too — choosing *which* of
six enchantments to pull off an item cannot be expressed by arranging blocks, and players would guess wrong and
lose things.

**Built (2026-09-24), for all four operations** — extraction, the over-cap ritual, curse removal and inscription.
The three answers it waited on are the user's:

- **The price is paid in instalments across the ritual**, not at the commit and not at the result. Essence,
  experience and an inscription's pedestal reagents are drawn at checkpoints; blank books and library copies are
  not instalments, because they become the result and move once, with it.
- **An interruption returns the item and refunds everything not yet used.** Nothing actually refunds: the part
  not yet used was never taken. That is why the instalment design was chosen over taking the price at the commit
  and handing back a remainder — a refund is code that must run on every way a ritual can end early, including
  a chunk unloading or a server stopping, and an instalment that was never taken cannot fail to come back.
- **Only breaking the altar or removing a required component interrupts.** Walking away and taking damage were
  offered and turned down. "Required" is whatever the operation's own verdict needs, asked again at every
  checkpoint against a fresh scan, with what has been paid credited back — so pulling out a Brazier, an
  Unbinding Stone or a pedestal's offering, or filling the shelves a curse was headed for, stops the ritual with
  the reason the screen would have given.

Three further interruptions are forced rather than chosen: the player **running short** partway (the alternative
is finishing unpaid), the **worked item changing** (a backstop — the altar closes every screen on itself when a
ritual begins and refuses to open until it ends), and the player **leaving the world**, whose pockets cannot be
charged. A ritual is **never saved**; one cut short by a restart ends as an interruption would.

**The roll lands at the end**, after the last instalment, **against the odds stated at the commit** — the over-cap
risk and the Obelisk count are fixed when the ritual begins. Removing decoration mid-ritual does not stop it,
because ambience unlocks nothing, and does not change a roll already promised.

Checkpoints are every ten ticks. Durations are provisional, in `RitualKind`: three seconds for an extraction, four
for an inscription, five for the two gambles so the roll can be watched. **Ambience does not shorten them yet** —
"faster" is one of its three jobs in section 14, but whether those are one number or three is still-open 15.
In the world: the item rises and spins up, light streams from the working components at each checkpoint, and the
end is a burst — light for a success, smoke for a failure, souls and the elder guardian's curse for a lock. The
action-bar lines stay alongside, because nothing of this has been seen in a client yet.

---

## 4. The library

**The books are the authority; the altar's searchable library is a projection of their actual slots.** This
keeps storage physical and inspectable without making the altar's search depend on which shelf a book occupies.
It is not the same storage choice as the essence pool, which is GUI-stored rather than an item.

A book is the **physical storage format and transport format**. Extraction consumes an ordinary book from nearby
Book Storage and returns a one-enchantment book to the player's inventory. The altar's Book Storage tab
shows the nearby ordinary-book supply, shelved total and capacity, plus scrollable counts derived from every
connected shelf's actual slots; clicking a row withdraws one matching enchanted book. The same page shows the
four nearby ritual reagent totals and becomes the deposit surface: Shift-click files enchanted books, fills Book
Storage with ordinary books, and fills Ritual Storage with supported reagents while the worked-item well is
hidden. Each shelf also opens its own sixteen-slot inventory when it is a component of an altar within
`AltarScan.RADIUS`; a multi-enchantment book shift-clicked there is split atomically into that shelf's slots,
using one blank book from that altar's Book Storage for each extra enchantment. The altar remains the room-wide
search surface, while a shelf screen is a deliberate local view rather than a second library.

**The projection is built** — `library/Library.java`, game-free and unit-tested. It is a counted multiset of
(enchantment, level): two identical Sharpness V books are one search row reading "×2", not two entries.
`ShelfBlockEntity.library()` derives that projection from the physical book slots; it does not own or persist a
second copy. **Level is part of the identity, not a quantity**: nothing merges two IVs into a V, because the
mod runs on transfer (section 1) and extraction is lossless (section 5). **Capacity is not stored in the
projection**, because capacity is the number of free physical slots across shelves rather than another saved
library value.
**A library over its capacity is a legal state**: a capacity-rule change keeps everything and merely refuses to
take more. Physically breaking a shelf returns that shelf's contents as enchanted-book drops.

**The books are in the shelves; the altar is the room-wide surface** (settled 2026-09-21). Your library room is
a place you go to, its capacity comes from its own shelves, and what is filed there stays there — so **breaking
an altar does nothing to a player's books**, because the altar never held them. This section's comparison to the
essence pool is therefore about *storage being a system rather than a container*, and not about where it lives:
essence went the other way and follows the person, because capacity is a fact about a room in a way a bank
balance is not.

That makes section 14's linear-capacity rule a **description rather than a formula**. A room holds what its
shelves hold, so "count shelves and know your capacity" is not arithmetic the altar performs — it is simply
where the books are. **Books per shelf is 16**, provisional (still-open 13), chosen to be legible rather than
tuned: the argument for linear storage is that a player can count shelves and know their capacity, and 17 would
satisfy the arithmetic while defeating the reason for it. Each shelf enforces that limit itself, which is what
keeps the room's total honest without anyone adding the shelves up and comparing.

**One book goes in one physical shelf slot**, and altar filing fills shelves in the scan's own order. Not spread
evenly: a player's books then fill the same shelves in the same order every time, so breaking a shelf returns a
predictable group rather than a random scattering of everything they own — and spreading would mean one broken
shelf spills every kind at once. The altar's aggregate search hides this distribution; opening an individual
shelf is available when that shelf remains connected to an altar, so the player can inspect or file books at a
chosen shelf without changing what the room-wide search sees.

**The stored codec is deliberately lenient row by row.** A strict one fails the whole list on a single bad entry,
and a failed decode reaches the block entity as "nothing stored" — indistinguishable from a shelf that never
held anything, which is the contents gone. One malformed row costs that row.

**Breaking a shelf drops every stored entry as a physical enchanted book.** A book is this section's transport
format, and section 6 conserves enchantment substance unless someone chooses otherwise, so relocating storage
never silently deletes its contents. Filing is reachable from the open altar: **Shift-right-click an enchanted book to file every stored enchantment
atomically**. Ordinary Shift-click keeps its container meaning and moves the book into the altar input slot.

---

## 5. Extraction

**`/unenchant <enchantment>` is a gamemaster command for the held item.** It removes the named enchantment
directly, including one stored on an enchanted book. It does not run an altar ritual, spend essence or XP, or
create a transport book. Removing Unbreaking also lifts an altar-owned unbreakable seal; removing the last
dangerous enchantment clears an unused integrity pool. It is an admin edit, not a player route around the
prices below.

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

---

## 6. Curse removal

Curses come off by **forced extraction — the curse resists being pulled.** This is not a new mechanic; it is
the instability system pointed backwards. Vanilla's grindstone strips every enchantment and leaves curses
behind, so "a way to grind off curses" is a real gap, and the transfer frame already contains the answer.

**The player chooses the fate of the curse before the ritual runs: moved, or destroyed.**

- **Moved** is the on-spine option — the curse comes off into a book, because in this mod things are relocated
  rather than annihilated. The player is then holding a cursed book to bury, sell to the magician, or put on
  something they do not care about.
- **Destroyed** is available, but it is a *deliberate choice the player makes*, not the default outcome. The
  mod's rule is that enchantment substance is conserved unless someone decides otherwise and pays for it.

**The ritual can fail.** Failure follows the pattern established for over-cap extraction: resources are lost,
the item is not.

**And there is a very small chance the curse is locked onto the item permanently** — no further ritual will
ever remove it. This is the harshest outcome anywhere in the mod, and it is deliberate: a curse should be
something a player is genuinely afraid of rather than a chore with a known price.

Two things follow from that, and both are requirements rather than suggestions:

- **It is disablable in config.** Not every server or player wants a permanent-loss outcome, and this one is
  severe enough that forcing it would cost the mod users.
- **It must be stated plainly in the ritual GUI before the player commits**, with the current odds shown. A
  rare permanent loss that the player was warned about is tense; the same loss unannounced is a trap, and
  players never forgive a trap.

### It is built, and here is what those paragraphs turned into

**It does not spend integrity, and something already built settles that** rather than a decision being taken.
Still-open 6 asked whether resisting costs integrity; it cannot. The invariant `AeIntegrityGrant` enforces is
that *an item that can backlash has a pool and an item that cannot does not*, so an ordinary cursed sword —
which is what nearly every cursed item in a world is — carries no pool at all. A ritual priced in integrity
would be one that could not be performed on the items it exists for, and the failure would be silent. So the
price is essence and experience like every other ritual, and the resistance is expressed in the two things that
make this one frightening: **it fails, and a failure can be permanent.**

**The lock is conditional on the failure, not independent of it.** This section names two bad outcomes and does
not say how they relate; they are built as one roll and then another — the purge rolls to fail, and *only a
failure* rolls to lock. Three reasons, in the order they mattered. It is the only arrangement in which the lock
**means** something in the fiction: the curse resisted, and this time the resistance held for good. It makes
"a very small chance" true by construction, since the unconditional odds are the product of two fractions. And
it gives the Warding Obelisk **both** of §14's jobs at once — *purge odds, and cuts the permanent-lock chance* —
without the two arguing, so building the room helps twice over on the harshest outcome in the mod.

**`CurseRemoval.MIN_FAILURE` is a rule, not a tuning number**, the same standing `RitualRisk.MIN_FAILURE` has: a
purge that a big enough room made certain would turn the harshest thing here into a chore with a known price,
which is exactly what this section says a curse must not become. **`MIN_LOCK` is *not*** — nothing here requires
the lock to stay possible in every room, so a tuning pass may take it to zero for the deepest rooms. The two are
named separately for that reason.

**The lock is a tenth of a per cent** (set 2026-09-22, the user's own number). It shipped at 2% for one day,
chosen so the warning would *weigh* something — on the reasoning that a risk a player does not feel is not a
risk. That reversed on contact with how players actually respond to a permanent loss on a routine operation:
they do not accept it and move on, they **route around it by never purging at all**, which kills the feature the
fear was meant to season. At a tenth of a per cent the lock stops being a tax and becomes a story, which is what
this section means when it asks for a curse to be something a player is genuinely afraid of.

**It is also configurable, in two keys that answer two different questions.** `permanent_curse_lock` is *should
this outcome exist in my world at all* — the disable this section requires. `curse_lock_chance` is *how rare
should it be*. Folding them into one number would have meant a server owner turning the feature off by finding
and trusting a zero, and a zero in a tuning field reads as "unset" to everyone who did not write it.

**The warning rounds away from zero, and that is why it has its own function** — and at a tenth of a per cent it
needs three bands rather than one. At a per cent or more, a whole number. Below that, one decimal, because
`0.1%` is the shipped figure and has to be printable exactly. Below *that*, a literal `<0.1`, because a
well-warded room drives this to thousandths of a per cent where printing `0.1` overstates it twenty-five times
and printing `0.0` denies it. **The figure shown is the unconditional one** — the conditional would understate
what is being warned about, and the failure chance alone would not mention it. And when a server has turned the
lock off, the clause **leaves the line entirely** rather than reading `0%`: a warning about something that
cannot happen trains players to ignore warnings.

**"Moved" is two fates, not one, and the player picks between them** (settled 2026-09-22). This section says
*moved* and describes the player *holding a cursed book*; section 4 says a book is the **transport format, not
the storage format**, made from an ordinary book. Read together those are two destinations for one verb, and the user's
answer was that **the choice is the player's, in the GUI**. So the altar offers three: **to the shelves**, **onto
a book**, or **destroyed**.

That is the right answer rather than a split difference, because the two conserving destinations are wanted at
different moments: a curse pulled off gear you are about to wear wants filing and forgetting, and a curse you
mean to sell or bury has to be something you can carry. An altar that picked one would be making a logistics
decision for the player every single time.

**Book output needs no custom item**, but it consumes one ordinary book from nearby Book Storage. Vanilla's
enchanted book carries any enchantment — curses included — in `STORED_ENCHANTMENTS`, and
`EnchantmentHelper.createBook` loads one; `ItemStack.enchant` routes to the stored component on an `ENCHANTED_BOOK` rather than to
`ENCHANTMENTS`, which is exactly what makes the book **cargo rather than a cursed book that curses its
holder**. What that earlier note had confused this with is §10's aetherial *tomes*, which are a reagent and a
different thing. A gametest asserts the distinction, because the two would look identical in a screenshot.

**Only one of the three needs shelf space**, which is what gives `LIBRARY_FULL` its conditional shape — and
**a book is the fate that still works in a room with no library at all, provided Book Storage has a blank**.
That matters more than it sounds: it
is what stops the Warding Obelisk being useless without the Aetherial Shelf, which §14 never asks for.

**The fate is a four-state click on the row, and there is no mode toggle anywhere on this screen.** A cursed row
cycles — untouched, *to the shelves*, *onto a book*, *will be destroyed* — and names which it is set to. A row
of buttons was the obvious shape and there is no room for one: the action line already has to carry a price, the
odds and the lock warning, which is this section's own requirement. **The cycle starts at the shelves**, the
tidiest of the two conserving fates, and rolling off the end resets there — so a row turned back on never
silently arrives set to destroy.

**One curse per ritual**, and the lock is the argument rather than the price: a batch would have to attribute a
single bad roll to one of several curses or to all of them, and an item that lost four at once to one unlucky
number would be four times the punishment described above, arrived at by an implementation detail.

**`aetherial:locked_curses` is a list of ids rather than a marker**, so locking one curse does not condemn the
rest of an item's curses — and it is network-synchronised, because the altar has to refuse a locked curse *by
name* on the client that is looking at it. **A locked curse stays locked when the config key is turned off**:
the component records something that happened rather than a rule being applied.

**Ten gametests, each falsified.** Every gate removed in turn fails its own case and nothing unexplained
beside it. There is deliberately **no seam that forces a failure without a lock** — that would be a third coin
existing only for a test — so the ordinary-failure case reads the result rather than dictating it and asserts
what is true of both failures. **Nothing of this has been seen in a client.**

---

## 7. Over-cap levels

Each enchantment **declares its own ceiling** in data. There is no global "+3" rule: an extra Fortune level is
worth far more than an extra Sharpness level, so one global rule would either waste Sharpness or break Fortune.
The cost is that players get no one-sentence summary of the mod's limits; that was accepted.

**No datapack override of the vanilla enchantment entry, and no parallel registry entry either.** This is not a
preference — it is what the sources permit. Verified and written up as section 36 of
`../VanillaStorage/docs/API-NOTES-26.2.md`:

- `ItemEnchantments.Mutable` clamps stored levels to **255 and nothing else**. `max_level` governs the
  *generation* paths — enchanting table, loot, anvil — not what a level may legally be. A mod that writes the
  component itself is not a generation path.
- Vanilla effect values are `LevelBasedValue`, an unbounded `float calculate(int level)`. `Linear`,
  `LevelsSquared` and `Exponent` keep scaling past the cap on their own, with no datapack work.

So the extension half touches **no vanilla file**, making it compatible with every other enchantment mod by
construction. An override would have been one file two mods fight over.

WARNING: the exception is `LevelBasedValue.Lookup` with a constant fallback, which silently flatlines past the
end of its table. **Every candidate enchantment must have its effect checked before it is promised as
scaling** — a flatlined enchant would take the player's tome and give nothing, and would look like a balance
choice rather than a bug.

### The first set

Ten, combat and tools together, chosen by one rule: **an enchantment earns extension only if its backlash
writes itself.** If there is no legible way for it to go wrong, it is not a candidate. Riptide, Depth Strider
and Feather Falling all fail that rule cleanly, which is the sign the rule is doing work.

| Enchantment | Backlash |
| --- | --- |
| Sharpness / Smite / Bane of Arthropods | the blow lands on the wielder instead of the target |
| Fire Aspect | the wielder ignites |
| Knockback | the wielder is launched, not the target |
| Power / Punch | the bow misfires and the arrow is consumed |
| Thorns | the thorns turn inward — **both halves**: the wearer takes the damage, and the piece that backlashed does not also retaliate. The second half is a mixin, because vanilla's retaliation is a data-driven `post_attack` effect with no event in front of it. Suppressed per piece and per enchantment, so one unlucky boot does not stop a helmet retaliating. |
| Efficiency | a burst of mining fatigue, and the block survives |
| Fortune / Looting | the drop is consumed — nothing falls. **For Fortune this is now a slip: the block does not break, its mining progress is lost, the tool digs badly for a second and takes a chip out of its durability.** The earlier wording had the block break and destroy its own drop, which contradicts section 8 and deletes what the player was mining for. Looting needs nothing extra — a cancelled swing kills nothing. |
| Protection | the incoming hit lands unreduced |
| Unbreaking | ironic: integrity drains double for that tick |
| Mending | **excluded by construction** — it is the thing the integrity pool routes around |

The altar takes an item **already at its vanilla cap**, the Aetherial Tome tier assigned to the target level by
section 10, and **XP**, and pushes **one chosen enchantment up one level**. Deterministic and targetable, unlike
the enchanting table. Cost rises with each level, and the rising cost is the gate — level-only tier has no gate
of its own.

### The ceilings

These ship as datapack entries under `data/minecraft/aetherial/enchantment_ceiling/`, one file per enchantment
holding one number. The numbers have not been played yet, so question 20 stays open for tuning — but the
*shape* below is decided, and two of the numbers are decided for reasons that are not taste.

| Enchantment | Vanilla | Ceiling | Why this number |
| --- | --- | --- | --- |
| Sharpness | 5 | 7 | The reference ladder. Linear at +0.5/level, so VII is +4 damage against V's +3. |
| Smite | 5 | 7 | Same shape but +2.5/level, so it grows faster from the same ceiling. Its target set is narrow enough to carry that. |
| Bane of Arthropods | 5 | 7 | As Smite. Note the slowness half does **not** scale — the amplifier is a constant (§37). |
| Power | 5 | 7 | Mirrors Sharpness deliberately; the same linear at the same rate on the other weapon. |
| Efficiency | 5 | 7 | `level² + 1`, so VII is 50 against V's 26. The hard flatline is at 32 (§37), far above this. |
| Fire Aspect | 2 | 3 | Duration is 4s/level, so III burns for 12s; past that the fire outlives anything it is applied to. |
| Knockback | 2 | 4 | Doubling a short ladder, and the backlash reads perfectly — the wielder is the one launched. |
| Punch | 2 | 4 | Mirrors Knockback for the same reason. |
| **Fortune** | 3 | **5** | The ore multiplier grows fast and unbounded through the loot tables, and this is the ore economy. **V is to be punishingly hard to reach** — the gate is cost, not the ceiling. |
| **Looting** | 3 | **5** | Same shape and the same gate. Per-loot-table `limit` values make the gain uneven between mobs in a way we do not control (§37). |
| **Unbreaking** | 3 | **10** | **X is meant to be genuinely unbreakable**, which vanilla's own curve does not deliver — see below. |
| **Protection** | 4 | **6** | V saturates a full set; VI is for everyone not wearing one. See below. |
| **Thorns** | 3 | **5** | Below the level at which its chance saturates. See below. |

**Protection goes to 6, and what that buys depends on how many pieces you wear.** Protection contributes its
level, the values sum across armour pieces unclamped, and the total is then clamped to `MAX_ARMOR = 20` (§37).
That clamp binds at different levels depending on the set:

| Pieces with Protection | at IV (vanilla) | at V | at VI |
| --- | --- | --- | --- |
| 4 | 16 | **20 — clamped** | 24 → **20, no gain over V** |
| 3 | 12 | 15 | **18** |
| 2 | 8 | 10 | **12** |

So **V is the last level a full four-piece Protection set can use, and VI is for everybody else** — a set mixing
in Fire, Blast or Projectile Protection, which share the same clamped pool; anyone still assembling a set;
anyone who has given up a slot for something other than raw damage reduction.

*(An elytra player was the obvious case for VI until the altar gained the ability to enchant items vanilla
refuses — see below. With Protection placeable on an elytra, that player has four pieces again and V saturates
them too. The case for VI is narrower than it first looked, and it is the mixed and partial sets that carry it.)*

The honest way to describe it on a tooltip is therefore **not** "more protection" but "more protection per
piece" — and it is worth remembering that the flat number is what the clamp counts, so a player who reaches
20 has finished regardless of how they got there.

**Protection needs no mod-side scaling**, at either ceiling: every level here comes from vanilla's own linear
value, and the earlier plan to reach past the clamp is dropped as unnecessary.

**Thorns stops at 5 because its chance saturates at 7.** Thorns is the odd one in the set: its *damage* is a
bare constant of 1–5 at every level and never scales, while its *chance* is linear at 0.15 per level (§37). At
V that is a 75% chance against vanilla III's 45% — a real gain, and honestly described as **more often, not
harder**. Stopping at V leaves the saturation point unreached, so no level in the range is dead. Like
Protection, this means **Thorns needs no mod-side scaling either**; the constant damage is a known property of
the enchantment rather than a bug to route around.

**Unbreaking is the one that needs code.** Vanilla's curve is a `fraction` of two linears that approaches a
ceiling without reaching it — at level X a tool is at 10/11 ≈ 91% and a *piece of armour* is at 20/55 ≈ 36%
(§37). Neither is "unbreakable", and the armour number is barely above vanilla III's 30%. So Unbreaking X
meaning what it says is a mod-side behaviour, not a datapack number, and the last five levels are gated by
reagents rather than only by rising cost. The first is **built** (still-open 26): reaching the declared ceiling
writes vanilla's own `unbreakable` component, repairs the item to full, and remembers the damage it was
carrying, so extraction can take the unbreakability back and hand the wear over with it. The reagents are still
open — see question 28.

Two details of that worth stating here, because both are about not lying to the player. It keys on the
**declared ceiling**, not on the literal ten, so a datapack that stops Unbreaking at VIII means VIII to be the
level that delivers on the name. And an item that was **already unbreakable** for some other reason — an
operator handed it out that way, another mod made it so — is left alone entirely: it gets no seal, so a later
extraction cannot strip a property the altar never granted.

An enchantment with no file here gets its vanilla maximum as its ceiling, which reads as *not extendable*. That
is the safe default in both directions: a half-written pack cannot hand out levels nobody designed, and this
mod changes nothing it was not asked to.

### The altar places enchantments vanilla refuses to place

**Protection on an elytra, Efficiency on shears, Fortune on a hoe — the altar can put an enchantment on an item
the anvil and the enchanting table will not.** This is the second half of the same discovery that makes
over-cap levels possible, and it costs no more code: `supported_items` is a *generation* gate, exactly as
`max_level` is. It reaches gameplay only through NeoForge's `supportsEnchantment`, which the enchanting table
and the anvil call and nothing on the effect path does. A mod writing the component directly is not a
generation path. Verified as §39 of the workspace API notes.

It fits the spine without stretching it: the mod's one verb is *transfer*, an enchantment is a substance with a
location, and "this item will not accept it" was never a property of the substance — it was a property of the
machine doing the moving. The altar is a better machine.

**Which pairings are allowed is a curated list, not a rule.** The mod declares them as datapack entries beside
the ceilings, one file per enchantment naming the extra items it may go on. Protection onto elytra is the first.

Curation rather than an automatic predicate is the decision, and the reason is that **no automatic predicate
exists**. The obvious one — "allow it when the enchantment's `slots` can line up with the item" — does not
work, because `slots` only gates half the effects. There are two dispatch families (§39):

- Effects that fire **because you are wearing the item** — protection, thorns, mob XP — go through the
  per-slot path and *are* gated by `slots`.
- Effects that fire **because you are using the item** — weapon damage, knockback, durability, block XP,
  projectiles — are dispatched straight off the stack with **no slot check at all**.

So Sharpness on a helmet is not blocked by anything: it contributes nothing while the helmet is worn, and it
genuinely does apply if the player swings the helmet. The game will honour almost any pairing *somewhere*.
Whether a pairing is worth selling is therefore a design judgement, and a curated list is what a design
judgement looks like when it has to be written down.

The cost accepted: every new pairing is a file somebody authors, and players will ask for ones that are not
there. The gain is that every pairing in the mod was looked at by someone, and none of them is a purchase that
quietly does nothing.

**The test a pairing has to pass** is not "is it legal" — almost everything is — but **"does this enchantment
do its job in the way a player actually uses this item"**. Sharpness on a helmet fails it: the enchantment
technically applies, but only if the player swings the helmet, which nobody does. Every pairing below fires in
normal use, and each one exists because vanilla's refusal is drawn by *tag membership* rather than by anything
about the item.

**Elytra takes the armour enchantments** — Protection, Fire Protection, Blast Protection, Projectile
Protection, Thorns.

An elytra is armour you wear in the chest slot. It is excluded only because it is not in
`#minecraft:chest_armor`, and therefore not in `#minecraft:enchantable/armor` — it sits in
`enchantable/durability` and `enchantable/equippable` instead. All five enchantments are `slots: ["armor"]` or
`["any"]`, the elytra occupies `CHEST`, and `CHEST.isArmor()` is true, so all five fire on the equipment path.

**Axes take the melee enchantments swords already get** — Knockback, Fire Aspect, Looting.

Axes are in `enchantable/sharp_weapon`, which is why Sharpness, Smite and Bane of Arthropods already work on
them. They are *not* in `enchantable/melee_weapon`, which is what Knockback, Fire Aspect and Looting require.
That is the whole of vanilla's objection to a Looting axe. Knockback fires off the held stack; Fire Aspect and
Looting are `slots: ["mainhand"]`, satisfied by an axe in the main hand — including Looting's loot-table path,
which reads the mainhand through `getSlotItems`.

**Tridents take the damage enchantments** — Sharpness, Smite, Bane of Arthropods.

A trident is in `enchantable/durability` but in neither `weapon` nor `sharp_weapon`, so it can carry Mending
but not Sharpness. It fires on both the melee stab and the thrown hit: `modifyDamage` runs off the weapon stack
with no slot check, and a thrown trident carries itself as `firedFromWeapon` — which is exactly how Impaling
already works.

**Crossbows take the bow enchantments** — Power, Punch, Flame, Infinity.

`enchantable/bow` is the single item `bow`, while a crossbow fires the same arrows at the same things. The
fired arrow carries the crossbow as `firedFromWeapon`, and `AbstractArrow` calls
`EnchantmentHelper.modifyDamage(level, this.getWeaponItem(), …)` on hit, so Power and Punch apply; Flame runs at
fire time through `onProjectileSpawned`.

Infinity was refused on a first pass and that was wrong. `CrossbowItem extends ProjectileWeaponItem`, whose
`draw` calls `useAmmo`, which calls `EnchantmentHelper.processAmmoUse(level, weapon, projectile, 1)` with the
crossbow as the weapon — the same hook the bow uses. Infinity sets ammo use to zero there and the arrow comes
back marked `INTANGIBLE_PROJECTILE`, exactly as with a bow. It fires. Note that it stacks harmlessly with
Multishot, whose extra arrows were already free.

**Deliberately refused, as the shape of what does not qualify:**

| Pairing | Why not |
| --- | --- |
| Sharpness on a helmet | Applies only if the helmet is swung. The canonical failure. |
| Feather Falling on an elytra | `slots: ["feet"]` against a chest-slot item — it would write, show on the tooltip and **never fire**. |
| Efficiency on a sword | Would work, but swords already break cobweb and bamboo instantly. Power creep with no fantasy behind it. |
| Fortune or Silk Touch on shears | `enchantable/mining_loot` excludes shears on purpose; shear drops respond to neither. |

### The altar combines enchantments vanilla keeps apart

**Infinity with Mending, Sharpness with Smite, Multishot with Piercing.** This is the third of vanilla's three
generation gates falling to the same argument. `exclusive_set` is consulted in exactly three places —
`AnvilMenu`, and the two helpers serving the enchanting table's roll and the loot paths — and none of them is on
the effect path (§40 of the workspace API notes). An item carrying both Infinity and Mending simply has both,
and both work.

**It is a capability the structure grants, not a property of the altar.** Per section 2, a bare altar does
little and each component unlocks an operation; combining exclusives is one of those operations, and it should
be among the later ones. Making it free from the first altar would flatten the one genuine build tension the
enchanting game has — that an item has a limited number of things it can be good at.

**Which pairs are pardoned is curated**, in a registry beside the ceilings and the widenings, and it is the
same test as before asked of a pair: *does each enchantment still do its job with the other present?*

| Vanilla's exclusive group | Pardoned | Why |
| --- | --- | --- |
| bow — Infinity, Mending | **yes** | Unrelated effects: one zeroes ammo use, the other repairs from XP. The single most-asked-for combination in the game. |
| crossbow — Multishot, Piercing | **yes** | Unrelated: arrow count against pass-through. |
| boots — Frost Walker, Depth Strider | **yes** | Unrelated: one freezes the surface, the other speeds movement through liquid. |
| damage — Sharpness, Smite, Bane, Impaling, Density, Breach | **yes** | All separate `damage` effects with different requirements, so they genuinely stack rather than overwrite. Smite still only fires against the undead. |
| armor — Protection, Fire, Blast, Projectile | **yes** | All feed the same pool, so the clamp at 20 keeps this honest — it buys coverage across damage types, not a higher ceiling. |
| **mining — Fortune, Silk Touch** | **no** | Legal and pointless. Block loot tables branch on a Silk Touch `match_tool` condition first, so the Fortune branch is never reached: it would sit on the tool, read correctly, and do nothing. |
| **riptide — Riptide, Loyalty, Channeling** | **no** | These genuinely conflict in use rather than in data. Riptide means the trident is never thrown, and both Loyalty and Channeling only mean anything to a thrown trident. |

The two refusals matter more than the five pardons: they are what keeps this from being "the altar ignores the
rules" and makes it "the altar knows which rules were bookkeeping".

### The cost curve changes shape past a threshold, per enchantment

Section 3 says cost rises with each level. That is not enough on its own for the enchantments whose top levels
are meant to be landmarks rather than purchases: **past a per-enchantment threshold the altar demands
different reagents, not merely more of the same**. Unbreaking past V is the stated case, and Fortune V and
Looting V are meant to be reached rarely by anyone.

This is what stops a player with a large essence bank buying every ceiling in an afternoon, and it gives the
tome tiers in section 10 — with higher tiers weighted toward harder, more dangerous structures — something to
gate that is worth the trip. All tiers also have the crystal-refinement and altar-ritual routes described there.
The threshold and the reagents are per enchantment and undecided.

---

## 8. Instability, backlash and integrity

An over-cap enchantment has a **chance of backlash per use**, scaling with how far past the cap it sits.

A backlash does three things:

1. **Spends integrity** — never durability.
2. **Fizzles the action.** The swing deals no damage; the block does not break. Tempo is the currency that
   reads clearest in the moment.
3. **Applies that enchantment's own flavoured consequence**, from the table in section 7 — Sharpness makes it
   look like the player struck themselves.

Per-enchantment backlash is the mod's content, not a generic penalty, and it is what lets the new enchantments
be designed around the same spine instead of bolted beside it.

**The roll is per enchantment, not per item, and the third consequence is why.** A single combined roll is the
tidier probability, and it was rejected because it has nothing to attribute the flavoured consequence to — an
item carrying two borrowed enchantments would backlash without the mod being able to say which one did it. The
cost of rolling separately is that a use can fire twice; that is accepted and bounded, because **the action
fizzles once however many fired** — tempo cannot be spent twice — while the integrity drain is charged per
firing, so an item borrowing from two enchantments genuinely does run dry faster. The single combined figure
still exists, but only as something a *surface* states: the altar's warning panel and the lookup screen need one
number for the item, and a player shown only the larger of two chances would be told something false.

**Every roll is taken before any integrity is spent.** Charging each firing as it is found would make the result
depend on the order the enchantment component happened to iterate in once the pool ran low, which is not an
order this mod controls and not one a player could ever see.

### Aetherial integrity

A **second pool on the stack, in its own data component**, entirely separate from durability.

Backlash spends integrity and never durability, so **Mending and Unbreaking are structurally blind to it**.
This is the point: without it, a Mending item makes the entire instability system free and the mod's spine
snaps. Routing around Mending by construction beats special-casing it.

Integrity is refilled **only at the altar**, from the essence pool.

**At zero integrity the item becomes hardly usable — it never goes dormant and it never breaks.** All three
alternatives were considered and rejected for stated reasons:

- *Dormant* (over-cap levels stop applying until repaired) reframes a permanent upgrade as a rented one. The
  over-cap level is bought, not leased.
- *Breaking* deletes hours of investment; players respond by never touching the mechanic.
- *An endless escalating spiral* is untunable and cannot be explained on a tooltip.

**"Hardly usable" is backlash turned permanent: at zero integrity, every use has a high chance to fizzle.** It
is not a separate penalty with its own rules — no attack-speed modifier, no mining-speed modifier, nothing new
for a player to learn. It is the backlash roll of this same section with its chance pushed near certainty,
which means the punishment for running dry is exactly the thing the player has been avoiding all along, only
now unavoidable.

Three consequences follow, and they are the reason this is written here rather than left as a number:

- **The item still works, occasionally.** A fizzle costs the swing, not the sword. Walking home on a
  hardly-usable pickaxe is slow and infuriating and entirely possible, which is what separates this from
  breaking.
- **There is nothing extra to implement.** The zero state is a branch in the backlash chance function, so it
  cannot be built before backlash is, and it cannot drift away from it afterwards.
- **The tooltip already says it.** An enchantment that can backlash has to declare so (section 9); at zero, the
  same sentence is simply always true.

**Display:** a second durability-style bar in the inventory slot, plus an exact figure on the tooltip. The bar
exists because the punishment for ignoring integrity is severe, and a tooltip-only number is precisely what
players do not read until it is too late.

**Where a pool comes from, and where it goes.** An item gets one **whenever it carries something that can
backlash**, by whatever route put it there — the altar, the anvil, the enchanting table, `/enchant`, loot, or
another mod. That breadth is not generosity: §14 makes loot exempt from the Brazier rule on purpose, so *a found
dangerous item fades as its integrity runs out*, and that sentence requires something to give a pool to an item
it never saw created. The same rule runs backwards — an item whose last dangerous enchantment is extracted keeps
**nothing**, because an inert pool would draw a bar on an ordinary item forever. So the component's presence
means exactly one thing: *this item can backlash*.

**A pool is widened and never shrunk**, except to nothing. Reaching deeper grows the budget and keeps what is
in it, because widening is not a repair and an item that arrives damaged leaves damaged — the alternative would
make the altar's refill service free as a side effect of buying a level.

**Only a backlash spends it.** Not every use: that would be durability wearing a second name, which is the
reading this section rejected when it made integrity a second pool in the first place.

---

## 9. New enchantments

Four groups, all registered normally as this mod's own entries.

**Where each one comes from is declared per enchantment**, exactly as its over-cap ceiling is (section 7).
There is no single rule: some aetherial enchantments can be rolled by the vanilla enchanting table at high
power, others exist only through the altar, and which is which is a data field rather than a global policy.

This is what makes discovery work without weakening the altar. A player who pulls a strangely coloured
enchantment off an ordinary table has a reason to go and find out what it is — and the ones that never appear
on a table stay unmistakably the mod's own.

**Backlash-native powers** — designed so the backlash is the power inverted, which means each gets its
consequence for free:

| Enchantment | Effect | Backlash |
| --- | --- | --- |
| Siphon | hits heal the wielder for a fraction | the heal reverses onto the wielder |
| Echo | the strike repeats at reduced damage | the echo lands on the wielder |
| Arcing | damage chains to nearby mobs | the chain earths through the wielder |
| Stasis (armour) | nullifies one otherwise-fatal hit | it fails, and the hit lands doubled |

**All four are built.** Their definitions ship as generated datapack JSON and none of them carries an effects
component, because **no `post_attack` effect is handed the damage amount** — the dispatch gives an effect the
victim and the damage source, which is enough to set something alight and not enough to take a fraction of it.
They live on the game bus beside the backlash instead. **Their source is settled by a vanilla tag rather than a
fifth registry**: absence from `#minecraft:in_enchanting_table` is exactly "the table will never roll it", so
all ten of the mod's own enchantments ship altar-only, and adding one to the tag is how that would change.

**Vision** is a helmet enchantment with two levels and its own incoming-damage backlash. Level I extends the
underwater environmental far plane by 35% of its vanilla range, capped at the ordinary render-distance end and
leaving the vanilla near plane, water color and ambience intact; level II adds a 0.4 floor to the lightmap's
night-vision blend, while a stronger vanilla night-vision or conduit blend remains in control. Neither benefit is
a potion effect. A backlash stores an expiry 60 game ticks ahead on the firing helmet; that synced item component
drives a three-second black render override on the client, without an effect or a bespoke packet. Its `base`
timing makes both levels dangerous from level I.

**Stasis is paid for twice, and that is decided.** It spends **integrity** for the save — the pool is the
budget, so a dry pool means no save, which is the zero state doing its work rather than a new mechanic — *and*
it goes on a **cooldown**, because the pool alone would turn a full pool into a short spell of immortality
rather than a number of second chances spread through a fight. The level buys a shorter wait, not a cheaper
save: making it do both would mean a higher level is better in every direction at once, which is the shape the
pool exists to avoid. The wait is held in an `aetherial:stasis_ready_at` component **on the stack**, so two
pieces of Stasis armour are two independent second chances.

**Their consequences scale with level, not with depth past the cap.** All four are `base`-timed — dangerous at
levels the game itself would grant, where depth is zero — so a depth-scaled consequence would be no consequence
at all for the levels most players will ever see. This is the one place section 9's rows differ arithmetically
from section 7's.

**Utility powers** — vein mining, auto-smelt, soulbound and similar. These drift from the enchanting fantasy
and compete with mods players already have, which was weighed and accepted: tool backlash ("the vein is
consumed, nothing drops") is punchy enough to earn its place.

**The stabiliser, and it is built: `aetherial:grounding`, shown as Grounding.** It competes for the same item
slots as everything else, creating the mod's central build tension: spend a slot on power, or on not being
punished for it. It also makes the new-enchantment half load-bearing rather than decorative.

**It reduces backlash *chance* — still-open 25, decided.** Fewer firings, each costing exactly what one costs
now. The other two readings were weighed and lost: reducing *severity* would mean a second set of numbers
sitting beside section 7's table and disagreeing with it, and reducing *drain* would make the stabiliser a
bigger pool wearing an enchantment's clothes, which the altar can already sell you. Reducing chance keeps the
whole of it as **one term in `BacklashChance`**, the class that already owns every number of this kind.

**Multiplicative, not subtractive**, and that is forced rather than tidy. A flat subtraction of anything at or
above the curve's floor term would take a backlash-native enchantment at level one to exactly zero — a
stabiliser that makes Siphon perfectly safe is one that deletes half of this section — and it would be worth
wildly different amounts at different depths. A proportion is the same promise everywhere and is a sentence a
player can be told: *a quarter of the danger, per level*.

**And at the fourth level it reaches nothing, which is now the shipped rule.** This paragraph used to end *it
can never reach immunity*, the mirror of the curve's own refusal to reach certainty, and that was deliberately
overturned: a quarter per level means the fourth level is where `1 - 0.25 × level` lands on exactly zero, so
the cancel is not a rule bolted onto the curve but **the curve being allowed to terminate where it always
wanted to**. The level is derived in `BacklashChance.cancelsAt()` rather than written down, so retuning the
per-level share moves it instead of leaving a stale 4 behind.

**The sentence the old rule protected survives, by a better route.** *An item that cannot backlash is an item
with nothing borrowed on it* was the argument, and it is kept by `GROUNDING_CANCELLED_DEPLETED_CHANCE`: **a dry
pool still turns on the most grounded item in the game**, at a small flat chance. So *the loan is always owed*
is still literally true at every level the mod can grant — what changed is that the loan is collected at the
moment the budget runs out rather than continuously. The residual is flat and deliberately not scaled by
depth: the cancel is total for the curve, and letting depth back in through the one branch it does not zero
would reintroduce, in the only place it still applied, the slope the player was told their Grounding removed.

**It is a config key, `full_grounding_cancels_backlash`, and it defaults to on.** Immunity is the mod's stance
rather than an accommodation; the key exists for servers that want `MIN_GROUNDING_FACTOR` back, under which no
amount of Grounding ever buys silence. Turning it off changes no other number and invalidates no item, which
is what made a config key the right shape for this rather than a datapack entry. It is a **server** config, so
it is the world's answer and not the player's, and it syncs to clients — which section 15's lookup screen
genuinely needs, since a client computing odds from its own defaults would confidently show numbers the server
was never going to roll. This is the mod's **first** config; section 6's permanent curse lock was promised one
long before and now has a spine to hang off.

**It reaches the zero state too, at a smaller rate.** *Yes*, because an enchantment that silently stops working
at the moment a player most wants it is one the altar panel cannot honestly describe — and because the zero
state *is* backlash, so a stabiliser that fought everything except it would be fighting a definition rather
than a mechanic. *Smaller*, because the pool is the budget, and a Grounding that blunted a dry pool as hard as
it blunts the curve would make running dry a thing to shrug at.

**Grounding has no handler at all**, which makes it the only one of ours that fires on no event: it is read
straight off the stack by the roll when *something else* on the item fires. **The slot it takes is the entire
cost.**

**Why it cannot backlash on itself, corrected.** This used to say it declares no backlash timing *and no
ceiling*, "so it can never reach a level at which the default timing would bite". **It has a ceiling now**, and
that reasoning is dead: at its ceiling Grounding *is* over cap, `BacklashTiming.DEFAULT` answers yes, and the
first gate opens. The only thing still refusing it is **the second gate — the absent row in section 7's flavour
table**, which an enchantment with no consequence the mod can name can never pass. That absence went from one
of two protections to the only one without a line of code changing anywhere, which is the kind of thing found
by a player rather than by a reader, so `grounding_does_not_itself_backlash` now walks every level up to and
including the ceiling instead of checking level one. It ships **altar-only** like everything else of ours — it was the obvious candidate for the
discovery hook above, being harmless, and that was decided against: everything aetherial comes from the altar.

**It is placed and priced exactly as Renewal is** — the same `#enchantable/durability`, the same `any` slot
group, the same anvil cost. The two are no longer *identical*, because Grounding now declares a ceiling and
Renewal does not; the choice the paragraph below sells is unaffected, since a ceiling is something the altar
offers afterwards rather than a term in what either costs to fit. That is deliberate rather than lazy: the paragraph below sells the two as a choice
for one slot, and a choice is only real if both fit in the same place and cost the same to fit. Pricing them
apart would have made the decision partly economic when it is meant to be entirely about which problem you
have.

The name is not the spec's own word. *Stabiliser* reads as a noun for a thing you install; every vanilla
enchantment is a participle or a state. **Grounding** is both, and it is the sentence the mod already tells —
Arcing's backlash earths through the wielder, and this is what gives the borrowed power somewhere else to go.

**Passive integrity repair** — a later enchantment that slowly restores integrity from the player's stored
essence, without a visit to the altar. This is deliberately **Mending's analogue**: Mending repairs durability
from XP orbs, this repairs integrity from essence. The parallel is the point — a player already understands the
shape, and it gives the essence pool a second job beyond ritual payments.

It is **distinct from the stabiliser**: one prevents damage, the other repairs it, and a player should be able
to choose between them or spend two slots to have both.

**It is called Renewal** (settled 2026-09-21), and it is **built**: `AeRenewalHandler` on the player tick, with
its arithmetic in `RenewalRepair`. Three things about the build are decisions rather than details. It repairs
**only what is equipped**, though it may be *placed* on anything with durability — repairing a chest full of
gear would make integrity a problem solved by owning backpacks, and Mending draws the same line. It **can never
backlash**: it ships no `enchantment_backlash` entry and no ceiling, so an enchantment whose job is repairing
instability is never a source of it, and section 14's Brazier rule does not bind it. And **a player who cannot
pay gets nothing** — not a free point, not a part-paid one. Renewal's model is Mending and Mending is free, so
that is the rule most likely to be relaxed by a later edit, and it is the one thing here with tests written
specifically to stop that.

### When an enchantment backlashes is declared per enchantment

Some aetherial enchantments are dangerous from level one; others only once pushed past their cap. **This is a
data field**, like the ceiling (section 7) and the source (above), not a global rule.

It ships as a **fourth datapack registry**, `data/<namespace>/aetherial/enchantment_backlash/<enchantment>.json`,
holding one value: `"timing": "base"` or `"timing": "over_cap"`. **Absent means `over_cap`** — the ordinary
borrowed-power rule — so only the dangerous ones have to say anything, and a half-written pack can never make
an enchantment newly dangerous. It is a registry of its own rather than a field on the ceiling entry because
the ceiling registry treats *an entry exists* as meaningful in itself; a field there could not be declared
without also declaring a ceiling, and an enchantment dangerous at level one with no over-cap levels would have
to file a decoy number.

The cost of that flexibility is real and was accepted: **"backlash means over-cap" stops being a rule that can
be taught**, and a player cannot tell whether an enchantment is safe without checking it. Something therefore
has to carry that information — an enchantment that can turn on you must say so.

**And it is not the tooltip.** This section used to say it was, and that was overruled once there was something
to weigh it against: spelling an enchantment's effects out on the tooltip is too many lines, and a tooltip that
grows a paragraph per enchantment is worse than one that says less. The warning lives in two places instead:

- **On the altar, while you are applying it.** This is the moment the information is actually load-bearing —
  the player is choosing to take the enchantment on, and the GUI has the room to say what it does and what it
  costs in full sentences rather than in a word.
- **In a lookup screen, on a shortcut**, for afterwards. Applying it is one moment and owning it is the rest of
  the game, so there has to be a way back to the same text without visiting an altar.

Section 11's tooltip therefore keeps doing only what it already does: colour by depth past the cap, and name the
enchantment as ours or vanilla's. It does not grow a danger line.

**Any enchantment that can backlash at base level requires a Brazier to create or apply** — the rule that keeps
integrity drain and integrity refill gated behind the same block. See section 14.

---

## 10. Economy

Two different needs, and conflating them is the mistake to avoid: **tomes are a one-time cost that gates
progression; essence is recurring upkeep and must therefore never dead-end.**

### Aetherial tomes — three tiers and three guaranteed routes

The design uses **three distinct Tome tiers**. These are working tier labels, not final item names or
registry ids.

For an enchantment with vanilla maximum `M`, declared ceiling `C`, and a requested over-cap target level `L`,
the Tome tier is `clamp(ceil(3 × (L - M) / (C - M)), I, III)`. The fraction measures progress from the vanilla
maximum to that enchantment's own ceiling, so it applies across ladders of different lengths. A two-step ladder
uses Tier II then Tier III; a one-step ladder uses Tier III; Unbreaking's longer ladder spans all three bands.
Levels at or below the vanilla maximum do not require a Tome.

**Every tier is obtainable through each of these three routes**, and no route replaces the others:

- **Structure loot, weighted by danger** — harder, more dangerous structures favor higher tiers. The exact
  structures, weights and loot tables remain open.
- **Tome crystal worldgen and refinement** — crystal buds occur more rarely in amethyst geodes and grow on
  lush-cave ceilings among glow berries. Crystal can be refined into every Tome tier; exact yield and refinement
  recipes remain open. "Tome crystal" is a descriptive working name, not a final item name.
- **An XP-based altar ritual** — each tier can be crafted from a book, Tome crystal, existing rare materials and
  XP. Higher tiers cost more XP. Exact materials, counts, XP costs and ritual details remain open.

This deliberately uses **no new bosses**: the existing vanilla bosses do not fit this mod, and building new
ones is a second project. A Magician trade may supplement these routes, but it does not replace the requirement
that every tier be reachable through all three.

### Essence — the upkeep resource

Renewable. It pays for integrity refills and for extraction, and its **bank is a per-player pool, not an item or
a per-altar tank.** A thrown bottle can scatter motes into that bank without storing the bank itself.

The player banks essence from world one; any altar they build simply spends from that personal pool, and the
altar's GUI is where the pool is *viewed and spent*, not where it lives. This was the resolution to a genuine
contradiction in the earlier design: essence was to be GUI-stored **and** collectable before an altar existed,
and those cannot both be true of something the altar holds.

Making the pool player-bound settles it completely — "you arrive at your first altar with a bank already
accumulated" becomes literally true, and essence can never be lost to an altar that was broken, griefed or
forgotten.

Two costs were accepted knowingly:

- An invisible personal resource is **less tangible** than an item or a tank you can look at.
- It **cannot be automated, piped or shared** between players on a server. Essence is something a player earns,
  not something a base produces.

**The bank is built**: a per-player data attachment, persisted, kept across death, and synced to its owner
alone. The altar's panel shows it under a rule, separated from the room's own figures because it is a fact
about the player rather than about the altar. Spending is **all-or-nothing** — a price is paid or the ritual
does not happen, which is the one place essence deliberately behaves unlike integrity, a pool that drains to
zero. There is **no cap**, because this section does not give one.

**Essence is a second experience bar** (settled 2026-09-21), and that shapes everything about it:

- **Read in levels, not points.** Points are storage; levels are the interface. The curve is **vanilla's own**
  — mirrored deliberately, because a player already knows in their hands how fast that bar moves, and a curve
  of our own would have to be learned for no gain. What makes essence a different resource is the rate it is
  *earned* at, not the shape of its levels. Only the total is stored; level and progress are derived every time
  they are asked for, because three fields updated by different paths eventually disagree and one cannot.
- **It drops, and you walk over it.** Killing something scatters **motes** on the ground rather than adding a
  number to a hidden bank — a payout you did not see teaches nobody where essence comes from. A scatter is
  split into several motes rather than one, because the size of the scatter is the only feedback about how much
  was just gained or lost. Motes are **not** a subclass of vanilla's experience orb: its merging is private and
  matches on its own class, so a subclass would merge with vanilla orbs and silently convert one resource into
  the other. The physics are written out instead and there is no merging at all.
- **A tank in the corner.** A vertical bar bottom-right, always on screen, filling upwards. Vertical rather
  than horizontal so it is never mistaken for the experience bar at a glance, and always drawn even at nothing
  — an empty tank is how a player learns the resource exists, and this mod has no other always-visible surface.
- **Death costs it.** Seven points a level, capped at a hundred, scattered as motes exactly as vanilla scatters
  experience; **the rest is lost.** A bar death cannot touch is not a bar worth protecting. The two exceptions
  are vanilla's: returning from the End, and `keepInventory`.

**Bottle of Essence** (settled 2026-09-24) is thrown and dispensed like a vanilla Bottle o' Enchanting. On
impact it scatters 3–11 essence points as motes, with no vanilla XP. It is added at a provisional 12% chance,
one or two bottles, to vanilla structure chest tables whose own entries can give enchanted books. The magician
will also trade it once his profession exists; that trade is part of the separate magician work.

**Lush caves give up a little essence** (settled 2026-09-24, the user's two answers together): picking glow
berries, or breaking an azalea, a flowering azalea or a spore blossom, **sometimes** scatters a few motes, and
**loose motes now and then appear in the air** near a player standing in a lush cave — a place that looks magical
should be a little magical. Player-caused only, like kills. The plants are a tag, `aetherial:lush_essence`, so a
datapack can add another mod's cave flora; glow berries are handled apart because they pay when *picked*, a state
change on the vine rather than a block breaking, and a pick is checked a tick after the click so a click that
picked nothing pays nothing. The rates are provisional and small on purpose — an expected harvest is worth less
than one essence, so a bed of azaleas never out-earns fighting — and live in `CaveEssence`.

**Essence comes from killing things**, with structure-chest bottles as an additional findable source. The
magician's trades and a ritual that converts experience to essence are also planned. Kills came first because they are the
only one of the three not behind an unbuilt subsystem: the magician needs a villager profession that does not
exist, and an experience ritual needs section 3's staging and the altar's commit surface.

**The rate rides vanilla's own experience number** rather than a per-mob table of this mod's own, at a
provisional quarter-point of essence per point of experience (still-open 5, and `EssenceGain` is its one home).
Experience is already the game's opinion of how significant a kill was, so a chicken is worth almost nothing and
a boss is worth a great deal, with no list for this mod to own, get wrong, or fail to extend to modded mobs. It
also settles *renewable and never dead-ending* by construction, since experience is infinitely renewable.

**Nothing is taken from the player's experience.** Essence is scattered *beside* the experience, not out of it:
a cut would quietly tax vanilla enchanting, which section 1 is explicit about not doing, and extraction already
charges experience separately, so experience would be paying twice. **Killing a player scatters nothing** — that
would make PvP an essence farm and put a currency on killing people, which is nowhere in this spec.

The fraction is paid as a **chance rather than floored**, which is vanilla's own idiom and matters more than it
looks: at a quarter-point each, a chicken is worth less than one whole point, and integer arithmetic would floor
that to nothing forever for every small mob in the game.

---

## 11. Tooltip

`Enchantment.getFullname(Holder<Enchantment>, int level)` is **static** and hardcodes its colour — red for
`EnchantmentTags.CURSE`, gray otherwise — and `ItemEnchantments.addToTooltip` calls it directly at both call
sites with no NeoForge hook between. So **the tier colour needs a Mixin on `getFullname`**: one method, both
call sites. Rewriting the component from a tooltip event afterwards would mean string-matching a translated
name, which breaks in every locale.

**Name and numeral are coloured separately** — this is what "separate tier and enchant color" asked for, given
that tier is the level:

- **Name** — vanilla gray for extended vanilla enchantments, the aetherial violet `#B27BFF` for this mod's own,
  so a player can see at a glance which enchantments are ours. Deliberately independent of the level: the name
  answers *whose enchantment is this*, and that does not change when the altar pushes it further.
- **Numeral** — coloured by depth past the cap, deepening the further it goes. VI pale, VIII vivid. The number
  carries the danger. It ramps from `#B27BFF` at one level past the cap to `#D44A4A` at three, and holds there.

**Curses keep vanilla's red, always** — even one of ours, even over cap. That red says the player cannot remove
this, which is a more urgent warning than ours, and painting over it hides the worse news behind the better
news.

Both values are settled (still-open 24) and live in `AeColours`, which the integrity bar reads too.

**The tooltip deliberately does not say whether an enchantment can backlash.** That was section 9's original
plan and it was overruled: the effects belong on the altar while you are applying them, and in a lookup screen
on a shortcut afterwards, because listing them here would cost too many lines. See section 9.

The numeral is `Component.translatable("enchantment.level." + level)`, and **vanilla ships those keys only
through `enchantment.level.10`**. That is not a constraint in practice: **ten levels is the ceiling for this
mod**, so no enchantment here reaches a key vanilla does not ship and no lang entries of our own are needed. A
third-party datapack declaring a ceiling above 10 would render a raw translation key.

---

## 12. The magician — a new villager profession

A new villager profession with **four service roles**. He is not decoration, and some of his work also depends
on having a living, employed Magician linked to a Desk in an altar's room (section 14).

**He sells tomes and reagents.** Trades may be an additional way to acquire tomes, but all three routes in
section 10 remain independently available for every tier. His exact trades, tier unlocks and prices are open;
they must not make the structure and crafting routes redundant or turn enchantment-selling into an emerald
faucet.

**He buys extracted enchantments.** This gives the library an outlet: an enchantment you stripped and do not
want becomes emeralds. It makes stripping junk gear worth doing from the very first enchanted drop a player
finds, which is far earlier than anything else in this mod becomes relevant, and it turns the library from a
warehouse into a business. **Its prices need watching** — this is the obvious route to an infinite emerald
faucet.

**He is the early-game essence source.** Villagers exist from world one, which is exactly the property the
essence design needed: a player can bank essence long before an altar exists, because the pool is theirs rather
than the altar's (section 10).

**He performs selected rituals the player cannot yet.** A living employed Magician is required for some rituals;
the exact per-ritual mapping is open. The service gives a reason to *travel to him* rather than only buy from
him, and lets a player witness the mod's spectacle before they can build a structure capable of it. This is the
most work of the four: ritual logic that runs at a villager rather than at an altar.

⚠ **The service role is the balance risk.** If his ritual is strictly better than a player's own altar, the
altar becomes pointless; if it is strictly worse, nobody uses him twice. Whether he is *better* or merely
*earlier* is not decided.

⚠ **He is on the onboarding path.** Some, but not all, villages generate with a Magician and a Magician's Desk.
Ordinary village exploration should make finding one reasonable, while no individual village guarantees one.
This is a deliberate middle frequency: the Magician is neither a guaranteed fixture in every village nor a rare
special find.

His workstation is the **Magician's Desk**. It is priced closer to expensive than cheap, but as a midgame
supporting tool rather than a late-game or endgame purchase. Its exact recipe is open. The Desk doubles as a
conditional room component under section 14's link and employment rules; it contributes nothing by itself.

---

## 13. The in-game guide

The mod needs a **Ponder-style setup guide**. This is not polish: a structure with free placement, obstruction
dimming and diminishing returns cannot be explained in prose, and a player who does not understand it will
build a room that quietly underperforms and blame the mod.

**It is built by extending the structure renderer, not by writing a scene engine.** The mod already needs
in-world component tethers and a GUI panel for diagnostics. The guide extends that into a **hologram**: "show
me a working room" renders a translucent example *around the player's own altar*, and stepping through it
introduces one component type at a time with a caption.

Two reasons this beats the alternatives:

- It is **far smaller** than a scripted scene system, because the renderer it needs already has to exist. A
  real Ponder clone — off-world schematic, timeline, camera moves, highlights — is realistically comparable in
  size to the rest of this mod, and would delay everything else.
- It teaches **in the player's actual room**, not on a stage set. The player sees where their own components
  should go, which is the question they actually have.

A static guidebook (Patchouli or similar) was rejected for the same reason the guide exists at all: pictures
and prose are exactly what explains dimming and diminishing returns badly.

**Reference guide added 2026-09-24.** The separate Cellar request settled a craftable guidebook and an altar Guide
tab covering the mod's blocks, items, recipes and rituals, with a searchable catalogue of all registered vanilla
and Aetherial enchantments. Both entry points use the same translated chapters. This is a reference for rules and
ingredients; the in-world hologram above remains the intended way to teach room placement and dimming by sight.

The in-world hologram launches when the player **sneak-uses the altar while holding the guidebook**. That gesture
launches the hologram only; it is not also assigned to toggle or advance it. The reference guide and the hologram
share the guide's translated content, while how a player advances or dismisses an active hologram remains open.

**Architectural consequence.** The structure renderer is now load-bearing for three separate features —
diagnostics (tethers), the guide (holograms), and the ritual visuals (beams travelling to components). It
should be designed once, properly, as a first-class part of the mod rather than grown three times.

Use **one altar-anchored client rendering system** for all three. Its inputs are immutable, render-only snapshots:
an altar origin and component anchors/roles with survey state for diagnostics; guide-step data with ghost-block
anchors and captions for the hologram; and the active ritual's synced phase and server start tick with its
component targets for beams. Each consumer produces transient primitives — tethers and pulses, ghost blocks and
captions, or beams — that go through the same geometry and submission path. A mode may choose its own color,
opacity, animation style and depth behavior without duplicating geometry or draw submission.

The source owns each visual's lifetime: diagnostic and guide sessions are client-side; active ritual timing and
progress are owned by the server and synchronized for display. The client interpolates ritual visuals from that
state, and never advances a ritual or decides its outcome. The shared renderer builds and discards draw data as
the source state changes; it does not scan the world, mutate blocks, or drive gameplay. This is a renderer shared
by three consumers, not a scripted Ponder scene engine.

---

## 14. The component roster

Seven physical block types including the altar: five operation-component types and the conditional Magician's
Desk. The free ambience role comes from a tag rather than a bespoke block.

### Core

| Block | Role |
| --- | --- |
| **Aetherial Altar** | the room-wide search, ritual and work surface. Everything is measured from it, and it holds the worked item, floating above it during a ritual |

### Operation components — each unlocks a capability

| Block | Unlocks | Scales with count | Ritual role |
| --- | --- | --- | --- |
| **Unbinding Stone** | extraction | how many enchantments come off per ritual | the item's glyphs unravel and stream away to the altar |
| **Pedestal** | inscription — holds one reagent stack for a chosen glyph | one distinct reagent stack per pedestal | holds the offering; light travels pedestal → altar |
| **Aetherial Shelf** | the library; a local inventory when connected to an altar | **16 physical book slots each — linear, see below** | pages turn, glyphs lift off and fly to the altar |
| **Brazier** | over-cap injection **and integrity refill** | **how far past the cap you can reach**, and refill rate and essence efficiency | flares on backlash risk, the fire worsening the deeper you push; pours liquid light onto the item when refilling |
| **Warding Obelisk** | curse purging | purge odds, and **cuts the permanent-lock chance** | forms a cage of light around the altar during a purge |

**Extraction and inscription are separate blocks.** The Unbinding Stone takes an enchantment *off*; Pedestals
offer reagents to create a selected enchantment *on* the item or book in the altar. A stored library copy can
still be transferred without fresh reagents. Section 16 specifies the completed application flow.

### Conditional component — the Magician's Desk

| Block | Qualification | Contribution |
| --- | --- | --- |
| **Magician's Desk** | Inside the altar radius and linked as the job site of a living, employed Magician | Makes the Magician available to rituals assigned to require him; the per-ritual mapping remains open |

**Integrity refill rides on the Brazier** rather than having a block of its own. A drafted Essence Font was cut:
refilling is upkeep, and gating upkeep behind a block a player might not have built risks stranding them with a
nearly unusable item and no way to fix it. The Brazier avoids that in the normal case by construction — anyone
holding an over-capped item necessarily built Braziers to make it, so the block is already there. It is also
thematically tight: the thing that lets you go deeper is the thing that maintains what you made.

That guarantee is only airtight because **everything that can drain integrity also requires a Brazier** — see
the end of this section.

### The two ideas the roster is built around

**Brazier count gates over-cap depth.** Sharpness VIII is not unlocked by a recipe — it is unlocked by a
visibly bigger, hotter room. **The room is the progression**, which is what makes the whole free-placement
design pay for itself. A player's power is legible from the doorway.

**This is now built**, as `UpgradeVerdict.NEEDS_MORE_BRAZIERS`. The reach is `RoomSurvey.steps(BRAZIER)` — the
power curve already in `StructureCurve`, so at the provisional exponent one Brazier reaches one level past the
cap, four reach two and nine reach three. **It is a second, separate rule from the Brazier presence gate below,
not a stronger form of it**, and the two disagree exactly where it matters: a Brazier walled in on every side is
still *present*, so it still satisfies "anything that can backlash needs a Brazier" — it is somewhere to refill
integrity — while contributing too little to the curve to reach even one level. That player owns the Brazier
they would otherwise be told to build, so they are told about their walls instead. Presence is asked first,
because a room with none at all should hear the simpler sentence. **Measured against the level being created**,
like the presence rule, since this operation is what makes an at-cap enchantment deeper.

The altar's panel carries it too: a Brazier row gains a line reading **`over-cap reach +N`**, because the curve
diminishes and no player is going to derive "four reach two" from a tally. A walled-in Brazier reading `+0`
beside a count of `1` is the whole obstruction lesson in one line.

**Warding Obelisk count cuts the permanent-curse-lock chance.** The harshest mechanic in the mod (section 6)
becomes answerable by investment rather than by luck. A player who fears it can build against it.

### Storage capacity is linear — the one exception to diminishing returns

**Each Aetherial Shelf has sixteen physical book slots.** Want more capacity, place more shelves.

**Literally holds them** — the shelf's block entity owns the slots, and it is the only operation component with
a block entity (settled 2026-09-21; section 4 has the whole of it). So capacity is not a formula the altar
applies to a saved tally: it is the number of physical slots in the connected shelves, which is also why
breaking the altar costs a player nothing.

This deliberately breaks the global diminishing-returns rule from section 2, and the distinction is the point:

- **Power diminishes** — the tenth Brazier should be worth less than the second, or rooms become an arms race.
- **Storage is linear** — each shelf contributes sixteen physical slots, so a player can count shelves and know
  their capacity, exactly as they can with chests. Diminishing storage would be incomprehensible and would make a
  large library feel broken.

It also gives the best-looking outcome: a big library genuinely *is* a wall of shelves, rather than three
shelves quietly doing all the work.

**And shelves are never dimmed.** Obstruction has no effect on capacity at all: a shelf walled in on every side
holds exactly as many books as one standing in the open. A shelf always stores the same amount, which is the
whole reason a player can count them — a library that shrank because a torch was placed near it would be the
incomprehensible storage this section rules out, and "your library got smaller and some books are now
inaccessible" has no reading anybody would accept. Section 2's dimming rule is about what a component
contributes to power, and storage is not that kind of quantity; the blanket wording there has been corrected
rather than excepted.

⚠ **This means the aggregation code has two curve types, not one.** Whatever computes structure contribution
must treat capacity and power differently — worth knowing before it is written, not after. Capacity is
**counted, not weighed**: the obstruction weights never enter it.

### The Magician's Desk is a conditional component, not a standalone one

The Desk by itself contributes **nothing**. It supplies the room's Magician component only while it is the job
site of a living, employed Magician. The linked Desk must be inside the altar radius; his bed may be elsewhere,
and his momentary physical position does not determine whether the room gets the contribution. Death,
zombification, profession loss, or loss of the job-site link removes it. This gives the player a reason to house a
villager as part of the enchanting room without making furniture alone unlock a capability. Only rituals later
assigned to require a Magician use this component; that mapping remains open. Whether losing the contribution
should warn the player is also open.

### The free tier is a tag, not a block

Cheap decorative components are handled by an **item/block tag** rather than a bespoke block: **amethyst block,
budding amethyst and amethyst clusters**, plus vanilla candles and lanterns. Each contributes a little.

Amethyst earns this on flavour — it is already the game's own magical-looking mineral, it is renewable through
budding amethyst, and geodes become a reason to go and look for something.

**What it contributes is the process, not the power.** Every operation component above grants a capability and
scales it; the cheap tier grants none. What it does instead is make the rituals you can already perform go
better — **faster, cheaper, and with whatever quirks refine the process** — so a beautiful room is rewarded
without ever becoming a requirement, and a player who has not decorated is slower rather than blocked.

That separation is load-bearing rather than tidy: **a hall of candles must never stand in for a Brazier.** If
ambience fed the same pool as the operation components, the progression this section is built on — build the
thing that does the job — would be buyable with decoration. It is on the same diminishing curve as power and is
dimmed the same way, for the same reasons; only what it feeds is different.

The tag ships as `aetherial:components/ambience`: the amethyst block, budding amethyst and every cluster stage
including the three buds, plus vanilla's own `#minecraft:candles` and `#minecraft:lanterns` so every dyed candle
is covered without listing them. What each member is *worth* is still question 15.

Two things this buys for free:

- **Big rooms become affordable.** Filling a hall no longer means placing expensive functional blocks nobody
  needs. That was the original reason a cheap tier existed at all.
- **Decoration a player already placed starts counting.** Nothing is wasted, and no new block has to be
  learned.

A custom candle/sconce block was drafted and then dropped: amethyst does the same job, is already in the game,
and is better themed.

### Anything that can backlash needs a Brazier to create or apply

**Integrity refill is gated behind the Brazier, and so is everything that drains integrity.** That symmetry is
a rule, not a coincidence, and it is what makes the gating safe.

The obvious case is over-cap injection, which requires a Brazier already. The case that needed stating is the
other one: whether one of this mod's own enchantments backlashes at normal levels is **declared per
enchantment** (section 9), so some are dangerous at level I with no over-cap involved.

**Those enchantments also require a Brazier to create or apply.** Without that rule a player could pick up a
base-level backlashing enchantment — from a Pedestal, from loot, from the magician — while owning no Brazier,
and end up with a draining integrity bar and no way to refill it.

With it, "anyone holding an item that drains integrity has a Brazier" is **true by construction**, which is the
only kind of guarantee worth relying on. It also reads correctly in fiction: you need the fire to bind
something that can turn on you.

The side effect, accepted: base-level dangerous enchantments become mid-game rather than early, because the
Brazier is.

### Loot is a deliberate exception, and it is the mod's teaser

The Brazier rule governs what a player **makes**. **Looted and traded gear is exempt** — it can carry
base-level backlashing enchantments, and a player who has never built anything can find one.

That item will run its integrity down and become hardly usable. **This is the intended outcome, not the gap the
rule was written to close.** It is the best onboarding the mod has:

- The player finds something strong and strange, with a colour and a second bar they have never seen.
- It is excellent for a while.
- It fades, and the tooltip tells them exactly why and what would fix it.
- They now know what the altar is *for*, before they ever build one — which is the problem
  operation-gating created in the first place (section 2).

Two properties keep this generous rather than cruel, and both are requirements:

- **Nothing is destroyed.** The item goes hardly usable, never broken (section 8). Every point of integrity is
  recoverable the moment the player builds a Brazier, so the prize is deferred, not lost.
- **It must be legible while it happens.** A bar visibly draining, a tooltip naming the cause, and a guide
  entry that explains it. An item that silently gets worse reads as a bug, and players uninstall over that.

---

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

---

## Still open

Nothing below has been decided unless it says so. Do not pick an answer silently; a struck-through
line carries the decision and the question it left behind.

**The magician**

1. ~~His workstation block and its basic room qualification.~~ **Decided:** it is the Magician's Desk, which
   contributes only while it is linked as the job site of a living, employed Magician and is inside the altar
   radius. His bed may be elsewhere, and momentary physical proximity is not the criterion. The Desk's cost is
   closer to expensive than cheap, but at the midgame supporting-tool level, not late-game or endgame. Exact
   ingredients remain open.
2. Which individual rituals require a living, employed Magician, and whether his ritual service is *better* than
   the player's own altar or merely *available earlier* — see the warning above.
3. Trade tiers: what unlocks at which profession level, and the prices that stop enchantment-selling becoming
   an emerald faucet.
4. ~~Whether the XP-craft tome source survives now that a trader exists.~~ **Decided:** it does, and all three
   Tome tiers are obtainable through each of section 10's three routes. Exact Tome item names, structure loot
   tables, crystal refinement recipes and yields, and the altar ritual's materials and XP costs remain open. A
   Magician trade may supplement the routes; its exact availability and terms remain open under item 3.
5. Whether trading him is the *only* early essence source, or one of several. **Decided: one of several.**
   Three are named — mob kills, his trades, and a ritual converting experience to essence — and **mob kills are
   built**, because they were the only one not waiting on an unbuilt subsystem. Open underneath it: the rate,
   provisional at a quarter-point of essence per point of experience and living only in `EssenceGain`; whether
   essence should *arrive* visibly, as a collectable orb rather than silently into the bank, which section 10
   already accepts as a known cost of an invisible resource; and what his trades and the ritual add on top.

**Rituals and operations**

6. ~~What resisting costs a curse removal — whether it consumes integrity~~ **— it does not, and the
   integrity invariant settles it rather than a decision being taken: a plain cursed item has no pool at all,
   so a ritual priced in integrity could not be performed on the items it exists for.** The **failure odds**
   are still open, provisional in `CurseRemoval` and at no call site.
7. ~~The permanent-curse-lock chance, as a number, and the config key that disables it.~~ **Both settled
   2026-09-22.** The chance is **a tenth of a per cent** all-in at one Warding Obelisk — the user's own number,
   cut from the 2% it shipped at for a day, because a permanent loss that size on a routine operation is one
   players route around by never purging. The keys are **`permanent_curse_lock`** (default true; the disable
   this section requires) and **`curse_lock_chance`** (the rate), and they are two keys because *should this
   exist* and *how rare* are two questions. `CurseRemoval.BASE_LOCK` is the conditional default the second one
   overrides; `lockChance()` is the all-in figure the GUI states.
8. Whether ordinary (non-over-cap) extraction can fail, or only the over-cap and curse rituals. *(The
   over-cap half is now **built and does fail** — see section 5 — so what is left open is narrower than it was:
   whether the ordinary operation should join it. The shape is there to be reused if so; `RitualRisk` is one
   curve serving both fallible rituals on purpose, so that a player who has learned what the odds look like on
   one does not have to learn a second shape.)*
9. Whether this mod's own enchantments have over-cap levels of their own, on top of their base range. (Their
   *source* is settled: declared per enchantment — section 9, and it turned out to need no new mechanism at
   all, since `#minecraft:in_enchanting_table` already is that field. The four backlash-native powers ship
   **no ceiling entry**, which already means "not extendable" — shipping nothing is how this question is left
   open rather than silently answered.)

   **Answered for Grounding, and only for Grounding: yes, a ceiling of 4.** It is the first of ours to get
   one. The reason is specific rather than a precedent — the stabiliser's own arithmetic terminates at the
   fourth level, so a ceiling there is what makes the level the curve already pointed at *reachable*, and
   `BacklashChanceTest` asserts the ceiling and `cancelsAt()` cannot drift apart. It is deliberately the
   mod's own verb applied to itself: **you borrow power past the cap to buy your way out of what borrowing
   costs**, and the price is the ritual plus a slot. The other four remain unanswered, and this does not
   argue they should be extendable — none of them has an arithmetic terminus to point at.

**The structure**

10. The radius, as a number. *(Provisional at **8**, in `AltarScan.RADIUS` and nowhere else. Measured as a
    **cube rather than a sphere**: a cube is the shape a player builds a room in, and a sphere would make the
    corners of a square room mysteriously not count. The cost of the scan grows with its cube, which is the
    practical argument against generosity — 4,913 positions at 8, 35,937 at 16.)*
11. The diminishing-returns curve, and the dimming factor for an obstructed component. *(The dimming factor is
    provisional in `Obstruction.DIM_PER_WALL`: **each wall halves** what a component contributes, floored by
    `StructureCurve.MIN_WEIGHT` so a walled-in component still counts for a tenth. Geometric rather than
    subtractive so the floor is approached and never crossed by the arithmetic itself.)*
12. ~~What actually counts as obstruction — any non-air block, any full cube, or something narrower.~~
    **Decided: a full solid cube, and nothing else.** So a carpet, a torch, a chandelier, a fence, a chain, a
    slab, a stair and a pane of glass are all **free**, and only a real wall dims anything. This is the answer
    that matches what free placement is for: a rule that taxed decoration would fight the detailed building
    the design exists to encourage, which is the same reason vanilla's bookshelf line-of-sight check was
    rejected. The test is `isCollisionShapeFullBlock` rather than `isSolidRender`, so it asks what a wall *is*
    rather than how it draws — a full cube of tinted glass is a wall.
13. Books per Aetherial Shelf, as a number.
14. ~~What events remove a housed Magician's room contribution.~~ **Decided:** death, zombification, loss of
    profession, or loss of the Desk's job-site link removes it. Whether the player should receive a warning when
    the contribution is lost remains open.
15. ~~The exact contents of the cheap-tier tag~~ **— shipped as `aetherial:components/ambience`: amethyst
    block, budding amethyst, the cluster and its three bud stages, plus `#minecraft:candles` and
    `#minecraft:lanterns`.** What each member is **worth** is still open, and so is whether the three
    contributions ambience makes — speed, cost, quirks — are one number or three. *(One of the three now has a
    consumer: **ambience buys better odds on a fallible ritual**, in `RitualRisk.AMBIENCE_RELIEF_PER_STEP` and
    provisional. That is section 14's own word "better" rather than a new job, and it was the one of the three
    buildable without section 3's ritual staging. It reads the role's **whole steps**, so it sits on the same
    curve as a Brazier's reach and an Unbinding Stone's batch — a player who has learned that four of something
    is worth two steps has learned it for every role at once.)*
16. ~~The name of the passive integrity-repair enchantment~~ **— it is Renewal** (2026-09-21), and it is
    built. **How fast it repairs is still open**, and so is what a point costs: both are provisional in
    `RenewalRepair` and at no call site, at one point per level every hundred ticks for one essence each. The
    cost half is really still-open 22's third part — *essence cost per point refilled* — and `RenewalRepair`
    is deliberately the file the altar's refill should take that number **from** rather than form a second
    opinion about. A repair the altar and Renewal priced differently would be an arbitrage a player finds
    before we do.
17. How much integrity a looted dangerous item carries — it sets how long the teaser window lasts before the
    item fades, which is the first impression the mod makes on most players.

**The guide**

18. ~~How the guide is opened~~ — the reference opens from a craftable guidebook and the altar's Guide tab; the
    in-world hologram launches when the player sneak-uses the altar while holding the guidebook (2026-09-24).
    That gesture launches only; it is not also a toggle or advance control.
19. Whether a hologram can teach obstruction dimming at all, or whether that one rule needs the GUI panel to
    carry it. The active hologram's step-advance and dismissal controls are also open.

**Numbers**

20. The per-enchantment ceilings. *(All thirteen now ship as datapack entries — see the table in section 7.
    Protection's 6 and Thorns' 5 are settled by the game's own limits rather than by taste — `MAX_ARMOR` and
    the chance saturation respectively, and neither needs mod-side scaling to reach its number. The rest are
    open to tuning once they have been played.)*
21. The backlash chance curve — what chance at one level past cap, and how it scales. *(The **shape** is now
    built and the numbers are provisional, all of them in `BacklashChance` and at no call site: a floor term
    plus a linear slope in depth, capped below certainty. Linear was chosen over compounding — `1 - (1 - p)^d`
    is the more natural probability but approaches certainty asymptotically and never reaches a number a player
    can be told. The floor term is not a tuning choice: section 9's backlash-native enchantments sit at depth
    zero, so a curve that was purely a multiple of depth would make declaring them dangerous mean nothing.)*
22. ~~Pool size, drain per backlash, and essence per point refilled.~~ **Pool size is decided: it scales with
    how much was borrowed.** Each enchantment on the item that can backlash contributes a floor, and each level
    past its own vanilla cap contributes more on top, summed over the item. The flat reading was weighed and
    lost because it *punishes depth twice* — a deeper item already backlashes more often, so an equal budget
    would make the deepest levels run dry fastest while also costing the most to reach. Keying it to the item's
    own durability lost hardest: §8 chose a second pool precisely so Mending could not make the system free.
    **The floor term is load-bearing rather than tidy** — §9's base-timed enchantments sit at depth zero, and a
    purely depth-scaled size would give them a pool of nothing, which is an item born into the depleted state.
    The values live in `PoolSize` and are provisional; **drain per backlash and essence per point are still
    open**, in `BacklashChance` and at the altar's refill respectively.

23. ~~What "hardly usable" means mechanically at zero integrity — attack cooldown, mining speed, something
    else.~~ **Decided: every use has a high chance to fizzle — backlash turned permanent.** No new penalty
    mechanic; the zero state is a branch in the backlash chance function, which is why it cannot be built
    before backlash is. See section 8. **The branch is now built**, so the zero state exists. Still open
    underneath it: *how* high that chance is, and whether it is flat or still scales with how far past the cap
    the item sits — it belongs with the curve in 21. **Until that is answered the branch takes the greater of
    the two**, which is the reading that cannot be wrong in the direction that matters: a deeply borrowed item
    at zero is never safer than a shallow one at zero. A "flat" answer makes it a plain return of the constant;
    a "scales" answer leaves it as it is. Either is a one-line edit to `BacklashChance`.
24. ~~The aetherial colour, as concrete values, for both tooltip halves.~~ **Decided, after looking at it in a
    client: `#B27BFF` aetherial violet and `#D44A4A` danger red, with the numeral ramping between them and
    saturating three levels past the cap.** The values live in `AeColours` and nowhere else, because they land
    on the tooltip and on the integrity bar and a second copy is how those two end up disagreeing. Saturating
    rather than normalising each enchantment against its own ceiling is part of the decision: it keeps the same
    numeral meaning the same danger on two different items, at the price of Unbreaking's depths 4–7 all reading
    alike.
25. ~~Whether the stabiliser reduces backlash *chance*, *severity*, or *integrity drain*.~~ **Decided:
    chance.** Fewer firings, each costing what one costs now, which keeps the whole of the stabiliser as one
    term in `BacklashChance` rather than a second set of numbers arguing with section 7's table or with the
    pool. It is **multiplicative and cannot reach immunity**, and it **reaches the zero state at a weaker
    rate** than it reaches the curve — the pool has to stay the thing that matters. Built as
    `aetherial:grounding`; the two rates are provisional and live with the rest of them in `BacklashChance`.

**Over-cap levels and the altar's reach** *(26 and 29 are decided; they are kept here with their
answers because each leaves a smaller question behind)*

26. ~~What Unbreaking X does that vanilla's curve does not.~~ **Decided: reaching X writes vanilla's own
    `Unbreakable` data component.** Vanilla's curve only reaches ~91% on a tool and ~36% on a piece of armour at
    X, so the name had to be made true rather than approached. Using vanilla's component rather than a mod-side
    100% skip means the item reads as unbreakable to every other mod and to the tooltip without being taught to.
    **The two questions underneath it are now decided too, and they are a pair: reaching X repairs the item to
    full**, so unbreakable and pristine arrive together rather than freezing a half-worn bar that can never move
    again, **and extraction gives the damage back** — the item returns exactly as worn as it was when it was
    sealed. Together they make the seal a loan rather than a gift: the wear is held, not forgiven, and the only
    way to keep the repair is to keep the level. The stored figure lives in an `aetherial:sealed_damage`
    component whose *presence is the mod's signature* on the vanilla one, so an item that was already
    unbreakable for some other reason is never sealed and never stripped.
27. ~~Whether upgrading Unbreaking strips Mending at every step or only on reaching X, and what "place it into
    the library if possible" falls back to when there is no library, no room, or no altar in reach.~~ **Decided
    2026-09-24, every branch the user's:** **only at the seal** — the step that takes Unbreaking to its declared
    ceiling and writes `unbreakable` — and never at the steps before it, where the item still wears and Mending
    still earns its place. **With room on the shelves and a blank book in Book Storage, Mending is filed** the
    moment the seal is written, and the book is spent — a shelf holds real books. **Otherwise it stays on the
    sealed item, inactive** — owed, not lost — and it is inactive by construction rather than by a rule: vanilla's
    Mending repairs only a damaged item, and an unbreakable one never is. **Owed Mending comes off later for free**
    — no essence, no experience — from a zero-cost row in the Extraction tab, into a shelf; **it needs an Unbinding
    Stone and spends a blank book**, as any extraction does (the user's correction, 2026-09-24, to a first version
    that asked for neither). "No altar in reach" cannot happen: the seal is only ever written by an altar's
    inscription.
    An item unbreakable for some other reason is never sealed and so keeps its Mending. `AeSealStrip` is the one
    home for all of it; "owed" is derived from the seal's marker, never stored.
28. ~~The threshold past which the altar demands different reagents.~~ **Decided:** every registered glyph
    follows one escalating rarity-and-level recipe: lapis, then amethyst, then diamond. A level past vanilla's
    cap also consumes the Tome tier assigned to its progress toward the declared ceiling; see sections 10 and
    16 for the rule and route. Exact costs, inscription and Tome recipes, and survival recipes for the altar and
    component blocks remain open.
29. ~~How wide the altar's permission to ignore `supported_items` goes.~~ **Decided: a curated list**, declared
    as datapack entries beside the ceilings, and the first fourteen pairings are written — see section 7. There
    is no automatic predicate to use instead: `slots` gates only the worn-item effects, so the game honours most
    pairings somewhere and "does this do its job in the way the item is used" stays a judgement. Open
    underneath it: what else earns a place, and whether any pairing should cost more than a legal one.
30. ~~Which structure component grants the combine-exclusives capability.~~ **Decided:** a convergence of
    four Pedestals grants the curated coexistence pairs from section 7.
31. ~~Whether a combined pair costs more than an ordinary application.~~ **Decided:** the convergence room
    requirement is the extra gate; its price is otherwise the ordinary inscription price.

---

## 16. Inscription: choose the glyph, build the rite

**Inscription** is the altar's application ritual. Put one item or an ordinary book in the altar, open the
Inscription tab, search the full registered enchantment catalogue, and choose the exact resulting level. The
level shown is the level received; there is no random downgrade or undisclosed roll. An ordinary book becomes
an enchanted book. Existing compatible enchantments remain on the item. The altar checks item support,
curated widened placements, coexistence, the enchantment's data-defined ceiling, and room gates before
taking anything.

**Every registered enchantment has a craft route, including curses, treasure enchantments and glyphs from
other datapacks.** No enchantment needs a bespoke recipe or a lucky table roll. A common recipe generates
each glyph from lapis; rarity and requested level add amethyst and diamond. Rarity comes from the
enchantment's registered weight and anvil cost, so new enchantments receive a price without a hard-coded
list. One pedestal holds each distinct reagent stack. The altar consumes only the required counts, leaving
surplus visible. Empty-hand use takes an offering back; breaking a pedestal drops it.

**Ritual storage** is an optional reagent cache within the altar's room. One block holds one stack each of
lapis, amethyst shards, diamonds and Aetherial Tomes. Right-click with a reagent to deposit it; the four
visible stacks occupy the four quadrants of the lid, and an empty-hand click on a quadrant takes its
unreserved stack back. Breaking the block drops everything it holds. On the Inscription tab, **Prepare
Offerings** fills only the missing counts for the selected craft. The altar first checks the complete recipe,
stock and free pedestal space, then closes the screen so the player can watch the stacks rise from storage and
fly on trails of magical light to their pedestals. The recipe is still committed separately; preparation spends
no essence or experience. Stock stays in storage until each flight lands. If its destination disappears or
changes mid-flight, that stock remains in storage for another attempt.

The player can instead choose **From shelf** to transfer an exact stored library copy. That route spends the
copy, essence and experience, but no fresh reagents. It cannot move a library copy above vanilla's maximum;
the over-cap step is always a craft rite. The server rechecks the actual pedestal stacks, library and wallet
on commit, and a refusal takes nothing.

The current provisional price model uses the sum of squares of every level added. Directly inscribing level V
therefore costs the same base currency as raising I through V one level at a time, so splitting an upgrade
cannot avoid the expensive steps. The reagent counts also credit the tier already on the item: upgrading III
to IV asks only for the difference between those tiers, while creating IV on a blank item asks for the whole
recipe. Each sum is multiplied by the enchantment's rarity band, then by 3 essence points and 4 experience
points respectively; these exact figures remain open to balance tuning. A level past vanilla's maximum
currently has a provisional four-times ordinary-step price, consumes the Tome tier assigned by section 10's
progress formula, requires enough Brazier reach, and advances exactly one level. Its multiplier is also open
to tuning. Tomes come from the structure-loot, Tome-crystal refinement, and XP-based altar-ritual routes in
section 10; no shaped crafting-table recipe is specified. The altar, its five operation blocks, and the
Magician's Desk have survival recipes. The Desk's recipe is deliberately costly for a midgame supporting tool,
closer to expensive than cheap but short of late-game or endgame; final ingredients remain open.

Four Pedestals form a **convergence** for the curated exclusive combinations in section 7. Reagent slots use
the actual pedestal count; the diminishing power curve does not turn four distinct offerings into a demand
for sixteen pedestals. Hazardous glyphs require a Brazier as before. Ingredients, level, price and the
current refusal appear together in the altar's dark arcane screen before commit. The three modes sit on a
vertical icon rail outside the frame. The worked item remains in the altar when the screen closes, floats
above it in the world, and drops if the altar is broken. Search keeps keyboard focus, including the inventory
key, until the player presses Escape or chooses another control. Each altar remembers its last page and the
chosen inscription glyph, level and source, so reopening it returns to the same working view.

With JEI present, the altar is centred in the space before its right-hand item list so the tab rail stays clear.
The 340×264 panel puts the armour column, live player model and offhand together to the left of the main
inventory grid, all over the ordinary stone background. The hotbar sits two pixels below the grid and has a
twenty-pixel lower panel margin. The full panel and tab rail need at least a 480×270 GUI area. Page text and
controls sit ten pixels inside the altar chamber's sides, the item well is inset from its top and right edges,
and each page uses the chamber's lower space for its final line. Extraction selection uses
one row highlight and a rhombus-shaped checkbox with a tick. Dynamic labels are shortened with an ellipsis
before they can collide with a figure or panel edge. Inscription shows every enchantment for browsing when its item well
is empty; with an item present, it shows only enchantments supported by that item or explicitly widened onto
it. The Room page sits at the bottom of the rail, and the
decorative divider is a single enlarged rune rather than a dotted track across the work area.

---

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

