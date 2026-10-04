# Aetherial Enchanting — project guide

Read `C:\mc\CLAUDE.md` for workspace-wide setup and conventions. This file is the short entry point for this repository.

## Project

NeoForge mod `aetherial` for **Minecraft 26.2 / NeoForge 26.2.x**, Java 25.
Both extended levels on existing enchantments and new vanilla-style enchantments are in scope.
Their shared theme is instability: borrowed power carries a cost.

## Decisions to preserve

- An enchantment's level is its tier; there is no separate per-item tier axis.
- No vanilla files are overridden. Over-cap levels are written to the enchantment component;
  `max_level` gates generation paths.
- Backlash spends the separate integrity pool, never item durability.
- Each enchantment declares its own ceiling; there is no global `+N` rule.

For an open design question, ask before deciding; record the answer in the relevant spec and Cellar entry.
Class prefix: `Ae`, not `AE`.

## Implementation snapshot

The project has moved well beyond the base mod layer. Major systems recorded as built include:

- Over-cap levels, curated ceilings for vanilla enchantments, item support widenings, and selected coexistence pairs.
- The integrity pool and action-specific backlash, including Thorns suppression.
- Four backlash-native enchantments: Siphon, Echo, Arcing, and Stasis; plus Grounding as a stabilizer.
- Seven single-level altar-only curses: Fragility, Slippery Hands, the Risen, Volatility, Burden, Overreach, and Dusk.
- Ordinary and risky over-cap extraction, curse removal, and the Unbreaking seal that preserves wear and owed Mending.
- Altar room surveys and menus, shelf-backed library storage, and the essence pool and display.
- Reviewed effect-based categories: 28 Aetherial and 30 Standard; five core Rune carriers with a separate
  Rune Inscriber, physical extraction/storage and preserved Phantom Mantle wing wear.
- Seventeen Cellar additions, including Frostbite, Lightning Strike, Shepherd, Curator and Magnet; mounted
  Frost Walker support. Approved behavior and client checks live in `docs/enchantment-review/05-new-enchantments.md`.
- Twenty findable artifacts, three special ingredients, six persistent world encounters, eight altar
  recipes and twenty-one first-entry artifact gates. Acquisition, carrier, category and origin filters are separate.

Use the implementation notes for the detailed state, edge cases, and test history. Check the source before
treating an old status note as current. Treat values marked provisional as tuning decisions, not settled rules.

## Documentation map

- [Spec index](docs/OVERVIEW.md) — read the relevant section page under `docs/overview/` by title before proposing changes.
- [Open questions](docs/overview/OPEN-QUESTIONS.md) — unresolved decisions; ask before choosing.
- [Parked ideas](docs/IDEAS.md) — deliberately out of scope unless the user revives them.
- [Implementation notes](docs/IMPLEMENTATION-NOTES.md) — detailed implementation status, rationale, and verification history; read only the relevant parts.
- [Development guide](docs/DEVELOPMENT.md) — API pointers, build and test commands, workflow, and Git conventions.
- [Shared 26.2 API notebook](../VanillaStorage/docs/API-NOTES-26.2.md) — read before writing 26.2 code; never guess signatures.
- [Project API notes](docs/API-NOTES-26.2.md) — record facts verified while working in this repository.
- [Implementer instructions](.claude/agents/aetherial-implementer.md) — optional parallel implementation role and constraints.

The [reviewed enchantment reference](docs/enchantment-review/README.md) takes precedence over older
implementation-era descriptions for its subjects. [Implementation choices and verification](docs/enchantment-review/IMPLEMENTATION.md)
record the authorized defaults and remaining tuning/client checks.

## Artwork

- Generate all project artwork through deterministic code. Never use image_gen, other generative image tools,
  hosted image-generation APIs, or AI-generated images for this project.
- Study the pinned vanilla Minecraft textures before drawing. Keep original art close to vanilla through native
  pixel dimensions, compact silhouettes, small material palettes, deliberate shading, and hard pixel edges.
- Keep drawing sources in tools/ so sprites and previews can be regenerated and adjusted locally.
- Item, artifact, and ingredient sprites must be native 16x16. The rune carrier and its glyph examples
  are the sole authorized 32x32 exception: build the stone tablet and mineral vein from doubled 16px
  pixels, reserving finer pixels for readable glyphs. Do not create other 32x32 sprites or higher-resolution sources.
  Large documentation previews may only use integer nearest-neighbor enlargement.
  Skybound Heart candidate A is the approved style reference.

## Before changing code

- Read the relevant spec pages and the matching Cellar work item. The spec holds decisions; the Cellar entry tracks the subsystem work.
- Plan the goal, files, decisions, validation, branch base, and intended commit before editing. Ask when two readings would lead to different behavior.
- Work inline by default. Delegate only when multiple independent tasks need concurrent work; use `gpt-6-sol`
  with reasoning effort no higher than `high`, as required by `AGENTS.md`.
- Keep game-free rules and arithmetic outside `net.minecraft` classes where practical. Comments explain why a decision won, not what the code does.
- Report verification accurately. A unit test does not prove rendered UI; use gametests for live behavior and leave visual checks for a client.

## Verification essentials

- Run `./gradlew build` before committing and `./gradlew runGameTestServer` for in-world behavior; the detailed loop is in the development guide.
- Do not run datagen or rebuild while `runClient` is open. Stop the Minecraft JVM before rebuilding; stopping Gradle alone can leave it running.
- Gametests hold backlash dice at `NEVER` by default. Tests that need a backlash must set and restore the dice explicitly.

## Git

Use a branch named for the work and keep each commit to one fix or feature. Do not add assistant attribution to commits or PRs.
Branching, commits, and PRs are authorized for this repository. Force-pushes, hard resets, history rewrites, and discarding others' work require explicit approval.
