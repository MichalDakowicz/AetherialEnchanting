# Reviewed enchantment implementation

Authorized on 2026-10-02: implement this reference, runes sharing the approved rune base, artifacts, and
Cellar entries 8f3ee8d7, 53919e96, and 72d3d0f7. Questions are recorded here for later review; development
continues without interrupting the user. All current artifact, ingredient, and rune-base artwork is approved.

## Change plan

Base: docs/enchantment-design-review at 4606124. Branch: feat/reviewed-enchants-runes-artifacts.

| Change | Goal and files | Validation | Intended commit |
| --- | --- | --- | --- |
| Reviewed powers | Classification and reviewed core, Airborn, and Vision behavior in enchant handlers, data, and focused tests | Unit tests and headless game tests for changed behavior | feat: implement reviewed enchantment powers and backlash |
| Artifact discovery | New artifact package, items, discovery entities, mob/chest rewards, optional altar crafts, data, and focused tests | Pool boundaries, eligibility, persistent claims, and recipes | feat: add findable artifacts and altar recipes |
| Lookup | Separate category, carrier, origin, and ordinary/altar-only access in lookup and descriptions | Search/filter unit tests and registry-based game tests | feat: separate enchantment category and acquisition filters |
| Rune integration | Rune carrier, separate application block/menu, extraction/storage/transfer, artifact gates, registration, models, and player guidance | Build, datagen, gate/transfer/refusal game tests | feat: add rune crafting application and artifact gates |
| Reference update | Record implementation, approved artwork, remaining tuning decisions, and client verification list | Document links and final source/reference audit | docs: record reviewed enchantment implementation and tuning |

Main session owns integration, builds, commits, Cellar, and this document. Concurrent work uses disjoint
files; no parallel Gradle runs or registry edits.

## Development choices to review later

The user approved implementation of the complete reference. Explicit proposed defaults are used where
available. These are reversible tuning choices, not additional enchantments or artifact gates.

- Artifact consumption: use the documented one-use preparation model. Prepared carriers and extraction
  transfer the paid power; no second artifact fee. Newly crossing an upper-level gate pays once.
- Optional vanilla-tier artifact gates: leave unapplied because no exact steps were selected.
- Future-enchantment intake: preserve as intake; named ideas without behavior specifications are not
  fabricated into gameplay. The registered roster is the implementation target.
- Rune block: implement a standalone workstation first; no unspecified multiblock requirement.
- Stasis unsafe increased damage: skip backlash when the increased post-mitigation result could be fatal.
- Aim Assist deviation: use one shared yaw/pitch offset per volley; exact angular bounds are recorded with
  the implementation after verification.
- Soulbound integrity rounding: floor 10% of the maximum, with a minimum of one point for a positive pool.
- Airborn early end and world encounter frequency: select bounded starting values, then record them here
  and beside their implementation. No activation denial or inaccessible discovery prerequisite.
- Looting: artifact rewards use the listed absolute chances without a Looting multiplier.
- Blank carriers: a blank calcite rune is crafted from calcite and amethyst. Rune extraction consumes a
  blank rune from the existing carrier cabinet; book extraction still consumes an ordinary book. Shelves
  store both prepared carriers. Rune powers are exclusive to physical runes, including vanilla creative/search
  factory results. Legacy books migrate in player inventories and when shelves load; mixed ordinary cargo,
  names and wing wear survive. Inscriber inputs and shelf filing reject Rune books.
- Rune application: use the existing library-transfer essence/experience price at a standalone Rune
  Inscriber, with no second artifact payment. Crafting rune powers directly onto equipment at the altar is
  replaced by rune preparation followed by that workstation.

### Rune integration files and checks

New `aetherial/rune` carrier and application services, `RuneInscriberBlock`, `RuneMenu`, `RuneScreen`,
existing registry holders, inscription/extraction/ritual paths, shelf and blank-carrier storage, altar UI,
models/recipes, and focused game tests. Check refusal without payment, physical rune consumption, wing-wear
transfer, mixed-carrier extraction, shelf persistence, and artifact-gate bypasses. Intended commit:
`feat: add rune crafting application and artifact gates`.

## Validation and completion

The reviewed registered roster is implemented: 24 Aetherial and 17 Standard enchantments, five Rune powers
sharing the approved base, 20 final artifacts, three ingredients, six persistent encounters, eight optional
altar recipes and 21 artifact gates. Rune preparation, application, physical extraction, shelf storage and
legacy conversion preserve paid gates and Phantom Mantle wing wear. Lookup separates category, carrier,
access and origin. The guide explains rune use, artifact crafting and all discovery routes.

Final verification on 2026-10-02:

| Check | Result |
| --- | --- |
| `runData runServerData build runGameTestServer` | Passed with restored final source; no server resource errors |
| Unit tests | 553 passed; zero failures, errors or skipped tests |
| Required gameplay tests | All 361 passed |
| Resource JSON | All 229 main/generated JSON files parsed |
| Item dimensions | Native 16x16; only the approved shared Rune base is 32x32 |
| Storm Plume | Matches the corrected user attachment byte for byte and survives deterministic regeneration |
| Artwork regeneration | All 44 native/preview PNG hashes remained stable on repeated generation |
| Review document links | No broken local links |
| Git whitespace check | Passed |

The jar is `build/libs/aetherial-0.1.0.jar`. Rendered UI, movement prediction and relic visual/audio checks
remain in [Later tuning review](REVIEW-CHOICES.md); headless verification does not claim client appearance.

Requested Cellar entries `8f3ee8d7`, `72d3d0f7` and `53919e96` are settled as done. Gameplay is committed as
`b78414f`; the corrected approved artwork/source update is `a871b76`. The remaining reference changes are
grouped in `docs: record reviewed enchantment implementation and tuning`.

The new transaction tests cover free refusals, exact rune/artifact/currency payments, shelf persistence,
wing-wear transfer, extraction carrier selection, paid upper-gate transfer and unpaid anvil-merge refusal.
Artifact tests cover real registered chest loot, mob pool eligibility, all recipes and shared persistent claims.

### Falsification results

Temporary faults were restored byte for byte before final verification and are absent from commits.

| Temporary fault | Regression observed |
| --- | --- |
| Omit physical Rune consumption | Rune application and Phantom Mantle shelf-transfer tests failed |
| Remove the registered artifact chest modifier | Real registered chest-loot test failed |
| Disable saved Ricochet weapon lookup | Original firing-bow payment after projectile reload failed |
| Omit the firing-bow identity event hook | Natural bow launch and identical-bow offhand payment tests failed |

### Development change records

The first full gameplay run found two old wire fixtures missing the new blank-rune field. Those fixtures
were corrected and transaction checks were added without weakening the decoder. The following plans record
the completed changes and their intended checks.

Validation follow-up plan: update `AltarMenuTests`, add `RuneGameTests`, and register the tests. Check artifact
refusal/payment, shared carrier identity, Rune Inscriber transfer, wing-wear persistence, inert cargo, mixed
extraction, and blank-carrier storage. Keep models in generated resources to avoid duplicate packaged paths.
Intended commit remains `feat: add rune crafting application and artifact gates`.

Client visual checks remain distinct from headless gameplay verification.

Player guidance follow-up: preserve blank-rune stacking while making prepared runes unstackable; prevent
legacy books from upgrading Rune powers through an anvil; show both blank stocks and artifact names in the
altar; add guide chapters for rune and artifact workflows. Files: carrier/application guards, altar screen,
guide/resource generator, and focused integration tests. Validate exact stack limits, wire stock, gate
refusals, and language coverage. Commit with the integrated rune feature.

Falsification plan: temporarily omit the physical consumption line in `AeRuneApplication`, run the real
gameplay suite, require the exact application and mantle-transfer tests to fail, then restore the byte-for-byte
source backup and rerun validation. The temporary mutant must never enter a commit.

Final reference plan: update the project snapshot, append verified 26.2 signatures to the project API notes,
and record results, reversible tuning and client check rows here. Preserve older implementation history with
an explicit pointer to the reviewed reference. Intended documentation commit: `docs: record reviewed
enchantment implementation and tuning`.

Loot falsification plan: temporarily move only `data/aetherial/loot_modifiers/artifact_chests.json` to the
ignored build directory, require the registered real-chest loot test to fail, restore the resource in
`finally`, then rerun build and the complete gameplay suite. No mutant or missing resource may be committed.

Commit grouping: the registered systems now reference each other directly, so ship their implementation,
resources and tests together as `feat: implement reviewed enchantments runes and artifacts`. Follow with
the independent approved artwork/source update and the consolidated reference/verification documentation.

Saved-arrow falsification plan: temporarily disable Ricochet's uncached UUID inventory lookup in
`AeRicochet`, require `ricochet_reload_charges_original_weapon` to fail while existing live-arrow behavior
remains, restore the exact source bytes, and rerun the final checks.

Discovery guidance plan: add a translation-backed artifact find chapter to `GuideContent` and
`generate_review_resources.py`, naming every implemented mob, chest and relic route. Validate guide text
coverage and resource parsing, then include it in the integrated feature commit.

Offhand falsification plan: temporarily omit the live firing-bow identity assignment in
`AeBacklashHandler`, require `ricochet_identical_bows_offhand_pays_offhand` to fail, restore the exact source
bytes in `finally`, and rerun build and the complete game suite before committing. This checks that the
offhand regression exercises the real firing event rather than a manually assigned weapon identity.
