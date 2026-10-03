[← Overview](../OVERVIEW.md)

## 13. The in-game guide

The mod needs a **Ponder-style setup guide**. This is not polish: a structure with free placement, obstruction
dimming and diminishing returns cannot be explained in prose, and a player who does not understand it will
build a room that quietly underperforms and blame the mod.

**It is built as an altar-anchored structure renderer, not a scene engine.** Automatic component tethers
were removed at the user's request on 2026-10-03; diagnostics remain in the GUI. The guide adds a **hologram**: "show
me a working room" renders a translucent example *around the player's own altar*, and stepping through it
introduces one component type at a time with a caption.

Two reasons this beats the alternatives:

- It is **far smaller** than a scripted scene system, because the renderer it needs already has to exist. A
  real Ponder clone — off-world schematic, timeline, camera moves, highlights — is realistically comparable in
  size to the rest of this mod, and would delay everything else.
- It teaches **in the player's actual room**, not on a stage set. The player sees where their own components
  should go, which is the question they actually have.

A static guidebook (Patchouli or similar) was rejected for the same reason the guide exists at all: pictures
and prose are exactly what explains dimming and diminishing returns badly.

**Reference guide added 2026-09-24.** The separate Cellar request settled a craftable guidebook and an altar Guide
tab covering the mod's blocks, items, recipes and rituals, with a searchable catalogue of all registered vanilla
and Aetherial enchantments. Both entry points use the same translated chapters. This is a reference for rules and
ingredients; the in-world hologram above remains the intended way to teach room placement and dimming by sight.

**Item appearance, 2026-09-30:** the guidebook is a standalone 16×16 stone-tablet notebook sprite, with an
amethyst seam along one side, a continuous dressed-calcite cover with engraved lines, and a visible pale page
block. The cover uses restrained grain so it reads as one notebook rather than a pile of rocks. Its transparent
silhouette reads as an item rather than a square block-texture swatch. This changes its art, not its guide
content or interactions.

The in-world hologram launches when the player **sneak-uses the altar while holding the guidebook**. That gesture
launches the hologram only; it is not also assigned to toggle or advance it. The reference guide and the hologram
share the guide's translated content, while how a player advances or dismisses an active hologram remains open.

**Architectural consequence, updated 2026-10-03.** Room diagnostics use the GUI survey, the future guide
uses hologram geometry, and rituals use Minecraft's particle engine. Diagnostic tethers and ritual
component-to-altar beams are retired; neither is a requirement for the guide renderer.

The guide renderer takes immutable, render-only guide-step snapshots with ghost-block anchors and captions.
Active rituals separately take the synced task, power motif and server start tick, producing local particles
around the item. Their particle providers handle tint, motion and fades through the standard engine.

The source owns each visual's lifetime: guide sessions are client-side; active ritual timing and
progress are owned by the server and synchronized for display. The client interpolates ritual visuals from that
state, and never advances a ritual or decides its outcome. The guide discards draw data as its step changes;
the particle engine owns each emitted particle's short lifetime. Neither presentation path mutates blocks
or drives gameplay.
