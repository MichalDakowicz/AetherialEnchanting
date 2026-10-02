# Geode recipes and support surfaces — 2026-09-30

- Goal: modestly increase block crafting costs, with the largest increase on the altar; replace polished
  deepslate with smooth basalt. Fix the reported split obelisk cap and amethyst stripe on pedestal feet.
- Authority: current user request and its two client screenshots; graphics tracked under Cellar `085903af`.
- Branch/base: `feat/distinct-placeholder-art` from `70353ee`. Work inline.
- Scope: eight block recipe JSONs; support texture patterns and material assignments in
  `tools/generate_block_art.py`; two new 16×16 stone-support PNGs, pedestal/obelisk model JSONs and the model
  preview; guide crafting translation, component spec, art README and implementation notes. No geometry,
  Java, item art or inventory changes. The guide's ingredient list is static and must follow the recipe JSONs.
- Recipe choices: altar uses four diamonds, an enchanting table, one amethyst block, two smooth basalt and one
  calcite. Other blocks add ordinary geode supports, a little iron/wood/book cost, or the brazier's netherrack.
  Pedestal output stays two; all other block outputs stay one. Tome and guide recipes stay unchanged.
- Surface fix: support feet and stepped caps use stone-only textures instead of cropped vertical crystal
  seams. Preserve the pedestal's crystal column/offering pad and the obelisk's intentional crystal core/cap.
- Validation: inspect offline models against the supplied symptoms; verify recipe pattern/key/output/ingredient
  references and old-material removal; native 16px/even motifs, UV references and unchanged collision geometry;
  repeat generator deterministically, build, headless recipe loading/gametests and packaged resources. No new
  tests that merely repeat recipe constants. Client rendering still needs user verification.
- Intended commit: `feat: rebalance geode crafting and fix support textures`.

| Block               | Revised ingredient cost per craft                                            |
| ------------------- | ---------------------------------------------------------------------------- |
| Altar               | 4 diamonds, 1 enchanting table, 1 amethyst block, 2 smooth basalt, 1 calcite |
| Unbinding Stone     | 1 shard, 1 diamond, 1 obsidian, 2 calcite, 2 smooth basalt                   |
| Pedestal (2 output) | 1 shard, 4 smooth basalt, 2 calcite                                          |
| Shelf               | 5 books, 2 shards, 2 oak planks                                              |
| Brazier             | 4 amethyst shards, 1 campfire, 1 netherrack, 2 smooth basalt, 1 calcite      |
| Warding Obelisk     | 3 shards, 1 diamond, 1 obsidian, 2 calcite, 2 smooth basalt                  |
| Book Storage        | 2 books, 1 chest, 5 oak planks, 1 shard                                      |
| Ritual Storage      | 3 shards, 1 chest, 3 smooth basalt, 2 iron ingots                            |

## Verification

- Inspected both reported client screenshots and the updated offline model preview. Pedestal feet and the
  obelisk's stone neck/steps now use dedicated non-crystal surfaces; intentional crystal pads/cores remain.
- Recipe shapes, keys, vanilla ingredient references and unchanged output counts validated. No polished
  deepslate remains in recipe data or the guide's ingredient list. The eight recipes match the costs above.
- Generator checks passed native 16×16 RGBA, even motif masks, texture/UV references and all collision/model
  cuboids. Two reruns reproduced the changed assets exactly. Item art, model cuboids and UVs are unchanged.
- `build runGameTestServer` passed 487 unit tests and all 233 required gametests. Server recipe loading reported
  no parse errors. No new behavioral tests were added for these data/art changes.
- Packaged recipes, guide cost text, support model JSONs and support PNGs match source. Built jar remains
  `build/libs/aetherial-0.1.0.jar`. Minecraft client appearance of this correction still needs user review.

## Brazier material correction — 2026-09-30

- Goal: replace the inherited copper ingredient with amethyst, as requested by the user.
- Scope: `recipe/brazier.json`, the guide's crafting translation and this document's cost table. Work inline
  on `feat/distinct-placeholder-art` from `72a70d1`; no changes to recipe shape, output or other ingredients.
- Validation: parse/count the ingredient substitution, confirm guide costs, build and compare packaged data.
  No new tests or repeated gametests for this single ingredient substitution.
- Intended commit: `fix: use amethyst in brazier crafting`.
- Result: four amethyst shards replace four copper ingots; guide and cost table match. Recipe shape/output
  and other ingredients preserved. Build passed; packaged recipe and guide match source.
