[← Overview](../OVERVIEW.md)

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
