[← Overview](../OVERVIEW.md)

## 3. Rituals: the GUI decides, the world performs

[Ritual identities and magical spectacle](../ritual-design/README.md) contains the visual catalogue for
distinct operation sequences, material behavior and artifact/power motifs. Its
[particle implementation](../ritual-design/PARTICLE-IMPLEMENTATION.md) adds eight task scenes and
[distinct identities for all 102 shipped enchantments](../ritual-design/ENCHANTMENT-EFFECTS.md)
to existing staged operations. Proposed recipes and additional staged routes remain candidates; the
transaction rules below still govern the implementation.

**The GUI is for the decision. The world is for the drama.** The player opens the altar, chooses what to
extract or inject, and commits — then **the GUI closes and the ritual runs in the world over several seconds**:
the item floating and turning, light travelling between pedestals, the enchantment visibly leaving one object
and entering another.

**Creative altar actions are free** (2026-10-03): essence, XP, materials, artifacts, elytra and blank
carriers are waived. Item/room restrictions, normal ritual timing and outcome rules still apply.
Creative shelf inscription keeps its stored carrier; item and wing repair fully restore the chosen
pool without material stock. See [Creative behavior and verification](../CREATIVE-ALTAR.md).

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

Checkpoints are every ten ticks and on the exact selected deadline, even when it is between checkpoints.
`RitualTiming` freezes the chosen enchantment's profile: 1.2s of Standard work, 3.6s of Aetherial work,
5s above the ordinary maximum, and 8s for the six reviewed core powers. Mixed selections choose their
longest profile; unrelated enchantments on the item do not extend it. Repair keeps 3s of work.
**Ambience does not shorten them yet** —
"faster" is one of its three jobs in section 14, but whether those are one number or three is still-open 15.
In the world: the item rises 1.05 blocks above its idle pose and spins through distinct particle scenes.
After the server resolves success, energy visibly enters the item, seals, then
the item eases down with a fading wake. The full work/infusion/return sequence lasts 2.6s for Standard,
6.4s for Aetherial, 8.3s for over-level work and 12s for core powers. Failed or interrupted work dissipates and lowers
without a successful infusion; a lock retains souls and the elder guardian's curse. The worked item and
particles share one pose clock, including for late viewers. Purple component-to-altar paths remain removed.
The [finale implementation](../ritual-design/PARTICLE-FINALE.md) and [tier timing](../ritual-design/TIER-TIMING.md)
share the server's selected clock: the original total price is paid across its work, results and menu
access resolve at its deadline, and the remaining tail is presentation only.

**Repair is a separate altar page.** It accepts any damaged item, plus the distinct wing wear on a Phantom
Mantle chestplate. The player selects the item or wing pool, puts ordinary repair materials on nearby pedestals
(phantom membranes for wings), and sees the exact amount restored, materials spent and essence price before
committing. An item without a vanilla repair ingredient can use matching sacrificial items. One material repairs
up to one quarter of maximum durability; a sacrificial item contributes its remaining durability plus vanilla's
12% bonus. The altar uses available materials up to full repair, so a partial supply gives a partial repair.
Essence costs one point per 32 durability restored, rounded up, with no XP. This rate is provisional and intended
to make the altar cheaper than an anvil in experience terms. Essence is paid across the ritual; materials are
revalidated at checkpoints and consumed with the completed repair. The item keeps its other components, including
enchantments and the Phantom Mantle bond.
