# Handoff — 2026-09-21

Where this session stopped, and what it left undone. Written at the user's request on being told to stop.
**`CLAUDE.md` is still the map of the repo; this file is only the loose ends.** Delete it once they are tied.

## The branch stack

Nothing is merged. Four PRs, and three of them are a chain — each one is based on the branch below it, so they
have to go in bottom-up or be rebased.

```
main
 ├── feat/structure-scan          PR #4   the structure scan, and what counts as a wall   (independent)
 └── feat/backlash-roll           PR #3   the backlash roll + section 7's table wired up
      └── fix/thorns-turns-inward PR #5   thorns stop going outward, + the first gametests
           └── feat/backlash-native-powers  PR #6   section 9's four powers   ← the session ended here
```

`main` is at `fcc92a4`. Both #3 and #4 branch from it cleanly and merge cleanly; #5 and #6 were checked out on
top rather than rebased, so merging #3 first is the cheap order. **The user has not said what to merge.** It
was asked once, mid-session, and answered with "start work on next tasks" — so the stack is the state they
last saw and nothing was merged on an assumption.

## What is green, and what that is worth

At `d849ba4`, on `feat/backlash-native-powers`:

| Check | State |
| --- | --- |
| `./gradlew build` | passes, 139 unit tests |
| `./gradlew runGameTestServer` | **10/10** |
| `./gradlew runData runServerData` | `removed stale: 0` on both halves |
| Live client | **booted once, nothing verified in it** — see below |

Every gametest in the repo has been **falsified**: the thing it is supposed to catch was broken on purpose,
the right test failed, and it was put back. That discipline caught one test which passed for the wrong reason
(`thorns_suppression_matches_the_stack_by_identity` — worn armour is damaged by the hit, so the copy it
compared against had drifted apart by value and the case would have passed under value matching too; the test
armour is unbreakable now). **Do not add a gametest here without falsifying it.** `CLAUDE.md` says so now.

## Left undone, in the order it will bite

### 1. The API notes are missing this session's last batch of facts

`CLAUDE.md` says a 26.2 signature verified here is written into `docs/API-NOTES-26.2.md`. That was done for the
thorns work and **not** for the powers work. These were all verified by compiling and running, and they are
currently recorded only in javadoc:

- **No `post_attack` effect is handed the damage amount.** `Enchantment.doPostAttack` gets the victim and the
  `DamageSource` and nothing else, so any enchantment taking a *fraction of a blow* cannot be data-driven at
  all. This is the fact that decided the whole architecture of section 9's powers and it is not in the notes.
- **`LivingDamageEvent.Pre` vs `.Post`.** `.Post.getHealthDamage()` is the first final figure for damage
  dealt; `.Pre.setNewDamage(0)` is how a hit is nullified after armour and effects but before health moves.
  `Pre` is the only point at which "this hit would be fatal" is true rather than a guess.
- **`#minecraft:in_enchanting_table` is the source field.** Section 9 wanted "where each one comes from,
  declared per enchantment" and assumed a new registry. Vanilla already has the tag; absence from it means the
  table never rolls it.
- **Datapack-registry datagen**: `DatapackBuiltinEntriesProvider` + `RegistryPatchGenerator.createLookup` +
  `RegistrySetBuilder`, and `Enchantment.enchantment(definition).build(key.identifier())`.
- **`EntityTypes` is plural at 26.2** and `Zombie` moved to `net.minecraft.world.entity.monster.zombie` — both
  *are* already written into the notes, under the gametest section.

### 2. Nothing in section 9 has been looked at in a client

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
