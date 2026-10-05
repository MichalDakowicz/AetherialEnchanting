[← Overview](../OVERVIEW.md)

## 10. Economy

**Creative altar exemption** (2026-10-03): every altar action waives currency and material costs when
the acting player has infinite materials. This includes blank carriers, artifacts and elytra, and
retains shelf carriers used for inscription. Survival prices and explicit storage transfers keep
their existing behavior. [Implementation and verification](../CREATIVE-ALTAR.md).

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

## The grindstone pays more (2026-09-30)

Vanilla's grindstone returns a fraction of what a piece cost to enchant, which makes it a way to clear a slot and
nothing more. It now pays **2.5×** vanilla's amount for ordinary enchantments, and **more again** for the two kinds
this mod is about: every level past an enchantment's vanilla cap, and the whole of an enchantment this mod added.

The higher rate is applied **by piece, not by level**. A Sharpness VII pays its first five levels' cost at the
ordinary rate and only the two borrowed levels' cost at the higher one, so there is no cliff at the cap where VI
suddenly pays several times what V does. Curses still pay nothing — vanilla leaves them on the item and section 6
owns taking them off — and a bonded Phantom Mantle chestplate is still refused outright.

The multipliers are provisional and live only in `GrindstoneXp`. The ordinary 2.5 was given; the higher one was
asked for as "even more" with no figure and is a placeholder (4.0). See still-open 32 for the loop this creates.
