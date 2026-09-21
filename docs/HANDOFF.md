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
```

Expect: the name **violet**, not gray; the numeral vanilla-gray at level 1 (depth 0, nothing borrowed yet).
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
**16** (the passive-repair enchantment's name and rate), **25** (what the stabiliser reduces), and everything
about the magician, the rituals and the structure numbers.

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
