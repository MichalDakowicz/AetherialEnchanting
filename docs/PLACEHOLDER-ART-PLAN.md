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
