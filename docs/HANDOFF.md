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

**Superseded on 2026-09-21 evening.** On `feat/renewal`: **266 unit tests**, **39/39** gametests, datagen clean
on both halves. `main` is at `8603466`, with two branches open above it — see *Where the branches are* at the
bottom of this file.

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

## The stabiliser — teed up, blocked on one answer

This is the natural next build and the groundwork is done, so it should be short once the question is answered.

**The question is already in the cellar** (`db1c0ec2`, blocked with question `aaf6e9a7`) — it is a four-option
tap, so answering it takes a moment and unblocks the whole thing. It is **still-open 25**.

### What it is

Section 9: *an aetherial enchantment that lowers backlash chance or slows integrity drain. It competes for the
same item slots as everything else, creating the mod's central build tension: spend a slot on power, or on not
being punished for it.* That slot competition needs **nothing implemented** — it falls out of items having
finite enchantment slots already.

It is **Renewal's sibling and deliberately not Renewal**: one prevents the damage, the other repairs it, and a
player should be able to take either or spend two slots on both. Renewal is now built, so the pair is half
done and the second half has a worked example to copy.

### The three readings, and what each costs to build

| Reading | Where it lands | Notes |
| --- | --- | --- |
| **Chance** | one term in `BacklashChance.chance(depth, depleted)` | Cleanest. That class is already the single home for these numbers and is game-free and unit-tested, so the whole change is testable without a game. |
| **Drain** | `AeBacklashRoll` spends less; the drain figure is also already in `BacklashChance` | Plays as endurance rather than safety. Note it interacts oddly with the zero state — harder to reach zero, identical once there. |
| **Both, by level** | both of the above | §9's wording is "chance **or** drain", so this reads it as both. Strictly better than either single axis at the same slot cost, and twice as much to tune. |
| **Severity** | nowhere clean | **The weakest fit, and worth saying out loud before it is picked.** §7's consequences are binary — the swing is cancelled, the drop is consumed — so there is no magnitude to halve. It would need new partial-consequence rules written per flavour in `BacklashFlavour` / `BacklashEffects` before it could mean anything at all. |

### What the build needs whichever way it goes

- The roll already has the stack in hand — `AeBacklashRoll.forEachDangerous` walks that item's enchantments —
  so reading a stabiliser level off the same stack costs nothing structurally.
- An entry in `AeEnchantments` + datagen + a line in `en_us.json`. **Copy Renewal's**, which is the closest
  shape: `AeEnchantments.RENEWAL` and the comment block above it explain every field choice.
- **No `enchantment_backlash` entry and no ceiling**, for the same reason Renewal has neither: an enchantment
  whose job is fighting instability must not be a source of it, and that combination is what makes it
  impossible rather than merely unlikely.
- Numbers go in **one home** and at no call site — `BacklashChance` if it is chance or drain. That is the
  repo's rule and still-open 21/22 are the reason for it.
- Falsify every gametest. And see below for a trap that will bite this one specifically.

### The trap waiting for it

Anything that reads a **synced attachment** — essence is one — is **unreachable from a gametest** on a
`makeMockServerPlayer`. Not just writing it: the first `getData` materialises the default and syncs it, so
reading throws too. That is corrected and written up in `docs/API-NOTES-26.2.md` under *the trap this leaves
in gametests*, and `RenewalTests` records the two test versions that died on it — including one that
**passed with its guards deliberately removed**, because it posted a hundred tick events inside a single game
tick and the clock it depended on reads game time, which does not move mid-tick.

The stabiliser probably touches no attachment at all, in which case it is gametestable in a way Renewal was
not. Worth checking before assuming either way.

## Cellar state

`aa765d09` (the intermittent gametest glitch) and `2cf9d30c` (Renewal) are **done**. `db1c0ec2` (the
stabiliser) is **blocked on the question above** — answering it is the one thing that has to happen before
work restarts. `af4042aa` (essence as a second xp) is still marked *doing* although its PR is merged; it is
waiting on the rendered half — the tank and the orbs — which needs a client.

**27 other entries are open**, including four fresh ideas dumped on 2026-09-21 that nobody has questioned yet:
a reach enchantment, a vision enchantment, a glowing chestplate, and essence appearing in lush caves. Each is
an `idea`, so each needs a question answered before it can be built.
