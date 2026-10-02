# Development guide

> API references, verification commands, development workflow, and repository-specific Git guidance moved out of CLAUDE.md on 2026-09-25.

## 26.2 API facts

The shared notebook is **`../VanillaStorage/docs/API-NOTES-26.2.md`**. Read it before writing 26.2 code. It covers
changes such as `ResourceLocation` → `Identifier`, retained-mode GUI rendering, data-driven gametests, and the
absence of `render_type` in block models.

Record signatures verified while working in this repository in **`docs/API-NOTES-26.2.md`**. Do not write into a
sibling repository just because the shared notebook lives there. Never guess a 26.2 signature. Decompiled
sources are in the shared Gradle cache; `C:\mc\CLAUDE.md` has the PowerShell for pulling one file out of the
sources jar.

## The verify loop

```
./gradlew build                 # compiles and runs the unit tests — this must pass before any commit
./gradlew runGameTestServer     # the in-world tests; headless, ~15s, and the only check a mixin cannot fake
./gradlew runJeiGameTestServer  # separate fixture: pinned JEI jar and real Rune ingredient UID checks
./gradlew runClient             # dev client; syncDevMods brings in ../VanillaStorage/mods first
./gradlew runData runServerData # BOTH, and never with a client open
./gradlew deployJar             # into the launcher profile named by aetherialDeployDir
```

`syncDevMods` takes its jars from `devModsDir` in `gradle.properties`, which points at the workspace's shared
set (JEI, Jade, Sodium, the Sophisticated trio, …). A local `mods/` folder here overrides it. Reuse the shared
jars rather than downloading fresh ones — version skew between two dev clients wastes a test round.

`runGameTestServer` uses `run/gameTestServer` as its game directory, separate from the client/server `run/mods`
folder. The compatibility jars do not enter the gametest suite, where mock-player tests must run without them.

`runJeiGameTestServer` uses `run/jeiGameTestServer` and copies only the JEI jar pinned by `jei_version` from
`mods/` or `devModsDir`. Its additional regression calls the actual JEI subtype registration and stack helper
over the creative Rune catalogue in both ingredient and recipe contexts. The normal suite proves JEI is optional;
the separate fixture proves all 12 Rune ingredient identities survive JEI deduplication. Rendering stays manual.

⚠ **Datagen with a dev client open leaves the client with new data and old classes**, and the first thing that
breaks is mining. If a test report says blocks are unbreakable, ask whether datagen ran under a live client
before believing the report.

⚠ **`./gradlew build` with a dev client open is the same hazard and looks like a mod bug.** `runClient` runs
straight out of `build/classes/java/main`, so a rebuild rewrites class files under the live JVM. Anything
already loaded keeps running; the next class the client loads for the _first_ time comes from the new build, or
is caught mid-write, and you get

```
java.lang.NoClassDefFoundError: aetherial/client/screen/AltarScreen$1
Caused by: java.lang.ClassNotFoundException: aetherial.client.screen.AltarScreen$1
```

**The `$1` is the tell.** It is a synthetic — an enum switch-map or an anonymous class — which is loaded lazily
the first time that switch runs, often minutes after the screen opened. So the crash lands nowhere near the
edit and reads as a bug in whatever the player happened to click. This cost a test round on 2026-09-22: the
report was "crashed on pedestal open" and the stack was the altar's room page, rewritten by a build in the same
second. **Check the `.class` mtimes against the crash timestamp before believing any report of a
`NoClassDefFoundError` on our own class.**

Stopping the Gradle task is **not** enough — it kills the wrapper and leaves the spawned Minecraft JVM running.
Close the client window, or check for a stray `java` process, before rebuilding.

**Claude has no client.** Anything that needs a _rendered_ world — a colour, a bar, a model — goes back to the
user as a test row, not as a claim that it works. Anything that needs a live world but not a rendered one is a
**gametest**, and `runGameTestServer` is headless and takes fifteen seconds: reach for it before handing back
a test row. A behaviour nobody can see is not the same problem as a behaviour nobody can render.

**Falsify a gametest before trusting it.** Break the thing it is supposed to catch, watch that exact test
fail, put it back. Twice now that has caught a test which passed for the wrong reason — see
`ThornsBacklashTests`, where the identity case only became a real test once the armour was made unbreakable.

**Every gametest runs with the backlash dice held to `NEVER`**, installed by `AeGameTests.onRegisterTests`. Do
not remove it: before it existed the mod rolled its own 5% coin inside cases about something else, cancelled
the event they were asserting on, and produced a failure that moved around and never reproduced. A case that
wants a backlash holds `AeBacklashDice.ALWAYS` itself and restores **what was there before**, not null — see
`BacklashRollTests`.

## How to work here

The workspace conventions in `C:\mc\CLAUDE.md` apply in full. The ones that bite most often:

- **Comments explain _why_, at length, and never _what_.** Every non-obvious decision carries the alternative
  that lost. If a fix corrects an earlier mistake, the comment says what the mistake was.
- **Keep game-free logic game-free.** The tier table, level arithmetic and tooltip ordering belong in classes
  with no `net.minecraft` imports, so they unit-test instantly. A logic bug found in testing leaves a test
  behind.
- Formatting: 4 spaces, ~120 columns, `this.` on instance members, `final` on fields that are.
- Report faithfully. Not tested means not tested.

### Plan every change; delegate only for concurrent work (the user's rule, 2026-09-30)

**Plan every change before editing and work inline by default.** Delegate only when multiple independent tasks
need to be done concurrently. A single feature or fix stays in the main session; separating planning,
implementation, and review is not a reason to create a subagent.

1. **Plan.** Record the goal, files, decisions, validation, branch base, and intended commit before editing.
   Include the relevant spec sections, Cellar entry, and user decisions where applicable. Anything two readings
   would build differently is a question for the user first, not a line in the plan.
2. **Build.** Implement and verify the change inline. When concurrent independent work warrants delegation, hand
   each task's plan to an implementer following `.claude/agents/aetherial-implementer.md`. Use only `gpt-6-sol`,
   with reasoning effort no higher than `high`, as required by `AGENTS.md`. Give parallel agents disjoint files
   or isolated worktrees so edits and builds cannot collide.
3. **Review.** Inspect the diff and validation before publishing. For delegated work, review the agent's report
   and repeat checks when its evidence is not conclusive.
4. **Publish.** The main session handles pushes, PRs, and Cellar updates; delegated agents never push.

## Git

Git user is `Michu`. **No `Co-Authored-By: Claude` trailer, no "Generated with Claude Code" line, no attribution
of any kind** on commits or PR bodies. The history is the user's.

Branch named for the work, one fix or feature per commit, build passes before committing.

**Standing authorisation to branch, commit and open PRs in this repo**, granted 2026-09-20 — the same grant
VanillaStorage carries. No need to ask per commit. **Force-push, hard reset and history rewriting always need
asking**, and so does anything that would discard work that is not Claude's own.
