# Aetherial Enchanting — working notes for Claude

Read `C:\mc\CLAUDE.md` first: it pins the Minecraft/NeoForge version for every mod in the workspace and says
where the shared 26.2 API knowledge lives. This file is about *this repo*.

## What this is

A NeoForge mod, id `aetherial`, for **Minecraft 26.2 / NeoForge 26.2.x**, Java 25.

**The spec does not exist yet.** As of 2026-09-20 the mod is three one-line thoughts in Cellar (project
`aetherial enchanting`) plus the base mod layer in this repo. The thoughts, verbatim:

- *tier up magical enchant system that allows for extended enchant levels for certain enchants*
- *custom vanilla feel powerful enchants (separate tier and enchant color on tooltip)*
- `https://www.youtube.com/shorts/2ATNsC-CJ68` — a reference the user dumped; nobody has watched it in a
  session yet, and its content is not recorded anywhere.

So the direction is: **raise the level ceiling on chosen vanilla enchantments, and make the extra levels legible
on the tooltip** — a tier, shown separately from the enchantment name, with its own colour. Everything past that
sentence is undecided. These are `idea` entries in Cellar, which means *ask before building*, not *guess*.

Open questions, none of them answered yet — do not pick an answer silently:

1. Which enchantments get extra levels, and how far past the vanilla maximum.
2. How a player gets a tiered enchantment: the enchanting table at high bookshelf counts, the anvil, a new
   block, a treasure-only drop, or some combination.
3. What "tier" means mechanically — is it the level past vanilla's cap, or a separate axis that multiplies a
   normal level?
4. Whether tiered enchantments are new registry entries or the vanilla ones with a raised `max_level`. This one
   decides most of the codebase, and it decides compatibility with every other enchantment mod.
5. Whether the tooltip colour is per-tier or per-enchantment, and whether it replaces the vanilla enchantment
   name colour or sits beside it.

When one of these gets answered, write it down — in `docs/OVERVIEW.md` once there is one, and back into the
Cellar entry with `cellar_answer_question` so the entry keeps the question and the answer together.

## What is in the repo right now

The base mod layer and nothing else. It compiles, it boots, it registers an empty item registry and one
creative tab.

| Path | What it is |
| --- | --- |
| `AetherialEnchanting.java` | `@Mod` entry point. Registration only — anything needing a live level goes on an event handler. |
| `registry/AeRegistries.java` | The one place deferred registers meet the mod bus. Add new holders here. |
| `registry/AeItems.java` | Empty `DeferredRegister.Items`. The creative tab already reads from it. |
| `registry/AeCreativeTab.java` | One tab, fed from `AeItems.ITEMS.getEntries()`, icon borrowed from vanilla until the mod has a signature item. |
| `data/AeDataGeneration.java` | The split `GatherDataEvent` entry point. Client and server halves are separate runs. |
| `data/AeModels.java` | Empty `ModelProvider`. Exists so the first item cannot be given a hand-written JSON. |

Class prefix is `Ae`. Not `AE` — in this corner of modding that reads as Applied Energistics.

## 26.2 API facts

They live in **`../VanillaStorage/docs/API-NOTES-26.2.md`**, which is the workspace's notebook rather than that
mod's file. 26.x renamed a great deal (`ResourceLocation` → `Identifier`, retained-mode GUI rendering,
data-driven gametests, no `render_type` in block models). **Read it before writing 26.2 code, and add to it
whenever you verify a signature here** — a fact checked in this repo is worth the same in the next one.

Never guess a 26.2 signature. The decompiled sources are in the shared Gradle cache; `C:\mc\CLAUDE.md` has the
PowerShell for pulling one file out of the sources jar.

## The verify loop

```
./gradlew build                 # compiles and runs the unit tests — this must pass before any commit
./gradlew runClient             # dev client; syncDevMods brings in ../VanillaStorage/mods first
./gradlew runData runServerData # BOTH, and never with a client open
./gradlew deployJar             # into the launcher profile named by aetherialDeployDir
```

`syncDevMods` takes its jars from `devModsDir` in `gradle.properties`, which points at the workspace's shared
set (JEI, Jade, Sodium, the Sophisticated trio, …). A local `mods/` folder here overrides it. Reuse the shared
jars rather than downloading fresh ones — version skew between two dev clients wastes a test round.

⚠ **Datagen with a dev client open leaves the client with new data and old classes**, and the first thing that
breaks is mining. If a test report says blocks are unbreakable, ask whether datagen ran under a live client
before believing the report.

**Claude has no client.** Anything that needs a live world goes back to the user as a test row, not as a claim
that it works.

## How to work here

The workspace conventions in `C:\mc\CLAUDE.md` apply in full. The ones that bite most often:

- **Comments explain *why*, at length, and never *what*.** Every non-obvious decision carries the alternative
  that lost. If a fix corrects an earlier mistake, the comment says what the mistake was.
- **Keep game-free logic game-free.** The tier table, level arithmetic and tooltip ordering belong in classes
  with no `net.minecraft` imports, so they unit-test instantly. A logic bug found in testing leaves a test
  behind.
- Formatting: 4 spaces, ~120 columns, `this.` on instance members, `final` on fields that are.
- Report faithfully. Not tested means not tested.

## Git

Git user is `Michu`. **No `Co-Authored-By: Claude` trailer, no "Generated with Claude Code" line, no attribution
of any kind** on commits or PR bodies. The history is the user's.

Branch named for the work, one fix or feature per commit, build passes before committing.

**Claude asks before committing in this repo.** VanillaStorage grants standing authorisation to branch and
commit; a new project does not inherit it (`C:\mc\CLAUDE.md`). Replace this paragraph with the standing grant
once the user says so.
