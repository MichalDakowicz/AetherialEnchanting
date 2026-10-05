# Implementation notes

> Detailed implementation notes moved out of CLAUDE.md on 2026-09-25. This is a status snapshot and rationale log; confirm current behavior in source and current design intent in OVERVIEW.md.

## What is in the repo right now

The 2026-10-03 [particle ritual replacement](ritual-design/PARTICLE-IMPLEMENTATION.md) supersedes older
in-world tether and ritual visual descriptions below. GeckoLib traces are removed; rituals use native
particles with eight task scenes and eight power signatures. Automatic purple component tethers are
removed completely. Earlier tether sections remain historical; GUI room diagnostics remain current.
The [infusion follow-up](ritual-design/PARTICLE-FINALE.md) adds a higher item pose, inward energy,
sealing and a slow return, with actual server outcomes and unchanged transaction timing.
The subsequent [tier timing](ritual-design/TIER-TIMING.md) supersedes uniform operation durations:
Standard sequences are 2.6s, Aetherial 6.4s, over-level 8.3s and the six core powers 12s. Selected profiles
drive payment/work deadlines and the full finale; total prices, risks and custody remain unchanged.
The [Creative altar follow-up](CREATIVE-ALTAR.md) waives all altar currency/material charges in Creative,
including carriers, artifacts and elytra. Normal timing and room/item restrictions remain; Survival
prices are unchanged. It also fixes vanilla-style offers deducting levels despite Creative preflight.

The 2026-10-02 [reviewed implementation](enchantment-review/IMPLEMENTATION.md) supersedes the older power,
carrier and classification descriptions below. It adds effect-based categories, five Rune carriers and a
Rune Inscriber, artifact acquisition/crafting/gates, and the reviewed Stasis, Aim Assist, Soulbound, Ricochet,
Airborn and Vision behavior. Earlier sections remain as implementation history; use the
[current reference](enchantment-review/README.md) for current gameplay.

The base mod layer, plus the over-cap level plumbing — the mechanism by which a level past the vanilla cap
exists at all, the altar's two permissions to ignore vanilla's own gates, and the data for all three — the
**ceiling values** for thirteen enchantments, **fifteen widenings** in four families, and **five pardons** from
`exclusive_set`. The table and the
reasoning behind each number are in §7 of the spec. Two are shaped by the game's own limits rather than by
taste: **Protection 6** (V already saturates a full four-piece set at `MAX_ARMOR`, so VI is for the three-piece
and mixed sets) and **Thorns 5** (below where its chance saturates). Neither needs the mod-side scaling §37
seemed to force. **Unbreaking 10 does**, and that is now **built**: vanilla's curve reaches only ~91% on a tool
and ~36% on armour at X, so reaching the _declared ceiling_ writes vanilla's own `unbreakable` component
(`docs/API-NOTES-26.2.md`, _the unbreakable component is a `Unit`_ — not the 1.21 record), repairs the item to full, and remembers
the damage in `aetherial:sealed_damage` so extraction can take the unbreakability back and hand the wear over
with it. **The seal is a loan, not a gift.** The marker component's _presence is the mod's signature_: an item
already unbreakable for some other reason is never sealed and so can never be stripped. Keyed on the declared
ceiling rather than the literal ten, and on Unbreaking alone — Sharpness VII must not make a sword unbreakable.

Also **the integrity pool**, as its own data component and its own arithmetic — the thing backlash will spend.
The component and the rules over it are built; **the numbers are not, and neither is the zero state**. Pool
size, drain per backlash and essence per point refilled are still-open 22, and `AeIntegrity.ensurePool` takes
the size from its caller rather than picking one. **Zero integrity is settled** (still-open 23): it is backlash
turned permanent — a high chance to fizzle on every use, which is a branch in the backlash chance function and
not a penalty of its own. **That branch now exists**, so the zero state is built and reads `isDepleted`
alongside the tooltip colour.

Also **the backlash roll**, §8's three consequences split by which layer can own them. `BacklashChance` is the
curve, game-free and unit-tested: a **floor term plus a slope term**, because §9's backlash-native enchantments
are dangerous at depth zero and a curve that was purely a multiple of depth would give them a chance of exactly
nothing. `MAX_CHANCE` is the **one constant here that is not a tuning number** — §8 requires that an item at
zero integrity still works occasionally, which is what separates the zero state from breaking, so certainty is
out of range everywhere. `AeBacklashRoll` takes the roll and spends the integrity, and **rolls per enchantment
rather than per item**: that is forced by the third consequence, since a single combined roll would have nothing
to attribute the flavour hit to. `BacklashChance.anyOf` is the one number a surface _states_, and is a display
of the roll, not a second implementation. **Every roll is taken before any integrity is spent**, so a nearly
empty pool cannot make the result depend on the order the enchantment map happened to iterate in. The roll reads
`DataComponents.ENCHANTMENTS` directly rather than `getEnchantmentsForCrafting`, which routes an enchanted book
to `STORED_ENCHANTMENTS` — a book is cargo, and nothing on it is in use.

And **the roll is now wired to the world**, which is where §7's table stopped being decoration. "Per use" turned
out to be **too coarse**: Protection's consequence is about an incoming hit and a chestplate is not swung, so
every enchantment declares which of four `BacklashAction`s its backlash belongs to, and one whose action does
not match is **not rolled at all** rather than rolled and left without a consequence — a firing with no flavour
still fizzles and still drains, which is the punishment without the explanation. The same rule refuses an
enchantment the table has never heard of, so a datapack can file a ceiling without making something dangerous.
**Fortune and Looting are why the action sits on the row rather than on the flavour**: same consequence, and one
comes off a block while the other comes off a mob.

**The mining backlash is a slip**, and that is a spec fix rather than a reading. §8 said the block does not
break; §7's Fortune row said the drop is consumed, which only makes sense if it does. The user settled it: the
block survives, its mining progress is lost, the tool digs badly for a second and takes a chip. Tempo is the
currency §8 already chose, and nothing a player was mining for is deleted.

**The cooldown that slip originally used does nothing, and the comment claiming otherwise was wrong.** An item
cooldown is consulted only on the _use_ path — `useItem`, `useItemOn` and their client twins — so on a pickaxe
it is a sweep across the hotbar icon and no more. The user found it in play; it was then verified in the
sources. It is **kept as the tell**, because a backlash a player cannot see reads as a dropped input, and the
real cost is now a **hidden one-second mining fatigue** (no particles, no HUD icon — though
`EffectsInInventory` filters neither flag, so an inventory opened inside that second still shows it) plus a
**chip of durability that can never break the tool**. `SlipCost` holds that clamp, game-free and swept across
every durability, because a slip destroying an over-capped pickaxe would be the worst outcome the mod can
produce.

**Thorns is the one row that needs vanilla to stop doing something**, and that half is now built too. Every
other consequence is something the handler does; Thorns' is also the retaliation vanilla fires off the same
piece a moment later, which would make "the thorns turn inward" mean "the thorns go both ways". It is a
data-driven `post_attack` effect with **no event in front of it**, so the suppression is the mod's **second
mixin**, on `Enchantment.doPostAttack` — not on `EnchantmentHelper.doPostAttackEffectsWithItemSource`, which an
earlier note named and which is wrong twice over (it delegates before the victim loop, and nineteen classes
reach these effects by their own route). The decision is carried from the damage event to the effect by
**victim and tick**, because the game offers nothing else in the gap: `SuppressionWindow` is that carrier,
game-free and unit-tested, and **keyed per victim rather than one slot** — the retaliation it suppresses can
itself hurt a player, which runs the same listener again from inside the first victim's own effect loop.
**Armed per piece and per enchantment**, so one unlucky boot does not stop a helmet retaliating, and **armed
on every hit**, since an empty arming is what makes the previous hit's decision stop being true.

**It is verified in a running world, not argued for.** Four gametests under `runGameTestServer` — vanilla's
thorns fires when nothing backlashed, goes quiet on the piece that did, is not fooled by a stack that merely
_looks_ like the one that rolled, and leaves a second thorns piece alone. **Each one was falsified before it
was trusted**: removing the mixin's `ci.cancel()` fails exactly the second, matching the stack by value rather
than identity fails exactly the third, and ignoring the stack fails the third and fourth. A gametest that has
never been made to fail is a gametest that tests nothing. The roll is deliberately left out of them — §8
forbids certainty, so a test that swung until a backlash happened would be a test that sometimes does not; the
tests arm the decision from a `LOWEST`-priority listener on the same event, which is the only faked step.

**Section 9's four backlash-native powers are built** — Siphon, Echo, Arcing, Stasis — and they are the mod's
**first enchantments of its own**, so the second half of the scope stops being empty. They are also the first
users of three things that were built and unused: `BacklashTiming.BASE` had nothing declaring it, the
`enchantment_backlash` registry shipped empty, and the tint's _ours take the aetherial colour_ had nothing of
ours to colour. **None of them carries an effects component**, and that is forced rather than chosen: **no
`post_attack` effect is handed the damage amount**, so a power that takes a fraction of a blow cannot be
data-driven at all. They live on the game bus beside the backlash, on `LivingDamageEvent.Post` (the first
point at which the damage dealt is final) and `.Pre` (the only point at which _this hit would be fatal_ is a
true statement rather than a guess). **Their source needed no fifth registry**: absence from
`#minecraft:in_enchanting_table` already means the table will never roll it, so all four ship altar-only.
**Stasis is paid for twice** — integrity for the save and a cooldown after it, the user's own answer and their
own added condition — with the wait on the stack, so two pieces are two independent second chances.
**Consequences scale with level, not depth**, because all four are dangerous at depth zero. Five gametests,
**each falsified**: unregistering the handler fails exactly those five, and removing the cooldown while leaving
the pool fails exactly the one that exists for it. **The numbers are provisional and all in `NativePowers`.**

**Section 9's stabiliser is built: `aetherial:grounding`, Grounding — and with Renewal it completes the pair
§9 names.** One prevents the damage, the other repairs it, and the two are deliberately priced and placed the
same, on `#enchantable/durability` at anvil cost 8: the choice between them is meant to be about which problem
you have, not which is cheaper. Still-open 25 asked which of three things it reduces and the answer is
**chance** — fewer firings, each costing what one costs now — which keeps the whole of it as **one term in
`BacklashChance`** rather than a second set of numbers arguing with §7's table or with the pool.
**Multiplicative, not subtractive**, and that is forced: a flat subtraction of anything at or above the floor
term would take a backlash-native enchantment at level one to _exactly zero_, and a stabiliser that makes
Siphon perfectly safe deletes half of §9. **It reaches the zero state at
a weaker rate** — the user's own answer, and both halves carry weight: _yes_ because an enchantment that
silently stops working when a player most wants it cannot be described honestly on the altar panel, _weaker_
because the pool has to stay the thing that matters. It is **the one enchantment of ours with no handler at
all** — no timing, no flavour row, and no event; it is read off the stack by the roll when
_something else_ on that item fires. **The slot it takes is the entire cost.** Altar-only like everything else
of ours: it was the obvious discovery hook, being harmless, and the user decided against it.
**Both rates are provisional and in `BacklashChance`.**

**Grounding 4 cancels backlash, and that overturned `MIN_GROUNDING_FACTOR`.** That constant was the mirror of
`MAX_CHANCE` and was written as a rule rather than a tuning number — certainty out of range, and so is safety.
The user decided otherwise, so it is now **what `full_grounding_cancels_backlash=false` restores**, not an
invariant. A quarter per level means the fourth level is where the arithmetic lands on exactly zero, so the
cancel is the curve terminating rather than a new rule; the level is derived in `BacklashChance.cancelsAt()`
and **Grounding's declared ceiling of 4 is asserted equal to it**, because a retune of the per-level share
would otherwise leave the ceiling selling a level that cancels nothing. The mod's sentence survives via
`GROUNDING_CANCELLED_DEPLETED_CHANCE`: **a dry pool still turns on the most grounded item in the game**, flat
and not scaled by depth, so _the loan is always owed_ stays literally true — collected when the budget runs
out rather than continuously. This is **the mod's first config**, `AeConfig`, a **server** config so it is the
world's answer and syncs to the client that displays odds. It answers still-open 9 **for Grounding only**.
**Careful:** a ceiling means Grounding at 4 _is_ over cap, so `BacklashTiming.DEFAULT` opens the first gate —
the only thing still keeping it harmless is **the absent flavour row**, the second gate, which went from one
of two protections to the only one. Five gametests, each falsified.

**Pilfer is built for swords and axes at levels I–III.** `AePilferHandler` pairs damage `Pre` and `Post` so
only health damage can trigger its 5% / 10% / 15% direct-hit roll; a sweep target is eligible only with a
Pilfer III sword, at 10%. Its extra loot is one randomly selected stack from the victim's ordinary entity
loot-table result, rolled with player kill context and NeoForge loot modifiers. The table key and seed are
captured before damage because lethal hits run normal death drops and clear a mob's custom table before
`Post`. The `PlayerSweepAttackMixin` scopes the sweep damage call because vanilla reuses the direct hit's
damage source for sweep targets. Bosses and this mod's Echo and Arcing damage are excluded. There is no
backlash entry or over-cap ceiling. Datagen and `build -x test` passed on 2026-09-26; in-world behavior has
not been verified.

**Section 5's extraction is built, and it is the first ritual the altar actually performs.** Enchantments come
off an item onto physical enchanted books returned to the player, and the player pays in essence and experience.
Each output consumes an ordinary book from nearby Book Storage. **Lossless**, which is §5's
first decision and the reason the feature exists — lossy extraction reads as punitive, players respond by never
extracting anything, and the library dies with it. **The price scales with the level pulled**, because §5 names
the risk it accepts (enchantments become fully liquid and the vanilla table stops mattering) and a flat price
would make stripping a maxed item the cheapest route to a top-tier book. **Experience is charged in points, not
levels** — the user's call, and it needed arithmetic the game will not do: `Player.totalExperience` looks like
the balance and is not, because `giveExperienceLevels` never touches it. `ExperiencePoints` mirrors vanilla's
curve and is pinned by a test on the three totals every player knows.

**The price is _shown_ in levels scaled to the player, and still charged in points** (2026-09-22, the user's call). Not a reversal of the line above: the charge stays flat so the altar costs the same wherever a player sits on the curve, and the panel says what that flat price costs _them_ — 11 levels at 30, 5 at 40, for one 850-point ritual. `ExperiencePoints.levelsToSpend` and `EssenceLevels.levelsToSpend` are the conversions and **nothing charges through either**. Both measure the drop in the player's own level rather than `levelFor(cost)`, and the two genuinely differ because the levels are not the same size. `<1` rather than `0` when a price cannot drop a level, for the reason the lock warning has bands. **Essence wanted this more than experience did**: it is _read, spent and lost in levels_ everywhere else in the mod — the HUD tank, the room page — so a price in points was the one figure on the altar in a unit a player never otherwise meets.

**A balance that cannot pay is a requirement, not a zero-cost quote.** The affordable path still shows how many
levels this player will actually lose. Below the point cost, `levelRequiredFor` instead shows the first whole
level whose starting balance covers it, rounded up when the cost lands partway through a level. This applies to
both essence and experience and is why a level-zero player no longer sees `<1` for an unaffordable rite.

**How many come off at once is the room's answer, not the item's**: §14 gives extraction to the Unbinding Stone
and it is the **count** that matters, the same whole-steps curve Braziers use for depth. **Over-cap levels and
curses are refused with named reasons** rather than priced — each has its own operation in the spec, and
laundering a curse into the library through the cheap door would delete §6 before it is written.
`ExtractionVerdict` extends §7's precedence rule by a tier — **item, then room, then pockets** — and **a
gametest changed one of its answers**: a cursed-only sword used to be told "nothing on this to take", which is
false in the way that matters.

**And §5's other half is built: the over-cap extraction ritual**, which is the gap ordinary extraction has been
naming since it was written. An over-cap level comes off for several times the price, and **it can fail — on
failure nothing moves, and the player loses the stake**. That outcome is the only place in the mod where a
player legitimately pays and receives nothing, so it is the case the suite is built around.

**The player is never in a mode.** No ritual-mode toggle or separate over-cap page: the operation is _derived from the rows that are
ticked_, and an over-cap row cannot be ticked beside an ordinary one. A hidden mode is the shape of every
accidental gamble ever shipped, and what replaces a confirmation dialog is that the button's label, the price
and the **stated odds** all change in front of the player first. The screen cannot build a mixed selection and a
packet can, so both operations refuse one by name.

**One per ritual**, and the failure chance is the argument: a batch is either one roll deciding four of the most
expensive prices in the mod, or four rolls producing a partial outcome — which §5 forbids outright. So the
Unbinding Stone's _count_ buys nothing here, though its presence still gates the operation.

**Brazier reach gates it, and §5's own stated risk is the proof** rather than the rule being invented to make it
harder. The section names one danger — over-cap books bypassing the altar's cost curve by trade — and that curve
is gated by Brazier reach and nothing else, so without this a one-Brazier room could pull a Sharpness VIII out
of a traded sword and own a level it could never have made.

**The price is a multiplier on the ordinary one**, so a tuning pass cannot make a level dearer to pull and
cheaper to gamble on. **Ambience buys better odds**, which is §14's own word "better" and the **first consumer
the `PROCESS` contribution has ever had** — and the one of its three jobs buildable without §3's staging.
`RitualRisk.MIN_FAILURE` is **a rule, not a tuning number**: a room decorated far enough to make a ritual safe
would delete the section rather than tune it. It is _not_ the mirror of `MIN_GROUNDING_FACTOR`, which the user
overturned — that one was inferred, this one is a sentence §5 contains.

**The order is the whole of the correctness**: decide and verify a blank book, take the price, _then_ roll; a
success consumes the book and returns the enchanted transport book, while failure keeps the stake and the
blank. Rolling first and paying after would mean a failed roll followed by a purse that refuses — a free retry.

**Failure is shown in the world now, and still told on the action bar** — §3's staging replaced the
placeholder, see below; the line stays because nothing of the staging has been seen in a client.
Eight gametests, **each falsified** — every gate removed in turn fails exactly its own case — and **one was
rewritten because the falsification caught it passing for the wrong reason**: the mixed-selection case fed the
verdict a list already filtered to over-cap rows, so it could never have held the ordinary one it existed to
refuse. **Nothing of this has been seen in a client.** All the numbers are in `ExtractionCost` and `RitualRisk`.

**And §6 is built, which is the second ritual and the first thing in the mod that can make something
permanent.** Vanilla's grindstone strips every enchantment and leaves the curses, so _a way to grind off
curses_ is a real gap — and §6's answer is not a new mechanic but **the instability system pointed backwards**.
The ritual borrows §5's shape, which §6 asks for in as many words.

**It does not spend integrity, and something already built settles that** rather than a decision being taken.
Still-open 6 asked; it cannot. `AeIntegrityGrant`'s invariant is that _an item that can backlash has a pool and
an item that cannot does not_, so a plain cursed sword has no pool — a ritual priced in integrity could not be
performed on the items it exists for, and would fail silently. The price is essence and experience, and the
resistance is the two rolls.

**The lock is conditional on the failure rather than independent of it**, and that is three arguments at once:
it is the only arrangement where the lock _means_ something (the curse resisted, and this time it held), it
makes "very small" true by construction since the odds are a product of two fractions, and it gives the Warding
Obelisk **both** of §14's jobs — _purge odds, and cuts the permanent-lock chance_ — without the two arguing.
`CurseRemoval.MIN_FAILURE` is **a rule**; `MIN_LOCK` deliberately is **not**, and they are named separately for
that reason.

**The lock is 0.1%** (the user's number, 2026-09-22). It shipped at 2% for a day, picked so the warning would
weigh something; that reversed because a permanent loss that size on a routine operation is one players route
around by never purging at all, which kills the feature the fear was meant to season. **Two config keys, because
there are two questions**: `permanent_curse_lock` is _should this exist here_ (§6 requires the disable) and
`curse_lock_chance` is _how rare_. A zero in a tuning field reads as "unset" to everyone who did not write it,
which is why the off switch is not just "set it to 0".

**The warning rounds away from zero**, which is why it has its own function rather than reusing
`RitualRisk.successPercent` — and at a tenth of a per cent it needs **three bands**: whole numbers at 1%+, one
decimal below (so `0.1%` prints exactly), and a literal `<0.1` below that, because a well-warded room reaches
thousandths where `0.1` overstates twenty-five-fold and `0.0` denies it. The figure shown is the
**unconditional** one, and the clause **leaves the line entirely** when the server has the lock off. §6 requires
the warning before the player commits and this is it.

**"Moved" is two fates and the player picks** (settled 2026-09-22, user's own answer): **to the shelves**,
**onto a book**, or **destroyed**. §6 says _moved_ and describes a held book; §4 calls a book the transport
format made from an ordinary book — two destinations for one verb, wanted at different moments, so the altar
offers both rather than choosing. **Book output needs no custom item, but consumes an ordinary book from Book Storage**:
`EnchantmentHelper.createBook` exists at 26.2 and `ItemStack.enchant` routes to `STORED_ENCHANTMENTS` on an
`ENCHANTED_BOOK`, which is what makes the book **cargo rather than a book that curses its holder** — a gametest
asserts that distinction, since the two look identical in a screenshot. What the old note had confused it with
is §10's _tomes_, a reagent. **Only filing needs shelf space**, so a book is the fate that still works in a room
with no library, provided a blank is stocked — which stops the Obelisk being useless without the Shelf.

**The fate is a four-state click on the row** — untouched, _to the shelves_, _onto a book_, _will be destroyed_
— because a row of buttons has nowhere to go: the action line already carries a price, the odds and the lock
warning. **The cycle starts at the shelves** and rolling off the end resets there. **One curse per ritual**, and
the lock is the argument rather than the price.

`aetherial:locked_curses` is **a list of ids rather than a marker**, so one bad roll does not condemn an item's
other curses, and it is **synced** because the altar must refuse a locked curse _by name_ on the client looking
at it. A locked curse **stays locked when the config key is turned off** — it records what happened, not a rule.
`permanent_curse_lock` is the key, default true, and §6 made it a requirement rather than a courtesy.

Ten gametests, **each falsified**. There is deliberately **no seam that forces a failure without a lock**, so
the ordinary-failure case reads its result rather than dictating it. **Nothing of this has been seen in a
client.** All the numbers are in `CurseRemoval`.

**The altar has slots now**, and the javadoc that said it never would was right when it said it: extraction
needs no tome and no unbuilt cost, so the interaction is real. **The whole selection rides in the button id** —
`ServerboundContainerButtonClickPacket` carries a `VarInt` at 26.2, so one click sends a bitmask and the server
rebuilds what the bits mean from its own copy of the stack. **The pockets are a `Purse`**, which is forced
rather than tidy: reading a synced attachment on a mock server player throws, so an operation typed on
`ServerPlayer` would be one no gametest could reach — and _a refusal costs nothing_ is the property most worth
testing here. Eight gametests, each falsified, **and two were rewritten because the falsification found them
passing for the wrong reason.** All the numbers are in `ExtractionCost`.

**The screen was too tall to fit, and that is why it has tabs.** Minecraft's automatic GUI scale guarantees
**at least 320×240**, vanilla's tallest container is 222 — and the first version of this panel was **324 to
384**, growing a line for every _absent_ role, so a player in a bare room got the tallest possible screen at the
moment they had the least to look at. Stacked, the three things the altar shows come to 368, and **any two of
them fit**: the structure panel with second lines (150), the ritual (104), and the player's inventory (84, fixed
by vanilla). So the room and the ritual became **pages behind a tab strip** — now Room, Book Storage,
Extraction and Inscription — and **each role's qualifier folded onto
its own line**, into the right-hand figure. Every word survived: an absent role's figure _is_ what it would
unlock, because a qualifier saying the operation is unavailable has already said the count is zero. The result
was initially a fixed **280×221** screen whose height no longer depended on the room, with the worked item
beside the tab strip so it stayed visible on both pages. The approved panel is now **340×264**, with the
player's armour, live model, offhand and inventory arranged together below the altar chamber. The hotbar is
two pixels below the main grid and the lower panel margin is twenty pixels. Page content is inset ten pixels
from the chamber sides, with the item well inset from its top-right corner and final lines lower in the chamber.
Extraction's selected row has a single background highlight and a rhombus-shaped checkbox with a tick. This
layout targets at least a **480×270** GUI, so it may clip on screens at Minecraft's minimum GUI size.
`AltarLayoutTest` pins the current
artwork dimensions and slot positions. The test client loaded a world with this layout in September 2026;
the altar screen itself still needs visual inspection in-game.

**The altar now remembers where its screen was left.** Page, inscription glyph, level and source live on the
altar block entity and cross the menu-open buffer; page changes are applied immediately on the client and then
saved by a server menu-button packet. On Book Storage the worked-item well is inactive and hidden, the four
Ritual Storage totals share the page, and ordinary Shift-click routes enchanted books into shelves, ordinary
books into Book Storage and supported reagents into Ritual Storage. Inscription costs use the same display rule
as extraction: player-relative essence and experience levels are shown, while the operation still charges the
fixed point amounts.

**Removal now prices ordinary vanilla enchantments in essence alone.** A level past the vanilla cap and any
enchantment in this mod's namespace still costs XP to pull; applying any enchantment still costs both. The
selection price, server payment and altar labels all use the same tier test.

The pool is also **shown**: a one-pixel bar in the slot directly under the durability bar, and the exact figure
on the tooltip.

**And something grants it now, which makes the invariant true rather than intended:** _an item that can backlash
has a pool, and an item that cannot does not._ `AeIntegrity.spend`'s own javadoc asserted the first half long
before anything was capable of making it so. **Still-open 22's first half is settled — the pool scales with what
was borrowed**, a floor per dangerous enchantment plus a slice per level past the cap, summed. The flat reading
lost because it _punishes depth twice_: a deeper item already backlashes more often, so an equal budget would
make the deepest levels run dry fastest while costing the most to reach. **The floor term is what makes §9's
base-timed four work** — they sit at depth zero, and a purely depth-scaled size would give them a pool of
nothing, which is an item born depleted. Numbers in `PoolSize`, provisional.

**It is granted from two places on purpose.** A throttled sweep over everything a player carries is the
responsiveness half — it catches loot, other mods, and a datapack reload, which is breadth §14's _loot fades as
its integrity runs out_ actually needs. **The roll grants it too**, and that is the correctness half: a use is
the moment the budget has to exist, whatever route put the enchantment there and however recently. Hooking the
enchantment write instead was the obvious idea and does not work — neither `updateEnchantments` nor
`setEnchantments` is handed a `RegistryAccess`, and the timing question is a datapack lookup.

**Only a backlash spends it.** Not every use — that is durability wearing a second name, and §8 rejected it when
it made integrity a second pool. **It also revokes**: an item whose last dangerous enchantment is extracted
keeps nothing, so the component's presence means exactly _this item can backlash_. Seven gametests, **each
falsified**; the floor-term break also fails both Stasis cases, which is the coupling worth knowing —
`NativePowerTests` sets its own pool, and the grant can widen it.

Also **the tooltip tint**, and with it the mod's first mixin. `Enchantment.getFullname` is
static and hardcodes every enchantment line's colour, so §11 is unreachable without one — §42 of the workspace
API notes has the whole setup, including the `compatibilityLevel` trap that makes a wrong number fail
_silently_. **Name and numeral are coloured separately**: the name says whose enchantment it is (vanilla gray
stays gray however far past cap it is pushed; ours take the aetherial colour), the numeral says how far past
the cap it sits, ramping violet → red and saturating at depth 3. **Curses are handed straight back to vanilla**
— that red is a different warning. The mixin returns without cancelling for any line the mod has nothing to say
about, so it does not fight other enchantment mods. **Verified applying** under `runGameTestServer`, and
**confirmed in a live client** — the ramp, the curse passthrough and vanilla's single-level numeral rule all
read correctly. **Still-open 24 is settled** — `#B27BFF` aetherial violet, `#D44A4A` danger red, saturating
three levels past the cap — and `AeColours` is the only file a retune touches. Lang for level 11+ turned out to be unnecessary — the user
settled that ten levels is the ceiling, and vanilla ships keys through `enchantment.level.10`.

Also **backlash timing**, §9's per-enchantment "dangerous from level one, or only over cap". A **fourth
datapack registry**, `enchantment_backlash`, holding one value; **absent means `over_cap`**, so only the
dangerous ones say anything and a half-written pack cannot make one newly dangerous. It is its own registry
rather than a field on `EnchantmentCeiling` — which is where an earlier note in that file promised it — because
the ceiling registry treats _an entry exists_ as a fact in itself, so a field there could not be declared
without also filing a ceiling. `BacklashTiming.canBacklash` is the **one predicate** the roll, the tooltip and
§14's Brazier rule all ask, so they cannot disagree about an edge. **Nothing declares a timing yet** — the mod
has no enchantments of its own — and **nothing consumes the predicate yet**. The surface question is settled and
went the other way: **the warning is not on the tooltip.** Spelling an enchantment's effects out there is too
many lines, so it goes on the altar while you are applying it, and in a lookup screen on a shortcut afterwards.
Neither exists, so `canBacklash` has no caller until the altar GUI does. §9 and §11 both say so now.

Also **the roster as blocks**, §14's six: the Aetherial Altar and the five component types. **Plain `Block`s
with no behaviour and no block entities** — nothing scans the world, so a component has nothing to do but exist
and be found. **Found by tag, not by identity**: each role's block sits in `aetherial:components/<role>`, which
is what §14's cheap tier already forces (amethyst and candles are blocks this mod cannot own) and what lets a
datapack add another mod's block to a role. `ComponentRole` is the game-free pairing of role to capability to
what it feeds, unit-tested because getting it wrong fails silently in both directions. **Three contributions,
not two**: `CAPACITY` (the shelf, linear and never dimmed), `POWER` (the four operation components, diminishing
and dimmed) and `PROCESS` — **the cheap tier**, which is the `AMBIENCE` role and the one role with no block of
ours. Ambience is on the same curve as power and dimmed the same way, but it **unlocks nothing**: it makes
rituals faster, cheaper and better, so a hall of candles can never stand in for a Brazier. Its tag ships
populated (amethyst and its buds, `#candles`, `#lanterns`); per-member worth is still-open 15. The initial art was
six two-tone `cube_all` placeholders. **Updated 2026-09-30 at the user's request:** deterministic Python/Pillow
art now gives all eight current blocks original native 16px textures with even 2px design cells over vanilla
calcite, smooth basalt and amethyst grain. Shelves and Book Storage are wooden with amethyst repairs. The
Brazier burns above a netherrack patch; the altar is a broad two-support table with corner posts. Those two,
the unbinding stone, pedestal, ward and Ritual Storage have cuboid models with matching physical shapes;
shelves and Book Storage retain cubes. The Tome, essence bottle and stone-notebook guide have standalone
16px sprites. The user's clarification selected the earlier purple Minecraft-style Tome PNG (`cdfddee`),
restored byte-for-byte. The guide has a continuous calcite cover, engraved lines, amethyst spine and separate
page block; quieting the calcite grain fixes its former loose-rock appearance. A focused item preview accompanies
the block sheets.
Ritual Storage has a real open cavity and a front facing property; its renderer resolves actual
items, one adaptive field per occupied category, and prints summed physical stock including reserved flights.
The game-free layout supports future category counts beyond four; accepted items and physical slots remain
the current roster. Moving synchronization into `setChanged` covers automation commits as well as direct
interactions. Flights now begin inside the cavity and still land at the existing pedestal height.
Final art remains open. `textures/block/README.md` records regeneration and remaining client visual checks;
`docs/placeholder-art-preview.png` and `docs/placeholder-textures-preview.png` are offline illustrations rather
than client screenshots. The early roster
shipped no recipes. Datagen was run for that initial roster
(`removed stale: 0` on both halves); loot is drop-self. Stone components use pickaxe/stone-tool tags;
the wooden shelf and Book Storage use axe tags and need no tool, matching vanilla's bookshelf.

The expanded art/storage pass passed client/server datagen, 487 unit tests and 233 required gametests.
Three layout cases were falsified individually (empty fields, partial-row centering and future rosters).
Two server cases were falsified by losing summed stock and closing the cavity; the opening case also catches
the former flight origin above the rim. These verify stock snapshots, reservations, facing/shape and flight
coordinates. They do not verify rendered pixels or client packet delivery. The packaged jar was checked for
complete block/item resource chains, all four facing variants and current native textures without duplicates.

The client's later screenshots exposed the vertical crystal seam being cropped onto support tops: a purple
stripe on pedestal feet and a split obelisk collar. Dedicated stone-only base textures now cover those steps;
the intentional crystal column/pad/core remain. Model geometry and collision shapes did not change. The same
follow-up raises block crafting costs modestly, especially the altar (four diamonds plus an enchanting table,
an amethyst block and geode supports), replaces polished deepslate with smooth basalt, and updates the guide's
static crafting list. Exact revised ingredients are in `docs/RECIPE-AND-SUPPORT-TEXTURE-PLAN.md`.
Build and all 487 unit tests passed; headless server recipe loading had no parse errors and all 233 gametests
passed. Support assets regenerate deterministically and match the jar; the corrected client appearance is
still unverified.

Also **the structure arithmetic**, `structure/StructureCurve.java` — game-free, and the answer to §14's warning
that the aggregation needs _two_ curve types. **Power diminishes and never caps; storage is linear in whole
components.** Obstruction weights are summed into an effective count _before_ the curve is applied, so the
result does not depend on the order a scan found things in, and a component can be dimmed but never disabled.
**Capacity is counted, not weighed** — obstruction has no effect on it whatsoever. This read as a defect
between §2's blanket dimming rule and §14's "count shelves and know their capacity"; the user settled it by
narrowing the rule rather than excepting it, because a shelf always stores the same amount and dimming that
would mean nothing. **Dimming is about power; storage is not that kind of quantity.** Both sections now say so.
The radius, the dimming factor and books-per-shelf are still-open 10–13.

Also **the scan itself**, so `StructureCurve` finally has a caller. **Free placement in a cube of radius 8**
around the altar (still-open 10, provisional) — a cube rather than a sphere, because that is the shape a player
builds a room in and "inside these walls" is a rule that can be seen. Components are **found by tag**, and a
block in two roles counts for both rather than letting enum order pick a winner silently.

**Still-open 12 is settled: a full solid cube obstructs, and nothing else does.** So every decoration is free —
carpets, torches, chandeliers, fences, chains, slabs, stairs, glass — and only a real wall dims anything. That
is the answer that matches what free placement is _for_; a rule that taxed decoration would fight the detailed
building the whole design exists to encourage. The test is `isCollisionShapeFullBlock`, not `isSolidRender`, so
it asks what a wall _is_ rather than how it draws.

`Obstruction` walks the line with **Amanatides–Woo rather than a 3D Bresenham or fixed-step sampling**, because
both of those miss a wall crossed at a shallow angle — and a player who built that wall being told it costs
nothing is a bug they would never think to report. **Both endpoints are excluded**: a Brazier is a full cube, so
without that it would dim itself to the floor in every room, invisibly. Each wall halves a component's
contribution (still-open 11, provisional) with `MIN_WEIGHT` as the floor, so a walled-in component still counts
for a tenth — section 2 requires dimming never to disable.

`RoomSurvey` is the immutable result, and it **throws rather than answering** if you ask a storage role for power
or a power role for capacity. `ComponentRole` already makes that choice visible at compile time; this keeps it
visible at runtime, because the one place it went wrong before was a spec sentence, not a type.

| Path                                                                                    | What it is                                                                                                                                                                                                                                                                                                                                                  |
| --------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `AetherialEnchanting.java`                                                              | `@Mod` entry point. Registration only — anything needing a live level goes on an event handler.                                                                                                                                                                                                                                                             |
| `registry/AeRegistries.java`                                                            | The one place deferred registers meet the mod bus. Add new holders here.                                                                                                                                                                                                                                                                                    |
| `registry/AeItems.java`                                                                 | Empty `DeferredRegister.Items`. The creative tab already reads from it.                                                                                                                                                                                                                                                                                     |
| `registry/AeCreativeTab.java`                                                           | One tab, fed from `AeItems.ITEMS.getEntries()`, icon borrowed from vanilla until the mod has a signature item.                                                                                                                                                                                                                                              |
| `registry/AeBlocks.java`                                                                | The altar and the five component blocks, each registered with its `BlockItem`. `BY_ROLE` is the map the datagen providers walk.                                                                                                                                                                                                                             |
| `registry/AeBlockTags.java`                                                             | One tag per role, derived from the enum. **The scan will read tags, not block identity** — the javadoc says why.                                                                                                                                                                                                                                            |
| `structure/ComponentRole.java`                                                          | The six roles, each naming what it feeds: power, capacity or process. **Game-free and unit-tested.** No altar — the javadoc says why not.                                                                                                                                                                                                                   |
| `data/AeBlockTagsProvider.java`                                                         | Component tags plus the vanilla mining tags.                                                                                                                                                                                                                                                                                                                |
| `data/AeBlockLoot.java`                                                                 | Drop-self for all six. Revisit when the altar holds an essence pool.                                                                                                                                                                                                                                                                                        |
| `registry/AeDataRegistries.java`                                                        | The four datapack registries, all synced: `enchantment_ceiling`, `enchantment_widening`, `enchantment_coexistence`, `enchantment_backlash`.                                                                                                                                                                                                                 |
| `enchant/OverCap.java`                                                                  | The level arithmetic, **game-free and unit-tested**. Vanilla cap vs declared ceiling, depth past cap, what the altar will raise.                                                                                                                                                                                                                            |
| `enchant/EnchantmentCeiling.java`                                                       | How far one enchantment may be pushed. Keyed by the enchantment's own id.                                                                                                                                                                                                                                                                                   |
| `enchant/EnchantmentWidening.java`                                                      | Which extra items one enchantment may go on, past `supported_items`.                                                                                                                                                                                                                                                                                        |
| `enchant/EnchantmentCoexistence.java`                                                   | Which enchantments one may sit beside, past `exclusive_set`. Read symmetrically.                                                                                                                                                                                                                                                                            |
| `enchant/AeCeilings.java`                                                               | Ceiling lookup. Absent entry means "not extendable".                                                                                                                                                                                                                                                                                                        |
| `enchant/AeWidenings.java`                                                              | `canPlace` — vanilla's answer, widened by the datapack.                                                                                                                                                                                                                                                                                                     |
| `enchant/AeCoexistence.java`                                                            | `canCoexist` — `areCompatible`, widened by the datapack.                                                                                                                                                                                                                                                                                                    |
| `enchant/BacklashTiming.java`                                                           | Whether an enchantment is dangerous from level one or only over cap. **Game-free and unit-tested.**                                                                                                                                                                                                                                                         |
| `enchant/EnchantmentBacklash.java`                                                      | The datapack entry holding that timing. Its own registry, not a field on the ceiling — the javadoc says why.                                                                                                                                                                                                                                                |
| `enchant/AeBacklash.java`                                                               | `canBacklash` — the one predicate the roll, the tooltip and the Brazier rule all ask.                                                                                                                                                                                                                                                                       |
| `enchant/BacklashChance.java`                                                           | How likely a use is to backlash, and what one costs — Grounding's term included. **Game-free and unit-tested.** The **one home** for the provisional numbers (still-open 21, 22, 23's tail, 25's two rates).                                                                                                                                                |
| `enchant/AeBacklashRoll.java`                                                           | One use of one item rolled against the curve, integrity taken. Scoped to the action; names which enchantment fired.                                                                                                                                                                                                                                         |
| `enchant/AeBacklashDice.java`                                                           | The roll itself, and the one place a test can hold it still. A `DoubleSupplier`, not a `RandomSource` — the javadoc says why, and writes up the intermittent suite failure that came of every caller passing the live random.                                                                                                                               |
| `enchant/BacklashAction.java`                                                           | The four uses a backlash attaches to. **Game-free.** Exists because "per use" was too coarse — a chestplate is not swung.                                                                                                                                                                                                                                   |
| `enchant/BacklashFlavour.java`                                                          | §7's table: what each backlash does and which use it belongs to. **Game-free and unit-tested**, and the coverage test reads the shipped ceiling JSONs.                                                                                                                                                                                                      |
| `enchant/BacklashEffects.java`                                                          | Those consequences done to a player in a world. Provisional magnitudes, gathered at the top.                                                                                                                                                                                                                                                                |
| `enchant/AeBacklashHandler.java`                                                        | The four game-bus listeners. Also arms Thorns' suppression — the one consequence with a half vanilla has to be stopped from doing.                                                                                                                                                                                                                          |
| `enchant/SuppressionWindow.java`                                                        | A decision taken during one hit, carried to the effect it suppresses. Keyed by victim, scoped to one tick. **Game-free and unit-tested.**                                                                                                                                                                                                                   |
| `enchant/AeThornsSuppression.java`                                                      | The one decision it carries: this piece's Thorns already turned inward, so it must not also go outward.                                                                                                                                                                                                                                                     |
| `enchant/AeStasisFailure.java`                                                          | The window's second consumer: Stasis already turned on this hit, so it must not also save.                                                                                                                                                                                                                                                                  |
| `enchant/AeEnchantments.java`                                                           | The mod's own eleven. Definitions only — **no effects component**, and the javadoc explains their handlers/rendering.                                                                                                                                                                                                                                       |
| `enchant/VisionSight.java`                                                              | Vision's level threshold and three-second blackout window. **Game-free and unit-tested.**                                                                                                                                                                                                                                                                   |
| `enchant/NativePowers.java`                                                             | Their arithmetic, and **the one home for their numbers**. **Game-free and unit-tested.**                                                                                                                                                                                                                                                                    |
| `enchant/AeNativePowerHandler.java`                                                     | The four powers done to entities. Two events, each chosen for what is known at it.                                                                                                                                                                                                                                                                          |
| `enchant/PilferChance.java`                                                             | Pilfer's three levels and the separate level III sweep chance. **Game-free.**                                                                                                                                                                                                                                                                               |
| `enchant/AePilferHandler.java`                                                          | A damaging melee hit's extra entity-loot roll, one stack per successful chance. Preserves custom table and seed through lethal hits.                                                                                                                                                                                                                        |
| `mixin/PlayerSweepAttackMixin.java`                                                     | Marks the sweep-target damage call, which shares the primary attack's damage source.                                                                                                                                                                                                                                                                        |
| `enchant/RenewalRepair.java`                                                            | How fast Renewal repairs and what it costs. **Game-free and unit-tested.** The **one home** for its numbers, and the file the altar's refill should take its price from (still-open 16, and 22's tail).                                                                                                                                                     |
| `enchant/AeRenewalHandler.java`                                                         | Renewal on the player tick. Equipped items only — narrower than where the enchantment may be placed, and the javadoc argues the gap.                                                                                                                                                                                                                        |
| `data/AeEnchantmentProvider.java`                                                       | Emits the mod's enchantment definitions as datapack JSON, so a typo is a build failure rather than an enchantment on nothing.                                                                                                                                                                                                                               |
| `gametest/AeGameTest.java`                                                              | The mod's one kind of gametest — a named body of Java. Shaped after vanilla's `FunctionGameTestInstance`, because a lambda is not codec-serialisable.                                                                                                                                                                                                       |
| `gametest/AeGameTests.java`                                                             | Where the gametests meet the game, mirroring `AeRegistries`. Also files the instance codec.                                                                                                                                                                                                                                                                 |
| `gametest/ThornsBacklashTests.java`                                                     | Does the suppression reach vanilla's thorns? Four cases, **each one falsified before it was trusted**.                                                                                                                                                                                                                                                      |
| `gametest/NativePowerTests.java`                                                        | Do the four powers load and fire? Five cases, **each one falsified before it was trusted**.                                                                                                                                                                                                                                                                 |
| `gametest/BacklashRollTests.java`                                                       | Is the coin the one `AeBacklashDice` is holding? Two cases, both falsified. Looting, because it is the one flavour a mock player can survive being hit with.                                                                                                                                                                                                |
| `gametest/RenewalTests.java`                                                            | Does Renewal load? One case, falsified. The repair itself is **not** reachable — reading a synced attachment on a mock throws, and the javadoc records the test that passed for the wrong reason before that was understood.                                                                                                                                |
| `gametest/GroundingTests.java`                                                          | Is the stabiliser seen, bounded, and harmless on its own? Four cases, **each one falsified**. Reads `chanceFor`, never the roll — §8 forbids certainty.                                                                                                                                                                                                     |
| `enchant/UnbreakableSeal.java`                                                          | When Unbreaking X seals, and what damage comes back when it is lifted. **Game-free and unit-tested.**                                                                                                                                                                                                                                                       |
| `enchant/AeUnbreakable.java`                                                            | The seal on a stack. Only ever removes an `unbreakable` it wrote itself.                                                                                                                                                                                                                                                                                    |
| `enchant/OverCapWriter.java`                                                            | Writes the raised level to the item's enchantment component. Server side; the caller takes payment.                                                                                                                                                                                                                                                         |
| `enchant/UpgradeVerdict.java`                                                           | Whether the altar will raise a level, and **which** refusal the player is told. **Game-free and unit-tested** — the precedence is the part that matters. Two Brazier refusals, presence and reach, and the javadoc says why they are not the same rule.                                                                                                     |
| `enchant/AltarUpgrade.java`                                                             | That verdict, gathered from a stack and a `RoomSurvey`. **The first thing in the mod that reads a survey for anything.**                                                                                                                                                                                                                                    |
| `AeColours.java`                                                                        | The mod's palette, RGB without alpha. **The one home for the mod's colour** (still-open 24, settled), because it lands on more than one surface.                                                                                                                                                                                                            |
| `tooltip/EnchantmentTint.java`                                                          | Which colour each half of an enchantment line takes. **Game-free and unit-tested.**                                                                                                                                                                                                                                                                         |
| `mixin/EnchantmentFullnameMixin.java`                                                   | Tints name and numeral separately. **Common, not client** — `EnchantCommand` calls the target too.                                                                                                                                                                                                                                                          |
| `mixin/EnchantmentPostAttackMixin.java`                                                 | Cancels one enchantment's `post_attack` on one item for one hit, when a backlash already replaced it. Matched by **full descriptor** — `doPostAttack` is overloaded.                                                                                                                                                                                        |
| `registry/AeDataComponents.java`                                                        | Item data components and codecs, including the client-synced Vision blackout expiry.                                                                                                                                                                                                                                                                        |
| `client/VisionClientEffects.java`                                                       | Underwater fog and dark-vision lightmap response from the worn helmet; the vision itself is never a potion effect.                                                                                                                                                                                                                                          |
| `mixin/LightmapRenderStateExtractorMixin.java`                                          | Client-only bridge that adjusts vanilla's lightmap state for Vision and its blackout.                                                                                                                                                                                                                                                                       |
| `gametest/VisionTests.java`                                                             | Helmet-only definition, base danger, and incoming-hit blackout.                                                                                                                                                                                                                                                                                             |
| `registry/AeAttachments.java`                                                           | Per-**player** state, the mod's third kind after components and datapack registries. Holds `aetherial:essence`. **Synced to its owner alone** — the javadoc says why the convenient overload is wrong.                                                                                                                                                      |
| `essence/Essence.java`                                                                  | The bank's arithmetic. **Game-free and unit-tested.** Spending refuses where `Integrity` clamps — the javadoc says why.                                                                                                                                                                                                                                     |
| `essence/AeEssence.java`                                                                | Essence as it sits on a player. The only class that touches the attachment. Writes take a `ServerPlayer` so a client-side write cannot compile.                                                                                                                                                                                                             |
| `essence/EssenceGain.java`                                                              | What a kill is worth. **Game-free and unit-tested**, and the **one home** for essence's earning rates (still-open 5).                                                                                                                                                                                                                                       |
| `essence/AeEssenceSources.java`                                                         | Where essence comes from and what death does to it. Three listeners. Takes nothing from the player's xp, and excludes players as victims.                                                                                                                                                                                                                   |
| `essence/CaveEssence.java`                                                              | What lush caves pay: plant harvests and loose motes in the air. **Game-free and unit-tested.** The **one home** for those rates, provisional and kept below a kill's floor.                                                                                                                                                                                 |
| `essence/AeCaveEssence.java`                                                            | Those two where they meet the game. Picks are checked **a tick after the click**, so a click that picked nothing pays nothing. Its own dice seam, held never to pay across the gametest server.                                                                                                                                                             |
| `gametest/LushCaveEssenceTests.java`                                                    | A spore blossom pays, stone does not, a picked vine pays and a clicked-but-laden one does not. Three cases, each falsified. The air half is **not** covered — no lush-cave biome in the test world.                                                                                                                                                         |
| `essence/EssenceLevels.java`                                                            | Essence as **levels**, and `levelsToSpend` — what a points price costs _this_ player. **Game-free and unit-tested** against vanilla's own published totals. Only the total is stored; level and progress derive.                                                                                                                                            |
| `essence/EssenceOrb.java`                                                               | A mote on the ground. **Not an `ExperienceOrb` subclass** — the javadoc says why that would convert essence into xp.                                                                                                                                                                                                                                        |
| `registry/AeEntities.java`                                                              | Entity types. One: the essence mote.                                                                                                                                                                                                                                                                                                                        |
| `client/EssenceOrbRenderer.java`                                                        | Draws a mote: vanilla's orb sprite in the mod's violet. Shaped after `ExperienceOrbRenderer`.                                                                                                                                                                                                                                                               |
| `client/EssenceHud.java`                                                                | The essence tank, bottom-right, always on screen. Reads `EssenceLevels`, decides nothing.                                                                                                                                                                                                                                                                   |
| `gametest/EssenceOrbTests.java`                                                         | Does a scatter add up? Two cases, falsified. Pickup and death are **not** reachable — the mock-player trap.                                                                                                                                                                                                                                                 |
| `gametest/EssenceBankTests.java`                                                        | Does the bank attach at all? Two cases, both falsified. The write half is deliberately absent — a mock `ServerPlayer` has no connection and a synced write NPEs.                                                                                                                                                                                            |
| `library/LibraryEntry.java`                                                             | One kind a library holds: enchantment id and level. **Game-free and unit-tested.** Level is identity, not quantity — the javadoc says why nothing merges.                                                                                                                                                                                                   |
| `library/Library.java`                                                                  | §4's counted multiset, with capacity passed in rather than stored. **Game-free and unit-tested.** Holds `BOOKS_PER_SHELF`, still-open 13.                                                                                                                                                                                                                   |
| `library/AeLibrary.java`                                                                | The library where it meets the game: its codec, and the enchantment lookup. **Row-by-row lenient on purpose** — the javadoc says what strictness would cost.                                                                                                                                                                                                |
| `block/ShelfBlock.java`                                                                 | The shelf. **The one component block with a block entity**, because it is the one that holds something. Breaking it drops every stored entry as a physical enchanted book.                                                                                                                                                                                  |
| `block/ShelfBlockEntity.java`                                                           | What one shelf holds, capped at `BOOKS_PER_SHELF` and enforced here. **Where §4's library actually lives.**                                                                                                                                                                                                                                                 |
| `block/BookStorageBlock.java`                                                           | The Book Storage block for ordinary books. Right-click inserts; empty-hand use retrieves. It is separate from reagent Ritual Storage.                                                                                                                                                                                                                       |
| `block/BookStorageBlockEntity.java`                                                     | One persisted stack of ordinary books consumed by extraction and TO_BOOK curse removal.                                                                                                                                                                                                                                                                     |
| `block/RitualStorageBlock.java`                                                         | The distinct common-reagent store for lapis, amethyst, diamonds and tomes. Its four lid quadrants deposit and withdraw their matching stack.                                                                                                                                                                                                                |
| `block/RitualStorageBlockEntity.java`                                                   | Four persisted reagent bins plus reserved in-flight transfers; blocked flights leave stock in storage.                                                                                                                                                                                                                                                      |
| `enchant/AeOfferingPreparation.java`                                                    | Atomically plans the selected inscription's missing reagents and launches visible transfers to available pedestals.                                                                                                                                                                                                                                         |
| `client/RitualStorageRenderer.java`                                                     | Draws the four stored reagent stacks and their in-flight copies.                                                                                                                                                                                                                                                                                            |
| `gametest/LibraryStorageTests.java`                                                     | Does one shelf's library survive save and load? Three cases, driven **through the block entity**, all falsified.                                                                                                                                                                                                                                            |
| `gametest/LibraryRoomTests.java`                                                        | Does the altar see one library across a real room's shelves, and does a broken shelf return its contents? Five cases, all falsified.                                                                                                                                                                                                                        |
| `integrity/Integrity.java`                                                              | The pool's arithmetic — spend, refill, widen, clamp. **Game-free and unit-tested.**                                                                                                                                                                                                                                                                         |
| `integrity/AeIntegrity.java`                                                            | Integrity as it sits on a stack. The only class that touches the component.                                                                                                                                                                                                                                                                                 |
| `extract/ExperiencePoints.java`                                                         | Experience as points, because the game will not answer — and `levelsToSpend`, which is how a points price is _shown_ to one player in levels. **Game-free and unit-tested**; the tests pin vanilla's curve and the `total`/`levelFor` round trip.                                                                                                           |
| `extract/ExtractionCost.java`                                                           | Essence for every pull and XP for aetherial-tier pulls — **and what the over-cap ritual stakes**, as a multiplier on those curves rather than a second curve. **Game-free and unit-tested.** The **one home** for both.                                                                                                                                     |
| `extract/ExtractionVerdict.java`                                                        | Whether the altar will, and **which** refusal the player is told. **Game-free and unit-tested** — the precedence is the point.                                                                                                                                                                                                                              |
| `extract/Purse.java`                                                                    | What a ritual may see of a player's pockets, and the only way in. **Game-free.** A seam, because a mock server player cannot be asked about essence.                                                                                                                                                                                                        |
| `extract/AePurse.java`                                                                  | That seam over a real player. The only class pairing our currency with vanilla's.                                                                                                                                                                                                                                                                           |
| `extract/AeExtraction.java`                                                             | Section 5 in a world: candidates off a stack, the decision, the move. Both sides build the decision's inputs here.                                                                                                                                                                                                                                          |
| `enchant/AeUnenchantCommand.java`                                                       | Gamemaster `/unenchant <enchantment>` removes one named enchantment from the held item or book without an altar transaction, and reconciles the seal and integrity pool.                                                                                                                                                                                    |
| `extract/OverCapVerdict.java`                                                           | Whether the altar will attempt §5's **ritual**, and which refusal. A sibling of `ExtractionVerdict`, not a mode of it — the javadoc says why. **Game-free and unit-tested.**                                                                                                                                                                                |
| `extract/AeOverCapExtraction.java`                                                      | That ritual in a world. It verifies a blank book, charges, rolls, and consumes the book only on success.                                                                                                                                                                                                                                                    |
| `ritual/RitualRisk.java`                                                                | How likely a fallible ritual is to fail, and what ambience does about it. **Game-free and unit-tested.** The **one home** for its numbers; `MIN_FAILURE` is the one that is a rule.                                                                                                                                                                         |
| `ritual/AeRitualDice.java`                                                              | The ritual coin, and the one place a test can hold it still. Deliberately **not** shared with `AeBacklashDice` — the two are wanted at opposite settings.                                                                                                                                                                                                   |
| `gametest/OverCapRitualTests.java`                                                      | Does the ritual move it, charge the _ritual_ price, and — above all — **keep the price and the item when it fails**? Eight cases, **each falsified**, one rewritten after the falsification caught it passing for the wrong reason.                                                                                                                         |
| `gametest/TestPurse.java`                                                               | The faked pockets both extraction suites record against. Lifted out of `ExtractionTests` when the second suite wanted it; two copies would have drifted.                                                                                                                                                                                                    |
| `curse/CurseFate.java`                                                                  | To the shelves, onto a book, or destroyed. **Game-free.** Only the first needs shelf space; TO_BOOK needs one stored ordinary book.                                                                                                                                                                                                                         |
| `curse/CurseRemoval.java`                                                               | §6's price and its two rolls. **Game-free and unit-tested.** The **one home** for its numbers; `MIN_FAILURE` is a rule and `MIN_LOCK` deliberately is not.                                                                                                                                                                                                  |
| `curse/CurseVerdict.java`                                                               | Whether the altar will force a curse off, and which refusal. **Game-free and unit-tested** — `LOCKED` first is the decision it turns on.                                                                                                                                                                                                                    |
| `curse/AeCurseLock.java`                                                                | The permanent lock on a stack. The only class that touches the component. Appends, never replaces — one lock must not free another.                                                                                                                                                                                                                         |
| `curse/AeCurseRemoval.java`                                                             | §6 in a world. Three outcomes, not two, and the lock is a failure that held rather than a third roll.                                                                                                                                                                                                                                                       |
| `gametest/CurseRemovalTests.java`                                                       | Does a curse come off, do the three fates differ, and does a **locked curse stay locked**? Ten cases, **each falsified** — including that a minted book carries the curse as `STORED_ENCHANTMENTS` cargo rather than as an enchantment on itself.                                                                                                           |
| `menu/AltarLayout.java`                                                                 | Where everything on the altar screen sits, and **the height budget that forced the tabs**. **Game-free and unit-tested** — the panel did not fit, and nothing checked.                                                                                                                                                                                      |
| `gametest/ExtractionTests.java`                                                         | Does it move, charge, and — above all — **cost nothing when it refuses**? Eight cases, **each falsified**, two rewritten after the falsification caught them.                                                                                                                                                                                               |
| `integrity/PoolSize.java`                                                               | How big a pool an item earns — **still-open 22's first half, answered**. **Game-free and unit-tested.** The **one home** for its numbers.                                                                                                                                                                                                                   |
| `integrity/AeIntegrityGrant.java`                                                       | Grants and revokes the pool, from one reading of the item. **The invariant is the whole point**, in both directions.                                                                                                                                                                                                                                        |
| `integrity/AeIntegrityHandler.java`                                                     | The throttled sweep over what a player carries. A sweep and not a write hook — the javadoc says why the obvious idea does not work.                                                                                                                                                                                                                         |
| `gametest/IntegrityGrantTests.java`                                                     | Does a pool appear on created and carried loot, get refused, get taken back, widen without refilling, and actually get spent? Seven cases, **each falsified**.                                                                                                                                                                                              |
| `gametest/EnchantCommandTests.java`                                                     | Does `/enchant` reach the ceilings and stop at them? Three cases, **each falsified**. The boundary is the assertion, not the message.                                                                                                                                                                                                                       |
| `gametest/UnenchantCommandTests.java`                                                   | Exercises `/unenchant` on equipment and books, including seal and integrity cleanup; each new case was falsified.                                                                                                                                                                                                                                           |
| `mixin/EnchantCommandMixin.java`                                                        | Redirects the command's `getMaxLevel` to the declared ceiling. **Cannot make the command stricter**, which is why it is safe on every enchantment.                                                                                                                                                                                                          |
| `structure/StructureCurve.java`                                                         | How a room of components becomes numbers. **Two curves, not one** — power diminishes, storage is linear. **Game-free and unit-tested.** Constants are provisional (still-open 11, 13).                                                                                                                                                                      |
| `structure/Obstruction.java`                                                            | How clear the line from altar to component is. Amanatides–Woo voxel walk, both endpoints excluded. **Game-free and unit-tested.**                                                                                                                                                                                                                           |
| `structure/RoomSurvey.java`                                                             | What one scan found, per role: count and effective count. **Game-free and unit-tested**, and it _throws_ if you ask a storage role for power.                                                                                                                                                                                                               |
| `structure/AltarScan.java`                                                              | The only class that reads the world for the structure. **Must never scan every tick** — server callers ask the altar, which caches; the client renderer keeps its own short-lived result.                                                                                                                                                                   |
| `client/StructureTethers.java`                                                          | The in-world diagnostic pulse. Looking at an altar or sneaking near one scans client-side on selection and every 20 ticks while active; power and process dim with obstruction, shelves stay bright. **Its rendered visibility still needs a client-world check.**                                                                                          |
| `structure/SurveyCache.java`                                                            | When a held survey has gone off. **Game-free and unit-tested.** Age is the guarantee, the invalidate signal is only speed — the javadoc says why round that way.                                                                                                                                                                                            |
| `block/AltarBlock.java`                                                                 | The altar, now an `EntityBlock`. `useWithoutItem` opens the panel and writes the survey into the buffer.                                                                                                                                                                                                                                                    |
| `menu/AltarMenu.java`                                                                   | The panel and extraction slot. Primary Shift-click moves into the input except on Storage, where it deposits enchanted books, blank books and ritual reagents; secondary Shift-click atomically files an enchanted book into shelves; a storage-row click withdraws one physical enchanted book. Carries survey, storage, library and saved-view snapshots. |
| `client/screen/AltarScreen.java`                                                        | Room, Book Storage, Extraction and Inscription on four tabbed pages. Storage shows ordinary books, ritual stock and scrollable, clickable enchanted-book tallies. **Ticking is client-side**; ritual verdicts are built from the same inputs the server uses.                                                                                               |
| `client/EnchantmentLookupKey.java`                                                      | Opens the K lookup only after the active screen declines the key and no nested text field is focused, so search bars keep printable input.                                                                                                                                                                                                                  |
| `registry/AeMenus.java`                                                                 | Menu types. `IMenuTypeExtension.create`, because the screen arrives knowing the room.                                                                                                                                                                                                                                                                       |
| `block/AltarBlockEntity.java`                                                           | The altar's cached view of its room, persistent worked item/view state, and the ritual under way. **Ticks only to run a ritual** — the javadoc says what survived of the old no-ticker rule. The ritual rides the update tag, never the save.                                                                                                               |
| `enchant/MendingFiling.java`                                                            | When the seal's Mending can reach a shelf: a book at the seal, a stone and a book for the free removal. **Game-free and unit-tested.**                                                                                                                                                                                                                      |
| `enchant/AeSealStrip.java`                                                              | Still-open 27: the seal files Mending, or leaves it owed for a free removal. **Owed is derived, never stored.** Files before it removes.                                                                                                                                                                                                                    |
| `gametest/SealStripTests.java`                                                          | Filed with room, owed without, paid off free, untouched below the ceiling or on an item unbreakable by other means, and the Extraction tab's button. Seven cases, **each falsified**.                                                                                                                                                                       |
| `enchant/EnchantingTab.java`                                                            | The enchanting page's rules: room power from weighted roles, the premium price, the reroll. **Game-free and unit-tested.** The **one home** for the weights.                                                                                                                                                                                                |
| `enchant/AeEnchantingTable.java`                                                        | Vanilla's own offer functions, in vanilla's order. **Both sides call `offer`** — the client draws every enchantment from the synced seed and cost.                                                                                                                                                                                                          |
| `ritual/EnchantingRite.java`                                                            | The fourth offer as a quick rite: levels as points, essence and lapis in instalments, the offer fixed at the commit, stopped by losing its Brazier.                                                                                                                                                                                                         |
| `gametest/EnchantingTabTests.java`                                                      | Three levels at thirty, five below, lapis from storage, refusal is free, reroll moves the seed, the offer shown is the offer given, a bookshelf is ambience, and the fourth offer: needs a Brazier, is a rite that costs essence, stops without its Brazier, borrows at most one level. Eleven cases, each falsified.                                       |
| `ritual/RitualKind.java`                                                                | The four staged operations and how long each plays out. **Game-free and unit-tested.** Checkpoints every ten ticks; durations provisional.                                                                                                                                                                                                                  |
| `ritual/RitualCost.java`                                                                | A ritual's price in six currencies, and `owedBy` — the running total due by a tick. **Game-free and unit-tested.** Why interruption needs no refund code lives here.                                                                                                                                                                                        |
| `ritual/RitualInterruption.java`                                                        | Why a ritual stopped: the user's two (altar broken, room changed) and the three forced ones.                                                                                                                                                                                                                                                                |
| `ritual/AltarRite.java`                                                                 | One operation cut at its joints: revalidate, consume, complete. Revalidation **is** the operation's own verdict, with what was paid credited back.                                                                                                                                                                                                          |
| `ritual/ActiveRitual.java`                                                              | A ritual in progress — the checkpoint order is the correctness. **Never saved.**                                                                                                                                                                                                                                                                            |
| `ritual/ExtractionRite.java` `OverCapRite.java` `CurseRite.java` `InscriptionRite.java` | The four operations as rites. The two gambles fix their odds at the commit.                                                                                                                                                                                                                                                                                 |
| `ritual/RitualParty.java` / `AeRitualParty.java`                                        | Who pays, receives and is told — found again **by id** at every checkpoint. A seam, for the `Purse` reason.                                                                                                                                                                                                                                                 |
| `gametest/RitualStagingTests.java`                                                      | Pays as it goes, stops on a removed component or a broken altar, completes on an exact balance, draws offerings gradually. Seven cases, **each falsified**.                                                                                                                                                                                                 |
| `registry/AeBlockEntities.java`                                                         | Block entity types. **26.2 has no `BlockEntityType.Builder`.**                                                                                                                                                                                                                                                                                              |
| `client/AetherialEnchantingClient.java`                                                 | `@Mod(dist = CLIENT)`. The client half of registration; a server must never load anything below it.                                                                                                                                                                                                                                                         |
| `client/AeIntegrityDisplay.java`                                                        | The bar geometry the slot bar and the tooltip line share. Colours come from `AeColours`.                                                                                                                                                                                                                                                                    |
| `client/IntegrityBarDecorator.java`                                                     | The bar in the slot, one row under the durability bar. §41 of the API notes has the geometry.                                                                                                                                                                                                                                                               |
| `client/IntegrityTooltip.java`                                                          | The exact figure on the tooltip, red at zero.                                                                                                                                                                                                                                                                                                               |
| `data/AeDataGeneration.java`                                                            | The split `GatherDataEvent` entry point. Client and server halves are separate runs.                                                                                                                                                                                                                                                                        |
| `data/AeModels.java`                                                                    | Empty `ModelProvider`. Exists so the first item cannot be given a hand-written JSON.                                                                                                                                                                                                                                                                        |

**And the altar has an enchanting page** (§17, 2026-09-24): vanilla's table, with the room as its bookshelves.
Vanilla's own `getEnchantmentCost` and `selectEnchantment` in vanilla's order, from the player's own seed — so an
offer is one the table would have made. **No level requirement, a two-level premium instead** (top offer 3 at level
30, 5 below), a **3-lapis reroll** that moves the seed as enchanting does, lapis from a well that **falls back to
ritual storage**, and **every enchantment an offer gives is shown**. Power is 0 to 15 from **weighted roles** — a
vanilla bookshelf one, the mod's blocks two or three — and **vanilla bookshelves are now ambience**, by
`#minecraft:enchantment_power_provider`, so they help rituals too. Only costs and the seed are synced (the seed in
two halves: a data slot is a `short`); the client computes the lists with the server's function. **A fourth offer**,
the altar's own: rolled as if past fifteen bookshelves (a full room asks 40), it **can raise one enchantment a level
past the cap**, needs a Brazier, costs 4 levels + 4 lapis on the same premium rule **plus essence**, and plays out
as a **quick staged rite** (`EnchantingRite`, two seconds) — the user's answers. The first three stay instant, like
the table. The lapis well now lives in the altar so the rite can draw on it after the screen closes. The tab icon
is a placeholder.

**And the seal takes Mending with it** — still-open 27, answered branch by branch by the user (2026-09-24).
Only on the step that writes the seal, never on the steps below it. With room, Mending is filed into the shelves
there and then, **spending a blank book**; without room or a book, it **stays on the item, owed and inactive** —
inactive by construction, since vanilla's Mending only repairs a damaged item and an unbreakable one never is —
and comes off later **for free** (no essence, no experience) from a zero-cost row in the Extraction tab, into a
shelf. **The free removal needs an Unbinding Stone and a blank book** — the user's correction to a first version
that asked for neither; `MendingFiling` holds both rules, game-free. **Owed is derived, never stored**: sealed by
the altar and still carrying Mending. The removal is instant (nothing to stage: no price, no roll). **Files, then
spends the book, then removes**, so a shelf or a book that vanished in between can never lose it. The Inscription page says which of the two will happen before the commit. Seven
gametests, each falsified; the menu case uses `makeMockServerPlayerInLevel`, deprecated for removal at 26.2, because
the path ends in an action-bar line a connectionless mock cannot be sent.

**And §3's staging is built, for all four operations** (2026-09-24): a commit closes the screen and the ritual
plays out at the altar over seconds, server-authoritative, with the client drawing it from one synced start tick.
The three answers are the user's — **the price is paid in instalments**, **an interruption refunds what was not
yet used**, and **only breaking the altar or removing a required component interrupts** (not walking away, not
taking damage). **Nothing refunds anything**: what was not yet used was never taken, which is why instalments beat
taking the price up front and handing back a remainder — a refund path has to run on every way a ritual can end,
including a chunk unloading, and an untaken instalment cannot fail to come back. **"Required" is the operation's
own verdict, asked again every checkpoint against a fresh scan** with what was paid credited back to the pockets
and the pedestals — so there is no second list of what counts, and the exact-balance gametest is the one that
proves the credit. Every operation's `perform` was split into the payment and a `complete`, so the instant path
the older suites test is the same verdict and the same write the ritual runs. **The two gambles roll at the end
against odds fixed at the commit.** The curse's shelf is no longer reserved before the stake: that guard was
unreachable on one tick and became a duplication hazard over several (a broken shelf would drop the reserved
curse as a book while it was still on the helmet). **Ambience does not make rituals faster yet** — still-open 15.
**Nothing of the staging has been seen in a client**: the rise and spin, the light streams, the end bursts.

Also **the altar as a real block**, which is what §2 said was missing: `AltarScan` could survey a room from the
day it was written and had **no caller**, because the spec requires the aggregate to be cached and there was
nowhere to keep a cache. There is now — `AltarBlockEntity`. **It saves nothing it can derive**, and it ticks only
to run a §3 ritual (an idle altar's tick returns on its first line — see below): a survey
is derived from blocks that are themselves saved, so persisting it would be persisting a cache, and a cache
restored from disk is one that can be wrong at the worst moment.

**§2's invalidation rule turned out to be undeliverable and the spec was corrected rather than approximated.**
It said the aggregate is "invalidated by block updates inside the radius"; at 26.2 there is **no hook on
`Level.setBlock`**, only `BreakBlockEvent`, `EntityPlaceEvent`, `PistonEvent` and `ExplosionEvent` — so a
command, a falling block or another mod's builder would leave the cache confidently wrong forever. Staleness is
therefore bounded by **age**, which nothing can bypass, with `invalidateSurvey()` on top for callers that know
something changed. **The age is the correctness guarantee; the signal is only responsiveness.** The signal is
not wired to those events yet. The GUI reads a fresh survey on open and the client tethers refresh their own
scan within 20 ticks while active, so neither currently calls `invalidateSurvey()`.

Three gametests cover it, each falsified: disabling the cache fails exactly _is cached between asks_, making
`invalidateSurvey` a no-op fails exactly the other two, and making the scan find nothing fails those same two —
which is what separates "the plumbing works" from "the scan works". **Every assertion is on a delta**, because
the radius is 8 and the gametest runner lays structures close enough that one test's altar sees another test's
blocks. This is also `AltarScan`'s first coverage of any kind.

And **the altar's permission rule**, which is what the survey was for. `UpgradeVerdict` answers "will you raise
this, here" with a **reason** rather than a boolean — `OverCapWriter` already had the boolean, and a GUI cannot
show one. **The precedence between the refusals is the whole of the class**, because several are true at once
for almost every failing item and the surface shows one sentence: _what is true of the item before what is true
of the room_, since only the second kind sounds like a promise. **`AT_CEILING` beats `NEEDS_BRAZIER`** — both
hold for a maxed Sharpness in a bare room, and "build a Brazier" would be a lie there. `AltarUpgrade` gathers
the facts and is the first consumer of a `RoomSurvey`, because §14's _anything that can backlash needs a
Brazier_ is a fact about the room. **The Brazier is tested against the raised level, never the current one** —
this operation is what turns a safe at-cap enchantment into a dangerous over-cap one.

**Neither the cost nor the widening and coexistence gates are there.** The cost needs a tome item, an essence
pool and still-open 28, none of which exist. `AeWidenings` and `AeCoexistence` stay unreached on purpose: both
are about _applying_ an enchantment an item does not have, and raising a level cannot change what an item
carries — a check that can never fail is one nobody maintains.

And **the altar opens**, which is the first surface of this mod a player can actually stand in front of.
§2's **structure panel**: one line per role, how many the room has, and — the line the screen exists for —
**what obstruction has cost them**, in the mod's violet. §2 calls this feedback mandatory rather than a nicety
and says why: free placement has no "pattern complete" moment and dimming is invisible, so a player who walls a
Brazier in would conclude the mod was broken rather than that their architecture had a price.

**No slots, not even the player's inventory** — §3's ritual surface needs a tome item and a cost, and a row of
slots under a read-only panel would be furniture implying an interaction that is not there. **No panel
texture** either: inventing a GUI sheet before the blocks have a look would be deciding the art style from the
least important surface, so it is three fills and two bevel lines.

**The survey is a snapshot taken when the screen opens and is not live.** Stated rather than hidden. It rides
the menu's extra-data buffer, which costs the mod _no networking subsystem at all_; live updates need a
payload, a handler and a cadence, and the ritual GUI will need those anyway. Build something, reopen the
screen. The survey is **rebuilt client-side rather than pre-formatted**, so `RoomSurvey`'s own arithmetic is the
single source of truth for both sides.

**A role the room has none of gets a second line naming what it would unlock** — no extraction, no library, no
curse purging. That is §14's own table, not an invention; only the _order_ components should be built in is
open (still-open 30), so the panel answers _what do I not have yet_ without answering _what should I build
next_, which is the line it would have to make up. Only absent roles carry it — six reminders would bury the
figures the screen exists for — so **the panel is a different height per room**, computed before the
constructor runs because `imageHeight` is final.

**The survey is written from the menu, not taken again for the buffer.** `ServerPlayer.openMenu` calls
`createMenu` _first_ and the extra-data writer second, so a block that scanned for the buffer would take a
second, later reading — one more full scan per open, and two answers whose agreement depended on callback
order. NeoForge's `writeClientSideData` is handed the menu, so there is one survey per open.

**Confirmed in a live client**, 2026-09-21: the altar opens, a bare room lists every role with what it is
going without, placing components raises the counts on reopen, and a walled-off component reads as
`2 (1.5 after walls)` in violet. The blocks carry placeholder textures now, so the roster can be told apart
while testing this.

**Opening the altar always rescans**, whatever the cache holds. A question a person asked is never answered
from a cache: open the panel, notice a Brazier missing, place it, open again — both opens land inside one cache
window, and a panel disagreeing with the block you are standing next to is worse than no panel. The cache is
still for repeated _machine_ asks, which is what it was always for.

Three gametests cover it, all falsified: swapping the two wire fields fails the round-trip, dropping the length
prefix on an empty survey fails the bare-altar case with a buffer underrun, and serving `surveyForOpening` from
the cache fails the staleness case. `imageWidth` and
`imageHeight` are **`final`** at 26.2 — that and the rest of the screen findings are in `docs/API-NOTES-26.2.md`.

Also **§9's three utility powers** — vein mining, auto-smelt and soulbound. Vein mining and auto-smelt reuse
Fortune's row, `CONSUME_DROP` on a block break, so neither needed a new consequence; soulbound could not,
because it has **no use to roll on**, which is why `BacklashAction.ON_DEATH` exists. Its backlash is the user's
rule: the item comes back **damaged and at zero integrity** rather than lost, since losing it would be the only
row in §7's table that punishes a player for _owning_ an enchantment.

**Both mining powers are gated on `aetherial:ores`** (shipping as `#c:ores`, so modded ores join by
convention). Without it a vein-mining shovel quarried gravel and auto-smelt turned every cobble into stone.
**Vein reach doubles per level** — 8, 16, 32 — as `2^(level+2)`, clamped so a command-granted level keeps
scaling instead of overflowing. **Shift suppresses the vein**, which is the escape hatch an always-on
enchantment needs. Auto-smelt **pays the smelting experience**, using vanilla's own floor-plus-fraction
formula; it was paying none.

Four findings from play rather than from tests, all since fixed: the mining slip's **cooldown blocks nothing**
(item cooldowns gate the _use_ path only, so on a pickaxe it is a hotbar sweep — kept as the tell, with a
hidden one-second mining fatigue at amplifier 2 and a durability chip as the real cost); auto-smelt's missing
experience; both powers applying to every block; and the vein not being suppressible. **A slip never breaks the
tool** — `SlipCost` holds that clamp, game-free and swept across every durability.

**Confirmed in a live client**, 2026-09-21, including soulbound's death and respawn cycle — the one path with
no automated coverage at all, because a gametest cannot press respawn.

Two tests here passed for the wrong reason before being tightened, which is worth remembering: the drop
assertions used a box wide enough to count the _neighbouring gametest's_ items, and the overflow case asserted
`> 0` while the buggy clamp returned 2 for `Integer.MAX_VALUE` — Java masks a negative shift distance to five
bits, so the enchantment got weaker the more absurd the level.

Also **the essence bank**, §10's upkeep resource and the first thing in the mod that belongs to the _player_
rather than to an item or a block. A **per-player data attachment** — persisted, `copyOnDeath`, and **synced to
its owner alone**. That last word is the trap: NeoForge's one-argument `sync(StreamCodec)` sends to everyone who
receives the holding object, which for a player attachment means every other player watching them, so the
convenient overload would broadcast a private balance across a server. The predicate overload narrows it. What
the sync buys is that `setData` re-syncs by itself, so the bank needs **no payload, no handler and no cadence** —
which is why the altar's essence figure is **live** where its structure survey is a snapshot, and that asymmetry
is written on both surfaces rather than hidden.

**Spending is all-or-nothing, and that is the one place essence deliberately disagrees with integrity.** A pool
drains and reports what it gave; a _price_ is paid or the ritual does not happen, and a partial payment would
leave the altar deciding what half a ritual means. `Essence.spend` returns an `Optional` so a caller that
ignores a refusal performs a free ritual rather than an underpaid one — the failure worth making unreachable by
accident. **No cap**, because §10 gives none, but `gain` saturates at `Integer.MAX_VALUE`: plain `+` wraps
negative, the compact constructor would clamp that to zero, and a bank that empties itself is a bug a player
quits over rather than reports.

**Essence is a second experience bar** (settled 2026-09-21), which replaced the silent balance it started as.
Points are storage; **levels are the interface**, on vanilla's own curve — mirrored deliberately, because a
player already knows how fast that bar moves. `EssenceLevels` is game-free and checked against vanilla's
published totals (352 / 394 / 1628), so a drift there means essence has stopped being a second xp bar. **Only
the total is stored**: three fields updated by different paths eventually disagree, one derived number cannot.

**It drops and you walk over it.** A kill scatters **motes**, split into several rather than one, because the
size of a scatter is the only feedback about how much was gained or lost. **`EssenceOrb` is not an
`ExperienceOrb` subclass**, and that is correctness rather than taste: vanilla's merging is `private`, cannot be
overridden, and matches on `EntityTypeTest.forClass(ExperienceOrb.class)` — so a subclass would merge with
vanilla orbs and quietly turn one resource into the other. The physics are written out instead, with no merging
at all, which is why `award` splits by a cap.

**A tank bottom-right**, vertical, always drawn. Vertical so it is never mistaken for the xp bar; always drawn
because an empty tank is how a player learns the resource exists, and the mod has no other permanent surface.
The renderer reuses **vanilla's orb texture in the mod's violet** — no new art before the blocks have a look,
the same rule `AltarScreen` follows.

**Death costs it**, seven a level capped at a hundred, scattered as motes; **the rest is lost.** That reversed
`copyOnDeath`, which was right for a hidden balance and wrong for a bar — so the default became "lose it" and
the exceptions became explicit, and they are vanilla's: returning from the End, and `keepInventory`.

**Essence comes from kills**, the first of the three sources the user named — the others being the magician's
trades and an experience-to-essence ritual, both behind subsystems that do not exist. The rate **rides vanilla's
own experience number** rather than a per-mob table of ours, so a chicken is worth almost nothing and a boss a
great deal with nothing for this mod to maintain, and §10's _renewable, never dead-ending_ falls out by
construction. **Nothing is taken from the player's xp.** **Killing a player scatters nothing.** The fraction is
paid as a **chance rather than floored** — at a quarter-point each a chicken is worth less than one whole
essence, and flooring would pay nothing forever for every small mob.

**What is not covered by a test, and why.** Pickup, the death scatter and the respawn rules all write the synced
essence attachment through a `ServerPlayer` — and the only server player a gametest can build has a null
`connection`, so NeoForge's own sync path throws on it. The scatter arithmetic is gametested and falsified; the
rest are test rows. `docs/API-NOTES-26.2.md` carries the trap.

Two gametests, both falsified — unregistering the attachment fails exactly those two, and weakening
`canAfford` from `>=` to `>` fails exactly the boundary case in each of the gametest and the unit tests.
**The write half is not gametested and the reason is a real 26.2 trap**: `makeMockServerPlayer` returns a
`ServerPlayer` with a null `connection`, and `AttachmentSync.syncUpdate` dereferences it, so a synced write on a
mock throws. `docs/API-NOTES-26.2.md` carries the whole of it. **Persistence across a save and `copyOnDeath`
across a respawn are untested** — both need a real player through a real disconnect or death, so they are test
rows, not claims.

Also **§14's depth gate**, which is the idea the whole component roster is built around and had no
implementation: _Brazier count gates over-cap depth_, so the room is the progression and a player's power reads
from the doorway. `StructureCurve.steps` was already exactly this function — its javadoc has said "levels past
the cap" since it was written — and had no caller, so this is wiring rather than arithmetic. One Brazier reaches
one level past the cap, four reach two, nine reach three.

**It is a second Brazier rule, not a stronger form of the first**, and that is the part worth keeping straight.
`NEEDS_BRAZIER` is _presence_ — §14's "anything that can backlash needs a Brazier", because the Brazier is the
only way to refill integrity. `NEEDS_MORE_BRAZIERS` is _power_, which obstruction dims. A Brazier walled in on
every side answers the first and fails the second, and that player owns the Brazier they would otherwise be told
to go and build, so they hear about their walls instead. Presence is asked first, because a bare room should get
the simpler sentence. **Both are measured against the level being created**, never the current one.

The old property test for "the room can only change one verdict" **predicted this exact change and said the
precedence would have to be re-decided rather than assumed** — it was, and it came out the same: item facts
before room facts. Both new tests were falsified: removing the gate fails exactly the three depth cases, and
gating the _current_ level instead of the raised one fails the same three.

The panel carries it as an `over-cap reach +N` line under the Brazier row, because the curve diminishes and
nobody derives "four reach two" from a count. **`AltarUpgrade` still has no caller** — the ritual GUI that would
ask it does not exist — so the gate is built and unconsumed, exactly as the permission rule already was.

Also **§4's library, as far as it can honestly go**: `Library` is a counted multiset of (enchantment, level),
game-free and unit-tested, with **capacity passed in rather than stored** — capacity is derived from the room's
shelves through `StructureCurve.capacity`, and a stored copy would be a cache of something already saved, which
is the mistake `AltarBlockEntity` refuses to make with the survey. **Two identical Sharpness V are one row
reading ×2**, which is what makes shelves hold _books_ the way §14 says. **Level is identity, not quantity** —
nothing merges two IVs into a V, because §1 is transfer and §5 is lossless. **A library over capacity is legal**:
a capacity-rule change keeps everything and only refuses to take more. Physically breaking a shelf instead
returns that shelf's contents as enchanted-book drops. Add and remove both refuse rather than clamp, for the same reason
`Essence.spend` does — there is no storing half a book, and a caller that ignored a partial result would consume
the player's item and file nothing.

**The books are in the shelves; the altar is only the surface** (settled 2026-09-21). A library room is a place
you go to, its capacity is its own shelves, and what is filed there stays there — so **breaking an altar does
nothing to a player's books**, because the altar never held them. §4's comparison to the essence pool is about
storage being a _system_ rather than a container, not about where it lives; essence went the other way, because
capacity is a fact about a room in a way a bank balance is not.

**This corrects a first attempt that stored the library on `AltarBlockEntity`**, and the mistake is worth
recording because it read as reasonable: the altar already held the survey, so it looked like the natural home.
It was wrong twice — it made the shelf a counter rather than a container, and it left every filed book hostage to
one block a player might mine by accident. `ShelfBlockEntity` is the home now, and it is **the only component
block with a block entity**, because it is the only one whose job is to hold something rather than to exist and
be counted.

That also makes §14's linear-capacity rule a **description rather than a formula**: a room holds what its
shelves hold. **Books per shelf is 16**, provisional, chosen legible rather than tuned — §14's argument is that a
player can count shelves and know their capacity, and 17 would satisfy the arithmetic while defeating the point.
Each shelf enforces the limit itself, so the room's total stays honest with nobody adding shelves up.

**`AltarBlockEntity` saves nothing again, and is pure derivation.** The survey is still uncached-to-disk for its
original reason, and the library is no longer the counter-example it briefly looked like. `AltarScan.componentsOf`
is new and exists only for this: every other question about a room is _how many_, but books have to be
**addressed**, not tallied. The shelf list is deliberately **not cached** — a stale position is a shelf that has
since been mined, and positions are cheap to find and expensive to be wrong about.

**One book goes on one shelf**, filed into the first with room in the scan's stable order. Not spread evenly: a
player's books fill the same shelves in the same order every time, so breaking one returns a predictable group
instead of a scattering of everything they own. `setLibrary` exists rather than a bare field purely so `setChanged`
cannot be forgotten — shelves correct in memory and empty after a restart would look like shelves eating books at
random.

**The codec is lenient row by row on purpose.** A strict one fails the whole list on one bad entry, and a failed
decode reaches the block entity as "nothing stored", which is indistinguishable from an altar that never held
anything — the contents gone, to protect the player from one malformed row. §6's conservation rule makes that
trade obvious in one direction, and the third gametest holds the decision in place.

**Two process notes worth keeping.** The storage tests first drove the codec directly, passed, and proved
almost nothing: deleting the block entity's `loadAdditional` left them all green. They now go through
`saveCustomOnly`/`loadCustomOnly` — the public `final` pair that routes through the protected overrides — and
that falsification fails exactly two of the three. And the lenient-row test initially asserted the wrong row:
`Library` keeps its contents sorted, so `aetherial:siphon` is row 0, not the entry added first. Both rows are
now derived from the library itself.

**Breaking a shelf mints every stored entry back into a physical enchanted-book drop.** A book is §4's
transport format, and this preserves enchantment substance while making the shelf safe to relocate. A falsified
gametest requires duplicate entries to produce the same number of physical books.

The over-cap half rests on four sections of the workspace API notes rather than on anything in this repo:

- **§36** — enchantment levels are not clamped to `max_level`; only the generation paths respect it.
- **§37** — the census of which vanilla enchantments genuinely keep scaling past the cap. Read it before adding
  a ceiling for one. Three flatline modes, and `Lookup` is not the one that bites.
- **§38** — how a mod's own datapack registry is declared, and where its JSON actually lives.
- **§39** — `supported_items` is a generation gate too, so the altar may place an enchantment on an item vanilla
  refuses. `slots` is enforced, but only for the _worn-item_ half of the effects.
- **`docs/API-NOTES-26.2.md`** — `DataComponents.UNBREAKABLE` is a `Unit` at 26.2, and nothing records who set it. The reason the
  seal needs a marker component of its own.
- **§40** — `exclusive_set` is the third generation gate, so the altar may combine enchantments vanilla keeps
  apart. Also carries the table that ties all three together.

**The rule the four sections add up to, and the one worth memorising:** everything in an enchantment definition
that sounds like a restriction — `max_level`, `supported_items`, `exclusive_set` — describes how vanilla _hands
the enchantment out_. A mod writing the component is not handing it out, so none of it binds. What binds is
`slots` (worn-item effects only) and the effect values themselves. **The game will run any enchantment on any
item at any level in any combination; the restraint has to come from this mod's design.**

That is why the three datapack registries are curated by hand rather than by a rule, and why §37's census is
the section to read before promising anything: _legal_ and _functional_ are different questions everywhere here.

Class prefix is `Ae`. Not `AE` — in this corner of modding that reads as Applied Energistics.

## Altar repair (2026-09-26)

The Repair tab quotes and performs durability repair for any damaged item. Phantom Mantle chestplates expose a
separate wing pool, repaired with phantom membranes. A pedestal supplies vanilla repair ingredients; if an item
has no repair ingredient, a matching item can be sacrificed. The quote uses available materials up to full
repair, charges one essence point per 32 durability restored (rounded up), and spends no XP. The server fixes the
chosen pedestal stacks and essence price at commit, checks them at each ritual checkpoint, draws essence over
time, then consumes materials and repairs at completion. The item stack itself retains enchantments, components,
and any Phantom bond. The rate is provisional; rendered layout and live ritual behavior still need a client.

The open menu reuses its pedestal-position snapshot when refreshing the quote, reading offerings from those
block entities; server commit and ritual checkpoints scan the room again. This avoids a radius scan each screen
frame while keeping the server's material checks authoritative.

## Aim Assist (2026-09-29)

Cellar `f0aa0639` is built as a three-level bow and crossbow arrow enchantment. The shared target
selector reads current player rotation, checks living entities against a visible cone with a 32-block
base range plus 4 blocks per Power level on the firing weapon, and
scores the nearest point of each hitbox to the sight line. `Projectile.applyOnProjectileSpawned` locks
once after vanilla has shot and added each arrow; fireworks never enter that path. Each arrow carries
its target UUID, runtime entity id, enchantment level and ballistic-handoff flag in `AIM_ASSIST_LOCK`.
The UUID, level and handoff flag save;
the id syncs to the shooter for the client outline. Vanilla arrow synced data rejects fields from a
mixin, so the attachment is required here. `AbstractArrow.tick` turns the velocity before vanilla
moves the arrow. Direct flight uses the level's 2° / 4° / 6° cap. A blocked direct route triggers a
fresh, bounded 3D A\* search every tick over cells large enough for the arrow's collision box; ray
checks smooth the next waypoint and prevent a segment cutting through a wall. Detours permit a 90°
turn and slow for short segments; an imminent block collision permits a full evasive turn. The search
caps at 2048 expanded cells and 12 blocks outside the start-target bounds to limit trapped arrows'
server cost. Guidance stops permanently within six blocks of the target's hitbox, leaving the final
approach to vanilla ballistics while retaining the shooter's outline. When no route is found, vanilla collision remains decisive. Target and block impacts
clear the lock. The shooter-only client checks the
preview while aiming and the synced lock on any of its flying arrows. Outline rendering uses vanilla's
glowing-outline path without putting a potion effect or a public glowing flag on the target.

Aim Assist declares base backlash timing and an `AIM_ASSIST_LOST` projectile consequence. The existing
`ArrowLooseEvent` roll happens once before a bow shot or crossbow volley and spends integrity on the real
held weapon. `AeAimAssistShot` carries that result to each spawned arrow in the same server tick. Its
failure withholds the lock but leaves the shot and ammunition use intact; other projectile backlash
firings still cancel the shot. Firework-only crossbow volleys exclude this arrow-only consequence.
Base timing also subjects applying Aim Assist to the altar's Brazier requirement.

`AimAssistMathTest` checks all three cone and turn limits, speed preservation, Power range, and a
directly opposite target. `AimAssistPathfinderTest` checks opening routes and changed blocks. Seven
gametests cover bow and crossbow launch, turning, Power on both weapons, cover, wall replanning,
terrain release, ballistic handoff and save/load, and base backlash at every Aim Assist level on bows
and crossbows without affecting fireworks. Client
appearance and multiplayer visibility still need a live-client check.

## Bubblestream (2026-09-29)

Cellar `502d00d8`: a single-level bow and crossbow arrow enchantment. Fired arrows carry a synced,
saved attachment because vanilla does not sync their firing weapon to clients. Its water inertia uses
the ordinary `0.99` air factor rather than `0.6`; vanilla already emits underwater bubble particles.
No backlash, ceiling or enchanting-table tag is registered. A gametest exercises bow and crossbow
launch, water drag, a plain-arrow comparison and save/load. Client particle appearance still needs a
live-client check.

## Autoloader (2026-09-29)

Cellar `405f13c3`: a crossbow stack component stores automatic reload stage and remaining ticks.
`CrossbowItem.performShooting` queues a reload after a charged shot; successful manual loading clears
the chain. A server player tick advances it, with level I limited to a held crossbow and level II
continuing in inventory. The reload uses vanilla `ProjectileWeaponItem.draw`, so arrow consumption,
creative mode, and Multishot follow the normal crossbow rules. The component persists across saves.
Seven gametests cover stage timing, ammo use, held-only level I, inventory level II, chains whose extra
shots wait in the hand, a manual charge racing the countdown in both orders, and the held stack across a
countdown tick.

**Endless chains (fixed 2026-09-30).** The player tick cleared the state from any charged crossbow,
including on the tick straight after its own automatic load. The stage was gone before the shot, so
`afterShot` took every automatic shot for a fresh one and queued stage one again: at both levels each
extra shot queued another for as long as arrows lasted. The first gametests fired on the tick of the
load and so never let a player tick run over the loaded crossbow. The state now survives an automatic
load (countdown at zero) until the shot. A charged crossbow with time still on its countdown was loaded
some other way and still has the state cleared. Both rules, and the stage step a shot takes, live in the
game-free `AutoLoaderState` with unit tests. Known limit: a load by a command or another mod while
the countdown waits at zero for arrows is taken for the chain's own load.

**Manual charge during a countdown.** Whichever load finishes first is the only one. An automatic load
that lands under a manual charge makes vanilla's `onUseTick` skip its own load, because it loads only an
uncharged crossbow; the shot then counts as the chain's extra shot. A manual charge that finishes first
loads through `tryLoadProjectiles`, whose hook ends the chain, with the player tick's mid-countdown clear
as a second guard behind it. The gametests step the use through a `Player` subclass that calls the
protected `LivingEntity.updateUsingItem`, since the private `updatingUsingItem` is out of reach and a
mock player is never ticked.

**Held crossbow re-equipping every tick (fixed 2026-09-30; the cause is read from client code, not
seen).** The countdown rewrites `autoloader_state` on the stack every server tick. The component had no
stream codec of its own but is synced anyway, through the builder's fallback to one derived from the
codec, so the client received a changed held stack every tick. The hand renderer keeps a held item in
place only when the stacks match ignoring `ignoreSwapAnimation` components, and NeoForge's default
re-equip test is stack identity, so the crossbow would sit lowered out of view for the whole passive
reload: the likely glitch in "autoloader glitches when player is also trying to charge the crossbow".
The use itself carries on, because `canContinueUsing` defaults to `isSameItem`. The component now carries
`ignoreSwapAnimation()`. A gametest asserts the renderer's own predicate across a countdown tick at both
levels; the dip, and its absence, still need a client. The automatic load and the shot still change
`charged_projectiles`, as vanilla's own load and shot do, so by reading they may still swap once each.

Storing a deadline instead of a per-tick countdown would stop the writes altogether, and lost as the
larger change: it would have to rebuild level I's pause while the crossbow is not held and level II's
count only while it is in the player's inventory, both of which a game-time deadline runs straight
through.

## Recall (2026-09-29)

Cellar `4966bf56`: launch stores enchantment level and one-roll state as a saved arrow attachment
only when vanilla pickup mode is `ALLOWED`, which excludes Infinity and free Multishot projectiles.
Living-entity collision marks a hit before vanilla may discard the arrow. Block impact or discard
rolls once at 25% per level. The original pickup item preserves tipped and spectral arrow types;
leftover ammo drops at the shooter if inventory insertion fails. Two gametests cover both weapons,
unconsumed arrows, saved state, one-roll behavior and full-inventory drops.

## Pearlshot (2026-09-29)

Cellar `42e7481f`: a bow draw wrapper keeps the required arrow unconsumed, while the normal
`ProjectileWeaponItem.shoot` path creates a thrown pearl instead of an arrow. Vanilla bow velocity,
durability, sound and shot event still run. A charged crossbow shoots its normal projectiles and adds
one pearl at the same power. Two gametests check bow and crossbow behavior, ammo use and launch speed.
Landmark's future preview must use the pearl trajectory for this combination.

**Fix, 2026-09-29: no pearl from the bow, and the pearl thrown by hand instead.** The user reported that
a Pearlshot bow did not fire the pearl, and that crouching with the pearl in the offhand threw it instead
of drawing the bow. Two causes, read from the 26.2 sources. First, `AePearlshot.hasArrow` scanned only
the inventory for `#minecraft:arrows`, so a creative player with no arrows was refused, though every
vanilla bow draws in creative (`BowItem.use` skips its `FAIL` when `hasInfiniteMaterials()`, and
`Player.getProjectile` returns `getDefaultCreativeAmmo` when `abilities.instabuild`). Second, the refusal
answered `FAIL`, and `Minecraft.startUseItem` tries the main hand then the offhand, stopping only on a
`Success`: the refused click passed to the offhand and `EnderpearlItem.use` threw the pearl. Both halves of
the report fit a creative test with no arrows; in survival the second half happens whenever the player is
out of arrows. That is an inference from the sources, not a reproduction in a client.

The fix: `hasArrow` returns true for infinite materials, which the click guard, the release guard and
`LandmarkPreview.bowSpeed` all read, so Landmark's marker still agrees with what the bow fires. An armed bow
with no arrow now answers `CONSUME`, a `Success` with `SwingSource.NONE` that starts no draw, so the client's
hand loop stops at the bow and the pearl stays in the offhand. Known cost, read from the sources and not
seen in a client: every `Success` makes `startUseItem` call `itemInHandRenderer.itemUsed`, so the bow does
its re-equip dip on that click, and every four ticks while use is held. On the server,
`ServerPlayerGameMode.useItem` resends the inventory menu because the player is not using an item.

The first build's gametest had asserted that a creative player with no arrows could _not_ fire, and that
assertion never tested anything: `GameTestHelper.makeMockPlayer(GameType.CREATIVE)` only overrides
`gameMode()` and never runs `updatePlayerAbilities`, so the mock had no `instabuild`, no creative ammo from
`getProjectile`, and vanilla refused the release before the mixin was reached. `PearlshotTests.shooter` now
sets the abilities for its game type. Two gametests were added, both calling the bow's `use` for the first
time. `pearlshot_creative_bow_fires_pearl_without_arrows`: a creative player with no arrows draws, a full
draw launches one pearl at speed 3.0 and no arrow, and the pearl is kept. It failed when the creative branch
was removed (the click answered `CONSUME` without drawing), when the release guard alone went back to an
inventory-only check (nothing fired), when `AePearlshot.create` always spent the pearl, and when the
abilities setup was removed (its own precondition check). `pearlshot_bow_without_arrow_keeps_click_from_offhand_pearl`
runs `startUseItem`'s hand loop by hand over `ItemStack.use` on a survival player with no arrows: the bow
must answer a `Success` without drawing, with both pearls still in hand and none thrown; then, given an arrow,
the same click must draw without spending anything. With `FAIL` restored it failed with "bow answered
Fail[], drawing false, pearls in hand 1, pearls thrown 1", which is the reported symptom; with the guard
firing even when an arrow is present, its second half failed. The loop is a model of client code, so
whether a real client's click now stays with the bow, and how the dip looks, still needs a live-client check.

## Ricochet (2026-09-29)

Cellar `70ab8ecd`: launch stores a saved bounce budget on each arrow. Impact hooks capture velocity
before vanilla changes it, then spawn a successor arrow toward the nearest visible living target
within 12 blocks. The successor copies ammo type, pickup mode, critical flag and base damage;
the bounce budget decrements and persists across the chain. Recall state transfers to the successor
without rolling at the intermediate block impact. Four gametests cover bow and crossbow launch,
damage and speed, budget exhaustion, and real block and mob collisions.

## Landmark (2026-09-29)

Cellar `b2c25abf`: `LandmarkPreview` predicts the impact in `ExtractLevelRenderStateEvent` and draws a
half-block marker in `SubmitCustomGeometryEvent`. The point lives only in that frame's render state,
which the game clears every frame, so the marker follows the crosshair and the draw and is gone on the
frame after the shot; nothing is stored or sent. The bow marker appears once the draw would fire (power
0.1, the third tick) and uses the whole held ticks with Pullback's multiplier, pearls included. A
crossbow is previewed while charging (with the ammo `getProjectile` would load) and while charged; a load
with no arrow shows nothing, and a firework in the load uses the 1.6 volley speed.

The path line (2026-09-30, the user's "add a line going with the arrows path not just the hit place"):
`LandmarkPrediction.predict` returns a `Trajectory(LandmarkPath path, Vec3 impact)` from the one flight — the
spawn point, the position after every tick flown clear, then the impact — so the preview still predicts once
per frame. `LandmarkPath` is game-free flat doubles; `beyond(distance)` trims its start at a straight-line
distance from the launch point, clipping the crossing segment rather than dropping it, keeping everything after
the first crossing (a lob falling back past its archer keeps its descent), and returning null when nothing
drawable is left. The preview trims at `PATH_START_DISTANCE` = 2 blocks, because the shot leaves from 0.1 under
the eye along the crosshair and its first stretch would otherwise sweep up from the bottom of the screen into
the crosshair; a shot striking inside 2 blocks shows the marker alone. The trimmed path rides on the render
state under its own `ContextKey`, set only when there is an impact, so everything that hides the marker (no
impact, unloaded chunks, the cost guard, fireworks, F1, a screen) hides the line too. It is drawn with
`submitCustomGeometry(pose, RenderTypes.lines(), …)`, written vertex for vertex as `ShapeOutlineFeatureRenderer`
writes an outline — two vertices a segment, each with the colour, the segment's unit direction as its normal
and the block outline's width — in the marker's violet at first (see below for white and dashes); a zero-length
segment is skipped.

White dashes (2026-09-30, the user's "make the line and landing point white and dashed so it looks more curved
right now it appears like a straight line"): in first person the arc lies in a vertical plane that passes almost
through the eye — the shot leaves 0.1 under it along the crosshair — and a curve in a plane through the eye always
projects to a straight line on screen, so the solid line could never look curved from there. Dashes of a constant
length _in world space_ supply the missing depth cue — near dashes long on screen, far ones short, the gaps closing
with distance — so the line reads as receding and falling. Screen-constant dashes would carry no depth and were never
an option. The game-free `LandmarkDashes.along(path, dash, gap, sink)` cuts the trimmed path by arc length: dash `k`
covers `[k(dash + gap), k(dash + gap) + dash]` (bounds from the index, so rounding does not accumulate), the phase is
anchored at the trimmed line's first point (the 2-block start) so the near dashes hold still while aiming instead of
crawling, a dash crossing a tick boundary is handed over as one piece per segment meeting exactly on the point, and a
dash still running at the end is cut exactly on the impact. A path ending inside a gap ends with the dash before it,
up to one gap (1.5) short of the impact — a consequence of anchoring at the start, which was preferred to anchoring
at the impact because the whole pattern would then crawl along the line with every twitch of the aim. Zero-length
segments are passed over without breaking the pattern and no piece of no length is handed over; the renderer keeps
its zero-length guard for slivers that round to one point once camera-relative. The pieces are streamed into a sink
from inside the `submitCustomGeometry` callback and written straight into the vertex buffer, so nothing is allocated
per dash or per vertex. The dash and gap — `PATH_DASH` 0.5 and `PATH_GAP` 1.5 blocks — are provisional tuning.

Wider gaps (2026-09-30, the user's "bigger gap, a lot bigger gap"): the first gap, 0.3, read as nearly solid in a
live client — in the user's screenshot the dashed path looked almost like a solid dotted line. `PATH_GAP` went from
0.3 to 1.5, three times the dash; `PATH_DASH` stays 0.5 and the marker's dashes are unchanged. The likely reason the
short gap failed is the depth cue itself: recession narrows every gap on screen, so a gap barely open two blocks out
has closed a few blocks on, and only a generous one keeps the pattern visible down the line. The tail was left as
built even though it can now stop up to 1.5 short of the marker. With every gap a uniform 1.5, the space before the
marker reads as one more gap in the pattern rather than as the line falling short. Re-anchoring on the impact to close
it would bring back the crawl along the whole line that anchoring at the start was chosen to avoid. How the new gaps
read in a client is not yet checked.

The marker is now twelve dashed edges drawn as custom `RenderTypes.lines()` geometry in the same translated pose,
replacing `submitShapeOutline` (which draws a shape's edges whole and cannot leave gaps). `LandmarkDashes.cubeEdges(
half, dashesPerEdge, sink)` divides each edge into `2n - 1` equal parts and draws every other one, so each edge starts
and ends on a dash and every corner is solid by construction; `MARKER_HALF_SIZE` 0.25 with `MARKER_DASHES_PER_EDGE` 3
gives three dashes of 0.1 with two gaps of 0.1 (provisional). Cutting the edges with the path's own dash and gap was
rejected: a 0.5 dash would draw a 0.5 edge whole, and a dash and gap that do not divide the edge leave a corner open.
Both line and marker are opaque white (`0xFFFFFFFF`, a preview-local constant rather than an `AeColours` entry, since
white is not the mod's palette) at the block outline's width. Moving the marker from `shapeOutlines` to
`translucentCustomGeometry` changes only its order against other outlines and gizmos, not against terrain: both
phases run in the same `executeTranslucent` pass, custom geometry immediately first.

`LandmarkPrediction` builds the launch as vanilla does — spawn at eye less `0.1F`, bows through
`shootFromRotation` with the shooter's known movement, crossbows and the crossbow pearl along
`getViewVector` — and flies the game-free `LandmarkBallistics` through the world with vanilla's own
calls: `clipIncludingBorder` with a position collision context, the projectile-sized entity search box,
the tick-count margin, and each projectile's first-hit rule. The entity filter mirrors `canHitEntity`:
`canBeHitByProjectile`, the shooter's vehicle stack skipped, and for arrows the friendly-fire test. The
flight ends only on a hit, below the world, at a chunk the client does not have, or after 1200 ticks as a
per-frame cost guard.

The uncommitted draft this replaced had four errors, all fixed: arrow water drag applied before the step
(vanilla steps with the undragged velocity and drags afterwards); water read from the start block on the
first tick, where vanilla's lagging `isInWater()` flag is always false; a loop that ended at the build
limit; and `isPickable` instead of `canBeHitByProjectile`, with no friendly-fire or vehicle test.
Measured against a real arrow, the draft's water model landed an underwater shot 2.14 blocks short.

Known limits, not modelled: random spread, Multishot side arrows, Aim Assist, Ricochet, Piercing,
water currents and bubble columns. The shooter and its mount are never marked, although a real
projectile that has cleared them can come back down on them. Read from the sources, not measured: the
bow marker uses the client's current rotation, while the server fires from the rotation of the last
movement packet, so during a fast turn the bow marker can lead the arrow by up to a tick; crossbows read
head yaw, which lags the mouse by up to a tick on both sides, so their marker should not lead.

`LandmarkBallisticsTest` pins the arrow and pearl orders, the first-tick air rule, Bubblestream, the
entity margin, the absent ceiling and the cost guard. Six gametests in `LandmarkTests` fire real arrows
and pearls with no spread from the same mock pose, tick them by hand as the server would, and require the
prediction within 0.02 blocks (every case agrees exactly): a bow into a floor and a crossbow into a wall;
an underwater arrow and an underwater Bubblestream arrow; bow and crossbow Pearlshot pearls; a NoAI golem
in front of a wall; and a lob over the build limit. Each was falsified: pre-step drag (1.07 blocks off),
a first-tick water flag (1.06), no Bubblestream (2.72), arrow physics for either pearl (0.64 / 0.76), no
entity hits (marked the wall), the draft's build-limit exit (no marker) and a launch from the bare eye
height (0.09–0.14 in four cases).

Since the path line, every one of the six cases also holds the whole predicted path to the real projectile's
spawn point and per-tick positions: the same number of points, each within 0.02, and the last point exactly the
impact. All six agree. Falsified 2026-09-30: dropping the point after tick 1 (all six fail on the point count),
shifting it up 0.05 (all six fail at tick 1, 0.050 apart), and ending the path 0.001 off the impact, inside the
tolerance (all six fail the exact-end check alone). `LandmarkPathTest` pins the trim — the clipped first segment,
a slanted crossing on a later segment, dropped short ticks, a crossing exactly on a point, no line inside 2
blocks, the kept descent of a lob and growth past 1200 points; replacing the clip with dropping the crossing
segment fails four of its eight cases.

`LandmarkDashesTest` (12 cases) pins the dashes: a straight line starting with a dash and repeating dash and gap; a
dash bending round a corner as two pieces sharing the corner exactly, positioned by length along the path; a dash
cut exactly on the last point of a world-coordinate path; a path ending in a gap; the total drawn on a 60-tick arc
matching the pattern along its length, with no empty or over-long piece; a zero-length segment passed over; a dash
ending exactly on a point adding nothing to the next segment; empty, single-point and all-coincident paths; no gap
drawing the path whole; rejected dash and gap lengths; the marker's 36 dashes (three an edge, on the edges,
axis-aligned, 3.6 in total) with exactly three dashes meeting on each of the eight corners; and one dash an edge
drawing the edges whole. Falsified 2026-09-30: interpolating the last piece's end instead of taking the point fails
the exact-end case alone (its coordinates were chosen because interpolation misses there by an ulp in z; the first
set tried happened to round exactly and did not catch it); starting the pattern with a gap fails seven cases;
restarting the pattern at every tick fails five; cutting each cube edge as dash-then-gap pairs, leaving the far
corner open, fails both cube cases; and handing over pieces of no length fails the dash-ending-on-a-point case. The
Landmark gametests are unchanged and pass, since the path data is unchanged. The rendered marker and line —
colour, size, line width, how the dashes read and whether the arc now looks curved, where the line starts in first
and third person, how it reads underwater, and that both vanish on release — still need a live-client check.

**Hand start, tick dashes, one line per projectile (2026-09-30).** The world-length dashes did not survive the
client: at 0.5 on and 0.3 off the path read as a solid dotted line, at 0.5 on and 1.5 off the far gaps were still
"tiny", and a pattern sized by view angle was half-built when the user pointed at ProjectilesTrajectoryPreview
(`maDU59/ProjectilesTrajectoryPreview`, read, not copied) and asked for its look. Three things changed.

- _Dashes._ `LandmarkDashes.tickHalves` draws the first half of every tick of the flight, the final partial tick
  into the impact included, and skips ticks of no length. The dash is as long as the shot is fast, so the pattern
  is open where the arrow is quick and tightens as it slows. It cannot crawl along the line either: each dash stands
  on its own tick. The arc-length dashing and its constants went with it; the cube-edge dashing stayed.
- _Hand start._ `LandmarkPath.startFrom` sets the first point where the weapon is drawn and eases the offset out by
  the same share every tick, so the last point, the impact, is never touched. The start is taken from the camera,
  along the camera's own axes, because the view and the weapon drawn in it are at this frame's interpolated position,
  not the tick position the prediction flies from. Offsets from the eye are PTP's (bow 0.2 right, 0.06 down, 0.2
  forward; crossbow 0.06 down, 0.03 forward), mirrored for the offhand and for a left main arm, and zero with a
  detached camera. They are provisional: nobody has looked at them against our rendered weapon. The 2-block start
  cut is gone; the line begins at the weapon. The sideways start is also what lets the curve show in first person:
  a line from under the eye lies in a plane through the eye and projects straight whatever it does.
- _One line and marker per projectile._ `LandmarkVolley` lists what the weapon would launch, in spawn order, as
  `LandmarkPrediction.Shot`s. `LandmarkSpread.angle` is `ProjectileWeaponItem.shoot`'s angle loop, float for float.
  A crossbow turns its view about the shooter's _up vector_ (`CrossbowItem.shootProjectile`, through JOML floats); a
  bow adds the angle to its _yaw_. PTP approximates both with a world-vertical turn of ten degrees, which is only
  right when aiming level. Count and spread are read from the enchantments' own `projectile_count` and
  `projectile_spread` effects, with effects that carry requirements skipped, because the client cannot build their
  loot context. A charged crossbow's count is its load. A Pearlshot bow shows only its pearl, a Pearlshot crossbow
  its arrows and its pearl (unturned, along the crosshair), and fireworks in a load are never previewed.

Tests. Unit: `LandmarkDashesTest` rewritten for tick halves (half of each tick, the partial last tick, halves
shrinking with a slowing 60-tick arc, a zero-length tick skipped, nothing from an empty path), keeping the cube
cases; `LandmarkPathTest` rewritten for `startFrom` (start set exactly, impact untouched to the bit, linear easing,
two-point and degenerate paths); new `LandmarkSpreadTest` against a copy of the vanilla loop for counts 1–7 and four
spreads. Gametests: three new volley cases fire from the structure column, aimed 25 degrees up at a wall four blocks
ahead: a charged Multishot crossbow through `performShooting`, the same with Pearlshot (three arrows and a pearl),
and a Multishot bow through vanilla's own `shoot` via `ProjectileWeaponShootInvoker`, with no spread. Every real
projectile is paired with the prediction of its kind whose first step points most nearly its way, then held tick by
tick, and must land on the wall. They are aimed up because, aimed level, the up-vector and yaw turns are the same.
Falsified 2026-09-30: a world-vertical turn for crossbows fails both crossbow volleys (0.069 blocks at the −10°
arrow) and not the bow's; halving the spread fails all three; leaving out the Pearlshot crossbow's pearl fails the
Pearlshot volley on its count; fanning a bow the crossbow way fails the bow volley (0.069); a whole tick instead of
its half fails four `LandmarkDashesTest` cases; easing the offset the wrong way fails the easing case. 482 unit and
234 gametests pass. Not verified: everything rendered, above all whether the hand offsets line up with the drawn
bow and crossbow, and how the tick dashes read.

**Dashes by view angle (2026-09-30).** PTP's tick halves failed the same way as the world lengths. The next
screenshot showed the far, falling end of a shot as a string of specks and the first tick out of the bow as one long
stroke, and the user asked for larger gaps. Every pattern measured in blocks shrinks on screen with distance and with
the path's slant away from the eye, and a shot slants away for most of its flight. `LandmarkDashes.byViewAngle` now
measures dash and gap by the angle they span at the camera: 1.2 degrees on, 3 off, provisional. Each dash's end is
placed by the law of sines, because a straight segment's angle does not grow in step with its length. Dash n is
indexed from the line's start, so no rounding builds up and no leftover sliver stalls the walk. A dash crossing a tick
splits into pieces that meet exactly on the tick's point, and the last one ends exactly on the impact. Segments of no
length, with an end on the eye, or running through it, have no angle and are passed over. Scaling a world length by
distance lost: it fixes distance and not slant. `tickHalves` is gone. Tests: seven new `LandmarkDashesTest` cases
(side-on cuts at `tan` of each angle, a receding segment with equal angles and growing lengths, a dash bending exactly
on a point, the angle drawn on an off-axis arc equal to the pattern's share of the angle swept with an exact end,
skipped degenerate segments, empty paths, rejected angles). Falsified 2026-09-30: placing dash ends by a straight
fraction of the segment fails five of the nine dash cases. 484 unit and 234 gametests pass. Not seen in a client.

**Red on a hit (2026-09-30).** At the user's request ("mark line and box red when would hit"),
`LandmarkPrediction.Trajectory` records whether the first strike is an entity. A shot that would hit one draws its
line and marker in `0xFFFF3B3B` instead of white, per projectile, so a Multishot arrow on a mob turns red while its
neighbours into the ground stay white. Any entity the prediction stops on counts: those are what the shot really
strikes, and players an arrow would pass through are already left out of the flight. The golem gametest requires
the flag, and the floor shot requires its absence. Falsified 2026-09-30: never flagging an entity fails the golem
case. 484 unit and 234 gametests pass. Not seen in a client.

## Suspend (2026-09-29)

Cellar `d67fda06`: a two-level, bow-only, altar-only enchantment with no backlash and no ceiling. The rules
are in the game-free `SuspendRules`: the draw threshold is `PullbackPower.FULL_DRAW_TICKS` (20) at level I and
half of it (10) at level II, with no upper bound so Pullback's overdraw stays fully drawn; the cap is 0.125
blocks per tick on downward speed only; level II's air-control multiplier is 1.5, from full draw only; levels
above II act as II. `SuspendRules.step` is the per-tick transition, and holds the one piece of memory: a level
II draw that was suspending on the last tick is `armed`, and the first tick it is no longer drawn (released,
cancelled or swapped away) starts a 20-tick grace. A draw that ends while Suspend is off (on the ground, in
water, ...) arms nothing. Anything that switches Suspend off also ends the grace, for good; the user named
landing, and the other interruptions were taken the same way rather than pausing the second and resuming it.
A short re-draw below its threshold neither extends nor ends a running grace. The grace gives no air control.

`PlayerSuspendMixin` injects at the head and the returns of `Player.travel`, and scales the return of
`Player.getFlyingSpeed`. `travel` rather than the private `travelInAir`, because the grace must see every tick:
a draw ending in water takes `travelInFluid`, and an air-only hook would leave the grace armed until the player
left the water. The head of `travel` asks `AeSuspend.beforeTravel` for this tick's decision and caps the velocity
before the move, so a draw completing mid-fall takes hold that tick; the returns cap the stored velocity again,
because `travelInAir` subtracts gravity after the move and would otherwise leave -0.2 behind a player moving
0.125, which a loosed arrow and Landmark both read as the shooter's movement. Both ends read the one decision
stored on the transient `AeAttachments.SUSPEND` attachment (no serializer, no sync, removed when idle), as does
the air-speed hook, which vanilla calls only from `getFrictionInfluencedSpeed` while airborne. The hook is common
code: a real player's movement is simulated by their `LocalPlayer`, the server simulates its `ServerPlayer` and a
gametest mock, and each side works from its own use-item state. Suspend is off on the ground, while
creative-flying, gliding, riding, in any fluid (`isInFluidType` as well as water and lava), on a climbable, or
under Levitation; the drawn level is read from `getUseItem()` when it is a `BowItem`, so either hand counts and a
command-enchanted crossbow never does. Fall distance is never touched: the capped descent accumulates through
`checkFallDamage` like any other, and a real server takes it from the client's packets regardless. The bow's
input cut (0.2) is `LocalPlayer.modifyInput`'s, client-side and untouched, so level II's 1.5 stacks on it.

One tick of lag, read from the sources and seen in the tests: the tick a player leaves the ground starts with
`onGround()` still true, so Suspend first applies on the second airborne tick. The first moves only by the
ground's -0.078 anyway, and leaves -0.155 behind for the cap to take from on the next.

`SuspendRulesTest` (12 cases) pins the thresholds and their boundaries, overdraw and over-cap levels, the cap's
direction, a 20-tick grace to the tick, landing, a draw ended while not suspending, a short re-draw, and the
state invariants. Seven gametests in `SuspendTests` tick a mock player whole, drawn on a platform and dropped
when it is removed: (a) level I at full draw is held at 0.125 over a drop an unenchanted bow falls faster, and an
upward launch is unchanged; (b) level I from 11 to 19 ticks falls exactly as vanilla; (c) level II from half draw
is capped; (d) level II keeps the cap for exactly 20 ticks after a release and after swapping the bow away, level
I for none, and landing ends the grace; (e) a capped ten-block drop deals the same 7 damage as the unenchanted
drop; (f) level II at full draw gives 1.5x the air acceleration of an unenchanted bow for the same input, and
level I, level II at half draw and level II's grace give 1.0x; (g) gliding, a plunge into water and a charging
Suspend II crossbow each match the unenchanted result exactly. Each was falsified with the change it guards:
no cap (a, c, d, e failed), a cap that also clamps upward speed (the upward case of a), level I from half draw
(b), level II from full draw (c), a 19-tick grace, no grace, a grace for level I and a grace that survives
landing (each failed its part of d), fall distance reset while capped (e: 0 damage against 7), no multiplier,
air control from half draw and air control during the grace (each failed its part of f), and dropping the
gliding, fluid or `BowItem` test (each failed its part of g); capping only before the move or only after it
failed a, c and d. The grace case of (f) first passed the air-control-during-grace break: it released the bow
straight after the drop's grounded tick, so no grace ever started. It now releases after a suspending tick and
asserts the grace is holding the cap.

Not tested, needing a live client: whether 0.125 reads as the right drift, how the level II air control feels
under the 0.2 input cut, and that a real server accepts the client's slowed descent without rubber-banding.
From the sources, the floating kick needs a packet descent under 0.03125 and the capped fall is four times that.

## Grindstone payout (2026-09-30)

Cellar `f765d7e6`, "increase grinding xp return", read as the **grindstone** (asked; the mob-XP reading was the
alternative). Ordinary enchantments pay 2.5× vanilla's amount; levels past the vanilla cap and this mod's own
enchantments pay a higher rate. See section 10 for the rule and still-open 32 for the number that is a guess.

`GrindstoneXp` is the game-free arithmetic and the only home of the two multipliers. `AeGrindstoneHandler` is the
listener: on `GrindstoneEvent.OnTakeItem` it sums `getMinCost` over both inputs' non-curse enchantments twice —
once as vanilla counts it, once weighted by `GrindstoneXp.weightedCost` — and rescales **vanilla's own rolled
amount** by the ratio. It does not recompute the payout: vanilla's `ceil(cost / 2) + random(ceil(cost / 2))` is
kept whole, so the spread survives and there is no second copy of the formula to drift. Weighting is by piece:
`cost(min(level, vanillaMax))` at the ordinary rate, the rest at the higher one, so a level past the cap adds its
own step and the payout is continuous across the cap. Our own enchantments are the higher rate from level one.
Books are read through `getEnchantmentsForCrafting`, as vanilla does; the plain component would miss them.

`GrindstoneXpTest` (16 cases) pins the split, the absence of a cliff, the divide-by-nothing cases and saturation.
Five gametests in `GrindstoneXpTests` drive a real `GrindstoneMenu` and read the payout off the event: base rate,
past-cap split (Sharpness VII), our own (Siphon), an enchanted book, and a curse-only input paying nothing.
Falsified by disabling the registration: the first four failed with the vanilla roll awarded unchanged (rolled 41,
expected about 102.5, awarded 41); the curse case is an identity case and passes either way.

Not tested, needing a live client: that the orbs look right and that the amount feels right — the grindstone
screen shows no figure, so this is only visible in the experience bar. The payout is unchanged for a bonded
Phantom Mantle chestplate because `AePhantomMantleWorkstations` cancels the event first.

## Furrow (2026-09-30)

Cellar `18c015e0`. `AeFurrow` listens to `UseItemOnBlockEvent` at `ITEM_AFTER_BLOCK`, server side, for a
sneak-free hoe carrying the enchantment. It cannot run after vanilla's `useOn` because the event is posted
before it, so it tills the clicked block itself through `ItemStack.useOn`, widens only if that succeeded, and
cancels the event with that result so vanilla does not till the clicked block a second time. A refused click
cancels with the refusal and changes nothing. Every neighbour also goes through `ItemStack.useOn` from the top
face, which gives it vanilla's tilling rules, the tool-modification event, sound, one point of wear, and
NeoForge's block-snapshot placement event that protection mods cancel. That call re-posts the event, so a
static `tilling` guard stops each neighbour from starting a square of its own; it is cleared in a `finally`.
Neighbours are skipped when unloaded or refused by `Entity.mayInteract` (spawn protection, world border).

`FurrowArea` is the game-free square: side is level plus one, clamped at level III, with the clicked cell first
and the rest nearest-first (distance, then x, then z). The even squares lean by two booleans read from the hit
location's sign against the block centre. `FurrowAreaTest` (9 cases) pins the sides, the clamp, each lean, and
the ordering. Eight gametests in `FurrowTests` drive `ItemStack.useOn` over a 7x7 plate of dirt: 3x3 with nine
wear, the 2x2 lean, 4x4 sixteen, wear only for blocks tilled, a two-point hoe breaking after the click and its
nearest neighbour, no enchantment, sneaking, and a refused click. Falsified by disabling the guard: the cases
overflowed the stack in `AeFurrow.onUseItemOnBlock`.

Altar-only and no backlash, so it ships no `enchantment_backlash` entry and no ceiling. `AeEnchantmentLevels`
is the new shared level lookup for the farming enchantments; the three older private copies were left alone.

Not tested, needing a live client: the feel of the lean under a real crosshair, and the tilling sound. The
expectation, from reading `HoeItem`, is that the acting player hears one sound for the clicked block, because
vanilla's server-side `playSound` excludes them and only their own client predicts it, while other players hear
one per block; that is inferred from the source, not heard.

## Replanter (2026-09-30)

Cellar `39e23b12`. `AeReplanter` listens to `BlockDropsEvent` for a player breaking a mature `aetherial:farm_crops`
block with a Replanter hoe. It requires the position to be air already, because `ServerPlayerGameMode.destroyBlock`
removes the block (`removeBlock`) before `playerDestroy` drops anything, and planting into a block that is about to
be removed would be undone. It takes the seed from the drops list in place, then from the main inventory and
offhand, and plants `FarmCrops.seedling(broken)`: the broken state with only its age reset. Keeping the other
properties is what returns cocoa to the log face it grew on; a default state faced the wrong way and popped off.
`Block.canSurvive` is checked before the seed is spent.

`FarmCrops` is the shared definition of crop and mature, for Harvester too: mature is the top of the `age`
property, read from the property, so `CropBlock.isMaxAge` (which misses cocoa, nether wart and sweet berries) is
not used. The seed is `Block.asItem()`. `aetherial:farm_crops` is its own list because `#minecraft:crops` holds
stems and the torchflower and pitcher crops, which are not harvested at a top age.

Ten gametests in `ReplanterTests` post `BlockDropsEvent` directly with a drops list they build, because wheat's
seeds are random and a real break could not say which source it reached: drops first, a spent one-item drop
removed, inventory fallback, no seed, unripe, sneaking, no enchantment, an axe, a still-standing block, cocoa's
face, nether wart. Falsified by dropping the maturity check and the drops-first branch: five of them failed
(drops-first, spent drop, unripe, cocoa, nether wart — the last two because their seed came only from the drops).

The tree half was added with Timber below. Not tested, needing a live client or a real swing: a
real `playerDestroy` through a real player, since a gametest mock player cannot drive one (see
`UtilityPowerTests`), so the block-already-removed order rests on the vanilla source rather than on a test.

## Harvester (2026-09-30)

Cellar `e2f80c91`. `AeHarvester` listens to `UseItemOnBlockEvent` at `ITEM_BEFORE_BLOCK`, server side, for a
sneak-free hoe carrying the enchantment. It centres on the clicked crop, or on the crop above clicked soil, and
walks `HarvestArea.offsets(level)` on that layer. Each ripe `FarmCrops` column is broken in
`ServerPlayerGameMode.destroyBlock`'s order without its `mineBlock` step: `playerWillDestroy`, removal,
`destroy`, then `playerDestroy` with the real tool. That is why there is no wear, why Fortune applies, and why
`BlockDropsEvent` fires per crop so Replanter plants from it. A creative player takes the removal without drops.
Each column is skipped when unloaded or refused by `mayInteract` or `blockActionRestricted`. A click that took
nothing is not cancelled and falls through to vanilla. The result is `SUCCESS_SERVER`, which makes the server
send the swing (`ServerGamePacketListenerImpl` calls `player.swing(hand, true)` for that source).

The first phase, not Furrow's last, because a ripe sweet berry bush picks itself in the block phase and returns
success before the last one. The gametest `click` therefore drives the block's own use between the two; moving
the handler to the last phase left the bush at age 1 and failed that case. I expected the same move to break the
Furrow-sharing case and it did not, since Furrow's own nested use gives Harvester a turn, so that case guards
composition but not the phase.

`HarvestAreaTest` (7 cases) pins 1 / 2 / 4, the missing 7x7, the counts, the clamp, and nearest-first. Seventeen
gametests in `HarvesterTests` cover the three squares, unripe crops, zero wear, drops, Replanter on and off, a
click on the soil, sneaking, no enchantment, a field with nothing ripe, a click on stone, creative, the berry bush,
and Furrow on the same hoe over crops and over dirt. Also falsified by dropping the maturity check: the unripe and
nothing-ripe cases failed.

Not done: the break event is not fired, so claim mods that only listen to it do not see the extra crops (see
section 9). Not tested, needing a live client: the swing and the particles for a large harvest, and a real
right-click through `ServerPlayerGameMode`, which the gametest reproduces call by call rather than runs.

## Replanter shield (2026-09-30)

A held attack button broke the seedling Replanter had just planted: crops have no hardness, vanilla retries a held
break about every six ticks, and the seed was spent for nothing. `AeReplanter` now records a `Shield` (planter's
UUID, game time to end) per `Spot` (dimension and block) when it plants, and a `BreakBlockEvent` listener cancels
that player's break of a still-young crop there until `GRACE_TICKS` (20, provisional) has passed. It cancels with
`setNotifyClient(true)` because the event fires on both sides and the client has no shield, so without the
notification it would show the crop broken while the server still had it. Entries are pruned each time one is
added and the map is cleared on `ServerStoppedEvent`, so a world reloaded in the same session cannot inherit a
shield timed against the old clock.

The window is time, not "until the button is released", because the server cannot tell a held button from a fresh
click: both arrive as the same start-of-break packet. The rejected alternatives were shielding until the crop grows
(the hoe that farms a field could no longer clear it) and shielding from every player. Two gametests: the planter is
refused, another player is not, and the planter is allowed again after the window; and a grown crop is never
shielded. Falsified by turning the cancel off, which failed the first. Not tested, needing a live client: how the
flicker of a refused break looks while the button is held.

## Timber and Replanter's axe half (2026-09-30)

Cellar `26f83fce` and `121ae857`. Completed the unfinished Timber draft on `feat/timber`, based on
`feat/hoe-enchantments` at `68e050b`. Scope: Timber's chance and tree walks, break and decay handlers,
Replanter's sapling hook, the shared extra-block break, enchantment data and lookup text, specs and tests.
Intended commit: `feat: add Timber tree felling and axe replanting`. User decisions: 20/40/60/80% at I–IV,
100% at over-cap V, one normal durability use per broken log, three natural leaves touching the logs, and
V's backlash is the ordinary mining slip. Earlier decisions also require fast leaf decay and no Silk Touch
on leaves; Replanter finds the species through leaf drops, with mangrove using its propagule.

`TimberChance` holds the odds and cap. `TimberTree` walks connected same-kind logs through 26 neighbours,
requires three distinct face-touching natural leaves, and refuses the draft's 256-log bound whole instead
of trimming a large cluster. That bound is provisional, not another user-selected tuning value. The origin
must itself be a log. This is a heuristic: a small build touching enough natural foliage can still qualify.
`AeTimber` listens after backlash, so a cancelled slip cuts nothing. Sneaking skips felling. Extra logs use
`AeUtilityHandler.breakExtra`, now shared package-locally, with loaded-chunk and player/game-mode checks,
creative's no-wear/no-drops branch, and vanilla's post-removal `destroy` callback.

The draft exhausted a nearly broken axe inside the event, before vanilla reread its main hand for the
original cut. That would give one final log without axe wear or the axe's drop enchantments. Timber now
reserves the last durability point for vanilla's cut. Unbreaking still governs normal wear, and unbreakable
axes and creative cuts need no reserve. The tree's natural canopy is visited every three ticks for at most
30 passes, 64 leaves per pass and 1500 collected leaves. Scheduled vanilla distance updates decide support;
only leaves already decaying receive an early random tick, so neighbouring trees and persistent decorations
survive and Silk Touch never supplies leaf blocks.

Timber with Replanter queues one sapling at the lowest log for the next tick. `AeTreeSapling` samples the
actual leaf loot with a lowest-value random source and the actual leaf position, then finds a tagged sapling;
it tries other touching leaves if one supplies none. This covers ordinary sapling chance branches, not every
possible conditional custom loot table. Mangrove is explicit. `AeReplanter.plantSapling` spends a matching
main-inventory or offhand item only for an empty base with suitable soil, and shares the planter's brief
shield. Replanter's support tag now includes axes. One planted sapling does not complete a two-by-two group.

Fourteen unit tests cover odds, roll boundaries, the natural-leaf threshold, connectivity, the log bound,
ordering, empty origins and foliage reach. Twenty-three Timber gametests cover wear and drops including the
original cut, nearly broken axes, misses, certainty, the three-leaf threshold, creative, tool gating, houses,
placed leaves, other log kinds, sneak/no enchantment, V's slip and integrity drain, IV's safety, fast decay
with Silk Touch, neighbouring support, replanting costs and shield, offhand/soil/base rules, and all nine
vanilla leaf/sapling mappings including pale oak and mangrove. Three initial failures were test setup:
equipping the axe overwrote saplings placed in selected slot zero; saplings now occupy separate slots and
the shield test requires its sapling to exist first.

Validation: `runData runServerData build runGameTestServer` passed, 533 unit tests and 302 required
gametests. Falsification disabled the leaf threshold, durability reserve and sapling shield together;
six corresponding gametests failed. Restoring those rules returned the full suite to green.
Not tested in a live client: actual swing feel, fast-decay visuals and the sapling shield's prediction
flicker. The gametests drive the break event and reproduce vanilla's post-event original cut, not a real
client swing. Extra cuts do not post separate break events, retaining Vein Mining's claim-mod limitation.

### Seven curses — 2026-09-30

Cellar `9019d2d6`, `874af33b`, `c404bdea`, `b632cf69`, `faad6c73`, `476606f3`, and `c8a1b020` are built
to the user's approved rules in the New enchantments spec. All seven are single-level and altar-only, join
the vanilla curse tag, declare no ceiling, and have no instability backlash at their supported level.
The existing inscription catalog, library, tooltip, extraction and curse-removal paths use their definitions
and curse tag without a second special-case system.

Fragility guards the common durability setter, both-input crafting and grindstone repair, anvil repair
inputs, and the existing Mending selection. Single-input disenchantment and integrity repair remain legal.
Bound Phantom Mantle wings cannot repair; their custom membrane anvil input is also rejected so it cannot
charge for an unchanged output. Forced incompatible Mending preserves the XP budget. Slippery Hands runs
after final health damage, rolls each hand independently, and uses normal toss hooks and pickup delay.

Risen waits for an actual completed death, uses the melee or arrow's weapon, and spawns only the approved
counterparts with fresh equipment. Its saved attachment prevents a second return and is copied through mob
conversion, including drowning and curing. Volatility reads the curse at the actual item-break shrink and
consumes the stack before dealing a power-1 explosion with no block destruction or fire; a null explosion
source ensures the holder is included in damage.

Burden uses a transient player counter and transient movement modifier, keeps cursed-item and hand swaps,
caps after 1200 ticks, and resets with neither hand holding the curse. Overreach records START's clicked
face and waits for actual block removal. Its one extra cut runs through the full server game-mode path,
including break-event protection, normal drops and tool wear. Consuming the click before the extra prevents
recursive curse procs. The original tool breaking leaves no tool for an extra cut.

Dusk follows the dimension's default clock every 400 game ticks, affects equipped stacks only, ignores
fixed-time dimensions, and uses exact night wear through the common damage application. Unbreaking does not
roll against that clock wear; unbreakable items remain safe. Night break reaches Volatility, and forced
Fragility prevents daytime repair. Tests restore changed game time and world clocks.

Validation: server datagen in a separate invocation, then `build` and `runGameTestServer`; **536 unit tests
and 318 required gametests pass**. Three new unit tests cover odds, weight ramp and clock boundaries; sixteen
new gametests cover repair loopholes, health-damage/absorption scope, resurrection mappings and persistence,
fired-weapon swaps, explosion damage/block safety, burden scope, six mining directions/protection, dusk
dimensions/cadence and the Volatility combination. Integration checks confirm all seven reach the altar and
curse ritual with the settled access and ceilings. Disabling each curse's relevant runtime hook caused its
positive gametest to fail; disabling the extra membrane guard failed its regression too. All mutations were
restored before the final passing build.

Not tested in a live client: curse lookup/tooltip rendering, dropped-item pickup feel, Burden movement feel,
resurrection and explosion visuals, or compatibility with the launcher's third-party mod pack. The tests
exercise server behavior and game-bus events, not a rendered player session.

### Curse tuning — 2026-09-30

The user approved stronger Slippery Hands: 25% independently per cursed hand on health damage. Risen and
Overreach retain their separate 10% rate. A roll immediately below 25% now drops the hand, while exactly
25% misses; restoring the old 10% runtime rate fails the real damage/drop regression. Build and all 318
required gametests pass after restoring the tuned hook.

Overreach now supports pickaxes, shovels, axes and hoes. The runtime checks the same item tag as inscription,
so support cannot diverge between applying the curse and mining. Actual axe/log, shovel/dirt and hoe/hay
cuts each remove one extra block with two ordinary drops and two wear, leaving the third block intact.
Restoring the old runtime tool gate fails the axe regression. Build and all 319 required gametests pass.

Burden now ramps over 600 ticks to 60% slower movement and 50% lower jump height. The jump hook reads the
existing synced movement modifier on both sides and applies after vanilla's block factors and Jump Boost.
Game-free math inverts vanilla's discrete gravity/drag ascent; neither halving velocity nor simply changing
the jump-strength attribute would deliver the requested height. Actual jump travel measures 75% height
halfway through the ramp, 50% at the cap, 50% with Jump Boost, and normal height after putting the curse away.
Disabling the jump hook fails that regression. Build and all 320 required gametests pass; rendered client
prediction and movement feel still need a player check.

Dusk now changes one durability point every 20 equipped ticks, beginning after the first equipped second.
Each stack owns a transient identity-based countdown within the player attachment; unequipping or leaving
normal day/night dimensions removes its old timing. World age no longer delays startup, newly equipped gear
cannot borrow another stack's partial second, and held/worn items repeat without affecting inventory gear.
Restoring the old 400-tick interval fails the cadence and equipping regressions. Exact night wear still
bypasses Unbreaking, respects unbreakable gear, and triggers Volatility on an actual break.

Final tuning validation: `build` and all **540 unit tests and 321 required gametests pass**. Four tuning
regressions were falsified by restoring the old chance/tool gate/interval or disabling the jump hook, then
restored before the final passing build. These checks cover server behavior; live-client feel, visuals,
prediction and third-party mod-pack compatibility remain untested.

## Airborn (2026-09-30)

Cellar `4f53eead`, approved flight rules: chestplate/elytra, altar-only, base I and ceiling IV.
I removes airborne mining slowdown; II?IV grant a crouch-held hover for 2/4/6 seconds, once per landing.
Common movement prediction brakes vertical and horizontal motion with light air steering; gravity
is suppressed without clearing fall distance. Fluids, mounts, climbables, levitation and creative
flight exclude hover. Releasing crouch or swapping gear cannot recharge the used activation.
Server activation rolls Airborn?s `HOVER` backlash, spends integrity and syncs denial to its owner.
Movement packet validation still runs; authorized hover alone clears the floating-kick flag.
Build, both datagen runs and all 324 gametests passed. All three new gametests were falsified by
disabling the Airborn level lookup: mining, hover physics/fall distance, and backlash each failed.
Live-client checks remain: braking feel, steering, owner prediction and a full six-second hover on
a multiplayer server without a floating kick.

## Windbreaker (2026-09-30)

Cellar `cd927f4f`, approved levels I?III: altar-only, no ceiling/backlash, 20/40/60 percent faster
glide and rocket flight. Only worn, usable elytra or a usable Phantom Mantle chestplate counts.
Glide physics evaluates vanilla?s velocity map in scaled units rather than multiplying the final
velocity each frame, preventing runaway speed. Rocket target and constant thrust both scale.
Build, both datagen runs and all 327 gametests passed. The two speed cases were falsified by disabling
the multiplier, and the exhaustion/unbound-gear case by removing the eligibility gate.
Mock players? yaw must be fixed for paired flight comparisons; the helper randomizes their starting yaw.
After datagen, build/gametests need a separate Gradle invocation to refresh copied resources.
Live-client checks remain: flight feel, normal rockets and Mantle/elytra transitions.

## Rocketeer (2026-09-30)

Cellar `fd85265b`: single-level, altar-only inventory rockets for usable elytra/Phantom Mantle.
A fresh jump press while gliding consumes one inventory rocket and creates its vanilla attached
entity. Holding jump, releasing it, or changing another key cannot pay again. Vanilla creative
infinite-material rules apply. The original rocket's duration and explosion components survive.
With Airborn on the same chest item, a fresh ground jump reserves one rocket and predicts a
two-block ascent. The impulse inverts discrete gravity/drag physics; collision still controls
movement. At the apex, takeoff starts gliding and fires the reserved rocket at full duration.
Wing removal/exhaustion, Airborn removal, hover, landing, fluids, mounts, climbables, levitation
or timeout cancels the pending handoff. Cancellation does not refund the already launched rocket.
Burden lowers the launch; Slow Falling does not shorten the ascent.
No bespoke input packet: the server consumes the fresh jump edge before vanilla replaces its
last input; a client-only mixin reads the same edge after the NeoForge input update for prediction.
Build, both datagen runs and all 334 gametests passed. Seven new cases were falsified with disabled
activation, removed Airborn gate, removed press/collision/cancellation rules, and restored incorrect
stationary effective gravity. Each control produced exactly the expected failed tests.
Live-client checks remain: remapped jump, inventory/offhand rockets, high-latency multiplayer
takeoff, wing visuals, and all three flight enchantments together.

## Rocketeer during Airborn hover (2026-09-30)

The client report exposed a missing mode: hover stops fall-flying and brakes vertical velocity,
while a vanilla attached firework provides thrust only to a fall-flying holder. The approved
correction is a two-block vertical lift followed by the same hover, not a transition to gliding.
Fresh jump now spends one inventory rocket and predicts a bounded lift target on both sides.
Hover movement uses 0.25 blocks/tick upward until that target; ordinary collision stops it at
a ceiling. The target and expiry sync only to the owner, with null mock connections excluded.
Vanilla tryToStartFallFlying is suppressed during hover so the client's jump cannot interrupt it.
The original hover expiry is retained, so rockets do not refill its timer. Rocket components and
vanilla entity effects remain intact. Repeated fresh presses can lift again; held jump cannot.
All 336 gametests passed. Both new cases were falsified by disabling hover activation; separate
controls caught missing ceiling cleanup and vanilla glide-start suppression. Client retest remains.

## Airborn timed recharge (2026-09-30)

The user replaced the once-per-landing rule with a five-second cooldown after hover ends. Expiry,
release, landing, loss of eligibility and backlash denial all start that cooldown. A fresh crouch
press after recharge can activate another hover in midair; landing and gear changes cannot skip
the wait. Expiry counts from its original deadline even when the next movement simulation is late.
The transient owner-synced attachment now carries hover and recharge deadlines instead of a used flag.

Landing had also been missed when Rocketeer cleared onGround before the next travel call. Common
travel now observes the collision result, and accepted server move packets observe actual landing,
so both paths end an active hover without requiring a subsequent grounded movement tick.

Validation: build, 544 unit tests and all 338 required gametests passed. New regressions cover the
five-second midair boundary and actual landing followed by immediate Rocketeer takeoff after recharge.
Restoring a permanent activation lockout failed both; removing collision cleanup failed the landing
case; shortening the cooldown to four seconds failed the midair case. All mutations were restored.
Live-client prediction, input feel and multiplayer movement still require the player's retest.

## Airborn hover exit resumes flight (2026-09-30)

The user requested normal flight when hover stops. Hover release and expiry now clear the hover
state and attempt ordinary gliding on both logical sides, including the accepted-move exit path.
The current chest item must still provide usable wings and the player must remain eligible for
airborne movement; vanilla glide eligibility makes the final decision. No jump or rocket is required.
The existing five-second recharge is preserved. Plain chestplates, removed or exhausted wings,
landing and excluded movement states do not grant flight.

Build, 544 unit tests and all 341 required gametests passed. New cases cover release on elytra and
Phantom Mantle, expiry with crouch held, and exhausted/removed wings; existing cases now check plain
chestplates and collision landing cannot start gliding. Disabling resume failed both positive cases.
Bypassing wing eligibility failed the unusable-wing case and plain-chestplate regression. Production
code was restored before the final checks. Client transition feel and multiplayer prediction remain
untested in a rendered session.
## Particle ritual infusion follow-up — 2026-10-03

The [infusion finale](ritual-design/PARTICLE-FINALE.md) replaces the abrupt ritual pose reset with
server-synced inward energy, sealing and an eased return. The item now lifts 1.05 blocks above idle,
and particles share its pose. Failed and interrupted work dissipate and return without successful
infusion. Prices, deadlines, item custody and menu access are unchanged. Finale/rotation state is
update-only, omitted from saves, and does not rerun completed work. Rendered Minecraft review remains manual.
