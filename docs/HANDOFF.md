# Handoff — 2026-09-21

Where this session stopped, and what it left undone. Written at the user's request on being told to stop.
**`CLAUDE.md` is still the map of the repo; this file is only the loose ends.** Delete it once they are tied.

## The branch stack — merged

All four PRs are in. The user chose bottom-up on 2026-09-21 and it went in that order, as merge commits:
**#3** the backlash roll → **#4** the structure scan → **#5** thorns turns inward → **#6** section 9's powers.
`main` is at `27377d5`.

#5 and #6 had been checked out on top of the branch below rather than rebased, so their PR bases pointed at
that branch rather than at `main`. Merging the parent did **not** retarget them, because the parent branch was
not deleted — GitHub only auto-retargets when the base branch goes. Each was retargeted to `main` by hand
before merging; without that, #5 would have merged into `feat/backlash-roll` and landed nothing on `main`.
Worth knowing the next time a stack is built this way. **The head branches were all kept**, so nothing is lost
if a merge needs unpicking.

## What is green, and what that is worth

On `main` at `27377d5`, run on the second machine after the merges:

| Check | State |
| --- | --- |
| `./gradlew build` | passes, **160 unit tests** |
| `./gradlew runGameTestServer` | **10/10** |
| `./gradlew runData runServerData` | `removed stale: 0` on both halves (run pre-merge, on the tip branch) |
| Live client | **booted once, nothing verified in it** — see below |

**Superseded on 2026-09-22.** On `feat/grounding-stabiliser`: **312 unit tests**, **60/60** gametests, datagen
clean on both halves. `main` is at `8603466`, with three branches open above it — see *Where the branches are*
at the bottom of this file.

Every gametest in the repo has been **falsified**: the thing it is supposed to catch was broken on purpose,
the right test failed, and it was put back. That discipline caught one test which passed for the wrong reason
(`thorns_suppression_matches_the_stack_by_identity` — worn armour is damaged by the hit, so the copy it
compared against had drifted apart by value and the case would have passed under value matching too; the test
armour is unbreakable now). **Do not add a gametest here without falsifying it.** `CLAUDE.md` says so now.

## Left undone, in the order it will bite

### 1. ~~The API notes are missing this session's last batch of facts~~ — done

Written up on 2026-09-21, in `docs/API-NOTES-26.2.md`. Each fact was re-verified against the decompiled
sources before being written rather than copied from the javadoc that recorded it: the `post_attack` dispatch
signature and the damage-pipeline ordering out of `LivingEntity.actuallyHurt`, the event accessors out of
NeoForge's `LivingDamageEvent`, and `in_enchanting_table` out of the shipped tag folder. Three sections came
out of it — the damage-pipeline table, the datapack-enchantment section, and additions to the existing
`post_attack` one.

Two facts went in that this list did not name, both found while re-verifying and both load-bearing for code
that is already merged into the stack: **Thorns is the only vanilla enchantment with a victim-side
`post_attack`** (the other four are attacker-side, so the `VICTIM` guard is a near-total filter today), and
**`EnchantedItemInUse.itemStack()` is the same object as `getItemBySlot(slot)`** — which is *why*
`AeThornsSuppression` may compare stacks with `==`, and was written down nowhere.

### 2. Section 9's *backlash-native* four have still not been looked at in a client

**Narrowed since this was written.** Section 9's *utility* powers — vein mining, auto-smelt and Soulbound — are
built and confirmed in a live client, including Soulbound's death and respawn cycle. The four **backlash-native**
powers below are the ones still unseen.

The four enchantments are **the first that should render in aetherial violet** rather than vanilla gray — the
tint mixin has had that branch since it was written and has never had one of ours to colour. That is a
rendered thing, so it is a test row, not a claim:

```
/give @s netherite_sword[enchantments={"aetherial:siphon":1}]
/give @s netherite_chestplate[enchantments={"aetherial:stasis":1},aetherial:integrity={current:40,max:40}]
/give @s netherite_pickaxe[enchantments={"aetherial:grounding":3}]
```

Expect: the name **violet**, not gray; the numeral vanilla-gray at level 1 (depth 0, nothing borrowed yet).
Grounding is the third line because it is the only one of ours that goes on a tool, so it is the case that
proves the tint is not quietly keyed to weapons.
Then hit something with the sword and watch for the heal; take a fatal hit in the chestplate and watch the
integrity bar drop by 8 as you survive.

Also unverified in a client: **the thorns work of PR #5**. Its gametests cover the mechanism; nothing covers
how it looks.

### 3. The powers' numbers are all provisional

Every one of them is in `NativePowers` and at no call site, so a tuning pass is one file. None of them came
from the spec — section 9 gives four sentences and no figures. The ones most likely to be wrong:

- `SIPHON_SHARE_PER_LEVEL` / `ECHO_SHARE_PER_LEVEL` at `0.15` — both guesses.
- `ARC_RANGE` 4 blocks and `ARC_SHARE` 0.35, with **count scaling and damage flat**; that shape is a decision
  with a reason in the javadoc, the numbers are not.
- `STASIS_INTEGRITY_COST` 8, against a pool whose size is still-open 22 — so the cost is a fraction of an
  unknown.
- `INVERTED_DAMAGE_PER_LEVEL` 2.0, one number shared by all three weapon powers. Splitting it is one line if
  play says one should hurt more than the others.

### 4. Open questions this session did not touch

Still-open **9** was deliberately left open rather than answered: the four ship **no ceiling entry**, and an
absent entry already means "not extendable", so shipping nothing is the honest way to leave it. Untouched:
~~**16** (the passive-repair enchantment's name and rate)~~ **— 16's name half is answered: Renewal, built,
rate still open**; ~~**25** (what the stabiliser reduces)~~ **— answered: chance, at a weaker rate once the
pool is dry, built as Grounding**; and everything about the magician, the rituals and the structure numbers.

**Two things were decided this session and are written into `docs/OVERVIEW.md`:**

- Stasis is paid for **twice** — integrity for the save *and* a cooldown after it, the second at the user's
  own asking. The level buys a shorter wait, not a cheaper save.
- The source field is a vanilla tag, not a fifth registry.

### 5. Cellar

`abcc4a37` (the backlash-native powers) is the entry this session was working; it is being finished with this
commit. `911f974b` (the thorns glitch) is done. **32 open entries remain** in the project, and the natural next
one is the altar block itself — `26975889` — because almost everything built so far has no caller until it
exists: `OverCapWriter`, `AeWidenings.canPlace`, `AeCoexistence.canCoexist` and `AeBacklash.canBacklash` are
all written, tested and unreached. One unread `research` entry needs the user: a YouTube short, which Claude
cannot watch.

## The one trap worth repeating

`aetherial.mixins.json` sets `defaultRequire: 1`, so a mixin descriptor that matches nothing is a **FATAL**
`InvalidInjectionException` at class load — loud, and verified by breaking it on purpose. The *other* mixin
trap in this repo is the opposite: a wrong `compatibilityLevel` fails **silently**. Both mixins are common,
not client.

---

# Picking up on 2026-09-21 evening

Two things landed and one is teed up. Read this section first tomorrow; everything above it is older.

## What landed

| PR | Branch | What |
| --- | --- | --- |
| **#10** | `fix/backlash-dice` | The intermittent `runGameTestServer` failure. The mod was rolling its own 5% backlash coin inside other people's gametests. Rolls are now a `DoubleSupplier`, held to `NEVER` for the whole gametest server. |
| **#11** | `feat/renewal` | **Renewal** — section 9's passive integrity repair. Still-open 16's name half, settled. |

**They are a stack, and #11 is based on #10**, because both touch `AeGameTests.java`. **Retarget #11 to `main`
by hand once #10 merges** — GitHub only auto-retargets when the base branch is deleted, and the top of this
file records the last time that bit this repo.

## The stabiliser — built, as `aetherial:grounding`

**Answered and done.** Still-open 25 came back **chance**: fewer firings, each costing exactly what one costs
now. The whole of it is one term in `BacklashChance`, which is where the groundwork above predicted it would
land and why that reading was called the cleanest.

Three things were decided on top of the four-option tap, because the tap did not cover them:

- **Multiplicative, not subtractive.** Forced rather than tidy — a flat subtraction of anything at or above
  `BASE_CHANCE` takes a backlash-native enchantment at level one to *exactly zero*, and a stabiliser that makes
  Siphon perfectly safe deletes half of §9. `MIN_GROUNDING_FACTOR` was the mirror of `MAX_CHANCE`: certainty is
  out of range, and so was safety. **The second half of that was later overturned** — the user decided Grounding
  at its ceiling of 4 cancels backlash outright, so the clamp is now only what
  `full_grounding_cancels_backlash=false` restores. A dry pool keeps a small flat residual either way, which is
  what keeps *the loan is always owed* literally true.
- **It reaches the zero state, at a weaker rate.** The user's own words were "maybe with smaller % but yes".
  *Yes* because an enchantment that silently stops working when a player most wants it cannot be described
  honestly on the altar panel; *weaker* because the pool has to stay the thing that matters.
- **Altar-only, and named Grounding.** Both the user's calls. It was the obvious candidate for the discovery
  hook — harmless, and a strangely coloured line off an ordinary table is exactly what §9 describes — and the
  answer was that everything aetherial comes from the altar. *Stabiliser* reads as a noun for a thing you
  install; Grounding is a state, like every vanilla enchantment, and it is the sentence the mod already tells
  through Arcing's backlash.

**The trap above did not bite.** Grounding touches no attachment, so it is gametestable in the way Renewal was
not — four cases, each falsified, reading `AeBacklashRoll.chanceFor` rather than rolling, because §8 forbids
certainty and a test that swung until a backlash fired would be a test that sometimes does not.

**One thing is still unverified, and it needs a client:** Grounding is the only enchantment of ours that goes
on a tool, so it is the case that proves the tint is not quietly keyed to weapons. The test row is in the
section above.

## Cellar state

`aa765d09` (the intermittent gametest glitch), `2cf9d30c` (Renewal), `db1c0ec2` (the stabiliser) and `814da4b9` (extraction) are all
**done**. `af4042aa` (essence as a second xp) is still marked *doing* although its PR is merged; it is
waiting on the rendered half — the tank and the orbs — which needs a client.

**27 other entries are open**, including four fresh ideas dumped on 2026-09-21 that nobody has questioned yet:
a reach enchantment, a vision enchantment, a glowing chestplate, and essence appearing in lush caves. Each is
an `idea`, so each needs a question answered before it can be built.

---

# Picking up on 2026-09-22

## What landed

| PR | Branch | What |
| --- | --- | --- |
| **#12** | `feat/grounding-stabiliser` | **Grounding** — §9's stabiliser. Still-open 25, answered: chance, at a weaker rate once the pool is dry. |
| *(same branch)* | | **Extraction** — §5, decided, priced, and given the altar's first slot. |

## The panel did not fit, and the fix changed its shape

Reported from a client and confirmed by arithmetic: the first version was **324 to 384 pixels tall** against the
**240** an automatically scaled window guarantees. Vanilla's tallest container is 222.

It is now a fixed **280×221** on **two tabbed pages** — *Room* and *Extraction* — with the worked item beside the
tab strip so it stays visible on both, and **each role on one line** with its qualifier folded into the
right-hand figure. The tab strip is the shape §3's remaining rituals need anyway. `AltarLayoutTest` now asserts
the bounds, because the reason this shipped broken is that nothing checked.

## What needs a client, and cannot be signed off without one

The extraction pages have been **measured, not seen**. The gametests cover the operation and the wire; they
cover none of the drawing, and the drawing is all new.

```
/give @s diamond_sword[enchantments={"minecraft:sharpness":3,"minecraft:unbreaking":2}]
/give @s diamond_sword[enchantments={"minecraft:binding_curse":1,"minecraft:sharpness":3}]
/give @s netherite_pickaxe[enchantments={"aetherial:grounding":3}]
/essence set 40
```

Build an altar with **one Unbinding Stone and one Aetherial Shelf**, open it, and check:

- **the whole panel is on screen**, including at GUI scale 3 and 4 — this is the row that matters most
- `/enchant @s minecraft:sharpness 7` succeeds and **8 is refused, naming 7 as the limit**; the sword then grows
  a second bar under its durability, within half a second, without anyone opening the altar
- the tab strip reads *Room* / *Extraction*, opens on *Room*, and the **commit button is absent** there
- the worked item's well sits top-right and **does not move between pages**
- each role is **one line**: an absent one reads "no curse purging" and a present Brazier reads "4 · reach +2"
- ticking a row toggles it; the **curse row cannot be ticked** and reads "cursed" in violet
- ticking two rows with one stone says *too many for this room*, beside the button and **not under it**
- the price changes as rows are ticked, and the button greys out when it cannot be paid
- extracting empties the item's enchantment and the shelf line goes from `1 · 0/16 books` to `1 · 1/16 books`
- Grounding's name renders **violet**, not gray — it is the only one of ours on a tool, so it is also the case
  that proves the tint is not quietly keyed to weapons

## Left undone, in the order it will bite

1. **Over-cap extraction** (`e98fbd52`) — the fallible ritual §5 describes. Ordinary extraction refuses one with
   a named reason, so the gap is honest but it is a gap.
2. **Forced curse removal** (`f0a37eeb`, `41c9f121`) — §6. Extraction refuses a curse and points at a door that
   does not exist yet.
3. **Application** — the other half of the transfer verb. `AeWidenings.canPlace` and `AeCoexistence.canCoexist`
   are still written, tested and unreached, and the Pedestal is still a block that unlocks nothing.
4. **Ritual staging** (`7b358bd3`) — §3 says a ritual commits in the GUI, the GUI closes, and the thing plays
   out in the world over ticks. Extraction is instant. That is a knowing shortcut, not an oversight, and it is
   the thing to fix before there are three instant rituals to convert at once.

## The numbers nobody has played with

`ExtractionCost` holds four constants and every one is a guess: 4 + 6/level of essence, 20 + 25/level of
experience points. They were picked so the price visibly rises and so level one is not free. **Still-open 13
(books per shelf) makes the library-full path hard to reach on purpose** — sixteen books is a lot of
extractions — so that refusal is the least exercised of the ten.

---

# Integrity, and /enchant

## Integrity is wired up

**Nothing granted a pool before**, so the bar and the tooltip figure were only reachable through a hand-written
`/give`, and `AeIntegrity.spend`'s own javadoc — *a backlash fires only on an over-cap item, which always has
one* — described an intention rather than the running game.

The invariant now holds in both directions: **an item that can backlash has a pool, and an item that cannot does
not.** Granted from two places on purpose — a throttled sweep over everything a player carries (responsiveness,
and the breadth §14's *loot fades as its integrity runs out* needs), and the roll itself (correctness: a use is
the moment the budget has to exist). Hooking the enchantment write was the obvious idea and does not work —
neither `updateEnchantments` nor `setEnchantments` is handed a `RegistryAccess`, and the timing question is a
datapack lookup.

**Still-open 22's first half is answered**: the pool scales with what was borrowed. Numbers in `PoolSize`, all
provisional. **Only a backlash spends it** — not every use, which §8 rejected as durability under a second name.

### One coupling worth knowing

`NativePowerTests` sets its Stasis chestplate's pool by hand, to *one save and not two*. The grant now runs on
that piece too and will **widen** a pool smaller than what the enchantment earns. It is fine today — Stasis at
level 1 earns 12 against the test's 16 — but a tuning pass that pushes `PoolSize.BASE` above 16 makes
`stasis_will_not_save_twice_inside_its_cooldown` pass for a different reason than it was written for. The
falsification run that set `BASE = 0` found this by failing both Stasis cases, which is the clearest possible
demonstration that the two are connected.

## /enchant reaches the ceilings

`EnchantCommand` refused any level above `max_level` itself, so the only way to make a Sharpness VII for testing
was `/give` with a written component — which bypasses everything and is therefore a poor way to test anything.
A redirect on the comparison fixes it, **respecting the declared ceiling rather than removing the limit**: the
ceiling is the mod's rule, the altar is held to it, and §37's census says several vanilla enchantments flatline
well before any number a curious operator would type. `/give` remains the unlimited route.

It **cannot make the command stricter**, which is what makes it safe on every enchantment in the game rather
than only on ours — `ceilingFor` falls back to the vanilla maximum, and `clampCeiling` clamps a declared ceiling
*up* to it.

Still enforced, and deliberately not touched: `supported_items` and `exclusive_set`. So `/enchant` will not put
Protection on an elytra or Infinity beside Mending even though the altar may. Those are `AeWidenings` and
`AeCoexistence`, both **still unreached**.

## An intermittent gametest, not yet chased

`essence_scatter_adds_up` failed once during this session's falsification runs — *scattering 100 produced no
motes at all* — and then passed on three consecutive clean runs of the same commit. Nothing under test went near
essence. It looks like a second instance of the problem PR #10 already fixed once for the backlash coin: the mod
rolling its own randomness inside somebody else's gametest. `AeBacklashDice` is the shape of the fix.

---

## Where the branches are

`main` is at `8603466`. Nothing below it is merged, and it is a **three-deep stack** — each based on the one
above it, so they go in top-down or get retargeted by hand.

| PR | Branch | Based on | What |
| --- | --- | --- | --- |
| **#10** | `fix/backlash-dice` | `main` | The intermittent `runGameTestServer` failure. |
| **#11** | `feat/renewal` | `fix/backlash-dice` | Renewal, §9's passive integrity repair. |
| **#12** | `feat/grounding-stabiliser` | `feat/renewal` | Grounding, §9's stabiliser — **and §5's extraction**. |

**GitHub only auto-retargets when the base branch is deleted**, so each of these needs its base moved to `main`
by hand as the one below it merges. That is the mistake the top of this file exists to stop repeating, and #12
already hit it once: it was cut from `feat/backlash-native-powers` before that branch and six others were
merged, and had to be brought onto the tip afterwards.
