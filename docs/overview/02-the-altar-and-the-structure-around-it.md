[← Overview](../OVERVIEW.md)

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
- **The altar's screen is tabbed**, with Room, Book Storage, Extraction, Repair, Inscription, Enchanting and Guide pages. That follows from the same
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
