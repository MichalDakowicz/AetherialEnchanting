# Agent instructions

Read `CLAUDE.md` and the workspace instructions in `C:\mc\CLAUDE.md` before changing this project.

## Subagents

Work inline by default. Delegate only when multiple independent tasks need to be done concurrently.
Do not delegate a single change merely to separate planning, implementation, and review.

Use only `gpt-6-sol` for subagents, with reasoning effort no higher than `high`. This overrides any older conflicting model or effort instructions.

## Change workflow

- Before each change, record a concise plan covering its goal, files in scope, validation, and intended commit.

## Artwork

- Generate all project artwork through deterministic code. Never use image_gen, other generative image tools,
  hosted image-generation APIs, or AI-generated images for this project.
- Study the pinned vanilla Minecraft textures before drawing. Keep original art close to vanilla through native
  pixel dimensions, compact silhouettes, small material palettes, deliberate shading, and hard pixel edges.
- Keep drawing sources in tools/ so sprites and previews can be regenerated and adjusted locally.
- Item, artifact, and ingredient sprites must be native 16x16. The rune carrier and its glyph examples
  are the sole authorized 32x32 exception: build the stone tablet from doubled 16px pixels (2x2 cells).
  Amethyst veins and glyphs may use 1x1 pixels on that 32x32 canvas, as explicitly requested by the user.
  Do not create other 32x32 sprites or higher-resolution sources.
  Large documentation previews may only use integer nearest-neighbor enlargement.
  Skybound Heart candidate A is the approved style reference.

## Git

- Name branches for the work, such as `feat/over-cap-extraction-ritual` or `fix/altar-layout`. Never use the `codex/` prefix.
- Use the repository's configured user identity for commits. Do not credit the assistant in commit messages, trailers, pull request titles or descriptions, or merge messages. Do not add `Co-Authored-By` or generated-by attribution.
