# Ritual authoring sources

`../generate_ritual_models.py` is the authoritative drawing and keyframe source. It generates:

- This folder's eleven editable `.bbmodel` files, each with its native 16x16 texture embedded.
- `specification.json`, consumed by `../author_rituals.mjs` for native Blockbench MCP authoring.
- The packaged GeckoLib model/animation pairs and `textures/ritual/trace.png`.
- `vanilla-references.png`, extracted from the pinned Minecraft artifact for palette review.

Change the generator before regenerating. Manual edits to generated assets or `.bbmodel` files are
overwritten. To retain a Blockbench experiment, move its shape/keyframe changes into the generator.

`validation.json` records native MCP project diagnostics from the last authoring run. It is evidence of
Blockbench validation, not a Minecraft render test. Native screenshots live under `docs/ritual-design/art`.

Run `python tools/validate_ritual_models.py` from the repository root to check references, keyframes,
texture size and byte-identical regeneration. With the installed tool directory available, run
`node tools/author_rituals.mjs --inline C:/mc/tools/minecraft-blockbench-mcp` to rebuild native projects,
refresh diagnostics and capture frames. Then run the validator again to update the contact sheet.

Without `--inline`, authoring requests explicit folder access in Blockbench before using native file
imports and exports. Native codec output can differ from deterministic generated formatting; inspect
that diff and regenerate before committing. Tool installation and credentials are machine-local.
