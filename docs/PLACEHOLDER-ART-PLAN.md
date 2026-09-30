# Distinct placeholder art — 2026-09-30

- Goal: replace flat diagnostic art with readable code-generated pixel textures and simple ritual-block silhouettes.
- Authority: current user request; Cellar `085903af` covers the broader graphics work. These remain provisional art.
- Base: `b321538` (`feat/ranged-enchantments`), then workflow update `d2c1cab`; branch `feat/distinct-placeholder-art`.
- Files: `tools/generate_block_art.py`, existing storage-art generator, block textures, two item sprites, main-resource
  block models, `AeModels`, block shapes/registration, art README, implementation/API notes, and preview PNG.
- Decisions: violet slate altar; fractured extraction tablet; ivory pedestal; copper fire bowl; cyan tiered ward;
  wood library shelf; separate blank-book cabinet and reagent drawers. All models stay within one block.
  Keep existing UI, block IDs, item displays, hardness, light levels, inventories, and ritual logic.
- Implementation: work inline. Static vanilla JSON models survive datagen through non-template block references.
  Five non-cube blocks get matching selection/collision shapes and `noOcclusion`; fire has no collision.
- Validation: deterministic generator rerun; JSON/PNG/reference/UV checks; offline contact sheet and model preview;
  client/server datagen; full build and existing headless gametests. Rendered client appearance needs user review.
- Intended commit: `feat: add distinct placeholder textures and ritual block models`.

## User correction before the art commit

- The first 32px violet/bronze/wood pass looked like a texture pack rather than Minecraft mod blocks.
- Revised goal: native 16px vanilla geode materials — calcite, smooth basalt, amethyst — with restrained
  custom crystal inlays. Reuse actual Minecraft textures from the local patched artifact, not invented grain.
- Scope: generator, existing Tome/storage generator entry points, generated block/item textures and JSON models,
  preview, Python cache ignore rule, and art documentation. Keep the
  five collision silhouettes and all gameplay. Delete superseded material PNGs owned by this uncommitted pass.
- Models use vanilla base sprites directly where no custom detail is needed. Brazier keeps recognizable vanilla
  fire above an amethyst fuel bed. Storage distinctions come from books/reagent contents rather than filigree.
- Validation: inspect the revised preview, validate local and vanilla references/UVs/shape correspondence,
  confirm repeatable output, and build. Existing 484 unit tests and 231 gametests passed for the shape integration;
  repeat the in-world suite only if geometry or behavior changes.
- Intended commit remains the single placeholder-art feature commit above.

## Verification

- Final offline preview visually inspected after the geode revision; native 16px grain retained on side UVs.
- Thirty generated model/texture/preview assets reproduced byte-for-byte across two full generator reruns;
  both older generator entry points preserved the new art.
- Generator validated PNG modes, dimensions, local/vanilla texture references, UV bounds and all five Java
  collision shapes against the model cuboids. The two decorative fire planes have no collision box.
- Final `runData runServerData build` passed; datagen did not replace the main-resource models.
- Build passed all 484 unit tests. `runGameTestServer` passed all 231 required tests after shape integration;
  subsequent geode revisions changed texture references and UVs, not geometry or Java behavior.
- Packaged jar checked for all eight blockstate/model/item chains, all three local item sprites, and duplicate
  resources. No duplicates or missing local resources found.
- Rendered Minecraft client appearance, animation, inventory models and held items remain untested.

## Texture-detail correction after `cdfddee`

- Goal: make the textures recognizable new mod art, not vanilla material swaps on new shapes. Preserve the
  calcite/smooth-basalt/amethyst palette and native 16×16 resolution.
- User constraints: use even-width/even-height motifs around the midpoint between pixels 7 and 8;
  no one-pixel decorative marks, no diamonds, and no motifs centered on pixel 7 as if the canvas were 15×15.
- Scope: Python block/item drawing functions and preview, generated block/item PNGs, model material/UV
  references where required to expose the new details, block-art README and current implementation notes.
  Existing geometry, Java collision shapes, inventories, gameplay and UI stay unchanged.
- Design: use an 8×8 design grid expanded to 2×2 pixel cells for carved bands, square channels, paired crystal
  seams and block-specific reliefs. Natural geode grain remains native 16px underneath these custom patterns.
  Add custom dressed-stone surfaces for supports as well as worktops; retain recognizable vanilla fire.
- Validation: inspect texture sheet and model preview; validate 16×16 dimensions, even-cell motif masks and
  midpoint symmetry where intended, UVs/references and unchanged collision geometry; compare generator reruns;
  run client/server datagen and build. No behavior changes require new gametests.
- Branch: continue `feat/distinct-placeholder-art` from `cdfddee`.
- Intended commit: `feat: add detailed geode textures with even pixel motifs`.

## Expanded block and sprite request

- Goal: finish the custom even-cell art and give ritual storage a real adaptive front display and open top.
- Decisions from the user: netherrack in the brazier's fire bed; wooden shelf and book cabinet with amethyst
  patches; a broad altar distinct from pillars; a standalone stone-notebook guide sprite with an amethyst seam.
  The ritual front must render real item sprites and summed counts, with one field per occupied reagent type.
  More reagent types will arrive with future recipes; layout must support them without a fixed four-field design.
- Inventory scope: retain the current four accepted reagent categories and physical slot rules for now; make
  the layout algorithm work for arbitrary category counts. Display actual stored stock, including reserved stock
  that remains in the inventory until a flight lands, matching the existing inventory semantics.
- Files: art generator, block/item PNGs, model JSONs and offline previews; `AeBlockShapes`, `RitualStorageBlock`,
  `AeBlocks`, `AeModels`, `RitualStorageRenderer`; a game-free drawer-layout helper and meaningful layout tests;
  block-state/shape/synchronization gametests where warranted, API/spec/art documentation.
- Models: altar has two separated wide supports under a broad work surface; ritual storage has a bottom, four
  walls and four rim strips, with a real central opening. Drawer front is north in model space, placed toward
  the player via horizontal facing and rotated blockstate variants. Flight origin stays above the open center.
- Parallel work: asset/model generation and runtime drawer implementation have disjoint files and can proceed
  concurrently. One `gpt-6-sol`/`high` asset builder owns Python/PNG/model JSON files; the main session owns Java,
  tests and docs, reviews the combined result and commits. No concurrent Gradle builds or agent publishing.
- Validation: even 16px motif masks and visual inspection; deterministic regeneration, model/texture/UV and
  collision checks; scalable layout/count tests; client/server datagen; full build and headless gametests,
  including falsification of new behavioral tests. Client rendering still needs an in-game check.
- Intended commit: `feat: redesign ritual blocks and add adaptive reagent drawers` on the current branch.

The asset builder failed before editing because its usage limit was reached. The main session completes
both portions inline; no parallel edits or builds remain.

## Opening-flight refinement

- Goal: make offerings rise from inside the new open bin instead of appearing above its rim.
- Scope: `RitualStorageBlockEntity.flightPosition` and the new open-bin gametest; documentation follows the result.
- Keep the existing arc, duration, destination and inventory reservation rules. Start at the center of the cavity
  at 0.65 blocks high and still land 1.05 blocks above the destination pedestal's base.
- Validation: check source/landing coordinates in the gametest, falsify the new tests, then rerun build and the
  headless suite. Intended commit remains the expanded ritual-block feature above.

## Expanded redesign verification

- Both offline previews inspected: wooden furniture, netherrack fuel, the broad altar and open storage bin,
  standalone guide/Tome silhouettes, and examples of one through four adaptive fields.
- Thirty-seven generated model/texture/preview assets reproduced byte-for-byte through two full reruns;
  older storage/Tome entry points preserved the assets and the existing storage-tab UI sprite.
- Generator checked native 16×16 RGBA PNGs, even-cell motif masks, intended midpoint symmetry, model texture
  references and UV bounds, and all six Java collision shapes against the visible solid model cuboids.
- New layout tests were falsified separately: treating zero stock as occupied, left-aligning an incomplete
  row, and imposing a four-field cap each failed its matching test. The future-roster case checks 1–25 fields.
- Each new gametest was falsified: reading only the exemplar stack failed exactly the stock-snapshot case;
  replacing the bin with full-cube collision failed exactly the opening/facing case. Restoring the old
  above-rim flight origin also failed exactly the latter case. Source files restored from saved bytes.
- Final `runData runServerData build runGameTestServer` passed: 487 unit tests and 233 required gametests.
- Jar checked for all eight block/item/model chains, the four ritual-storage facing variants, live drawer
  class/panel texture, native block/item PNGs and current source model/texture bytes. No missing or duplicate
  resources. Artifact: `build/libs/aetherial-0.1.0.jar`.
- Client packet delivery, rendered drawer orientation/scale/text, in-game animation, lighting, held items
  and inventory model appearance remain unverified. The previews illustrate assets and layout, not client output.

## Item-sprite correction after `0a2dfd7`

- Goal: preserve the original Tome and make the guide read as a stone notebook rather than loose rocks.
- Decisions: restore the bronze-edged Tome sprite from before this texture work (`b321538`) exactly, including
  its existing artwork. Give the guide a continuous dressed-calcite cover, distinct basalt edge, visible page
  block and two-pixel amethyst binding. Keep new guide motifs on the even grid at native 16×16 resolution.
- Scope: item drawing functions in `tools/generate_block_art.py` and legacy Tome-entry comments, Tome/guide PNGs, both generated previews,
  a focused item-sprite preview, art README, guide spec and implementation notes. Work inline.
- Validation: compare the Tome with its original Git blob; inspect guide silhouette and page/cover separation
  at native and enlarged sizes; check 16×16 RGBA and even guide masks, repeat generation and legacy entry point,
  then build and verify packaged sprites. No Java, model, inventory or ritual behavior changes; no new tests
  or repeated gametests needed. Build only after checking this repository's dev client is closed.
- Branch: continue `feat/distinct-placeholder-art` from `0a2dfd7`.
- Intended commit: `fix: restore original tome and refine stone guide sprite`.

### Item correction verification

- Original Tome PNG matches the `b321538` Git blob byte-for-byte.
- Refined guide and original Tome inspected at native and enlarged sizes in the focused preview; guide has
  a continuous low-contrast stone cover, two engraved bands, crystal binding and visible page block.
- Two full generator reruns and the older Tome entry point preserved all assets byte-for-byte. Native 16×16
  RGBA and binary alpha validated; the guide's even-cell masks pass the generator checks. All block PNGs remain
  identical to `0a2dfd7`.
- `build` passed all 487 unit tests. Packaged guide/Tome PNGs match source. No behavior changed, so the existing
  233-gametest result was not rerun. Minecraft client rendering remains unverified.

## Purple Tome clarification after `ba69ba4`

- Goal: restore the purple Minecraft-style book the user meant, from `cdfddee`, rather than the earlier
  bronze-edged sprite. Preserve the refined guide and all block art.
- Scope: Tome drawing function and legacy generator comments, Tome PNG, three generated previews, current
  art README/implementation notes, and this plan. Work inline on `feat/distinct-placeholder-art`.
- Validation: exact byte comparison with the `cdfddee` Tome blob, repeat generation/legacy entry point,
  unchanged guide/block PNG checks, visual preview, build and packaged-sprite comparison. No behavior changes.
- Intended commit: `fix: restore purple Minecraft-style tome sprite`.
- Result: selected Tome matches `cdfddee` byte-for-byte in source and built jar. Refined guide, essence bottle
  and all block PNGs unchanged; regeneration and legacy entry point preserve assets. Focused preview inspected.
  Build and all 487 unit tests passed. No Java or behavior changed; gametests were not rerun.
