# Ritual presentation: first implementation slice

The 2026-10-03 request starts implementation of the visual catalogue. Recipe and loadout-balance tables
remain cost proposals; this slice uses the implemented transactions and their existing durations.

## Change plan

- Goal: install the Blockbench MCP and GeckoLib authoring plugin, add the matching 26.2 GeckoLib runtime,
  and create reproducible ritual geometry, clips and operation-specific particle choreography.
- Base: `feat/artifact-acquisition-balance` at the start of this session; working branch `feat/ritual-visuals-geckolib`.
- Files: Gradle dependency and mod metadata; `tools/` authoring sources; exported `assets/aetherial/`
  geometry/animation/texture files; ritual visual descriptors, altar client presentation and their regression fixtures.
- Decisions: retain server custody, payments, risks, durations and carrier rules. Start with existing staged
  actions: R01/R02/R03/R04/R05/R06/R10/R11, plus flame, Arcing surge and Phantom Mantle motifs. Models are
  visual traces, never physical offerings or gameplay entities. Currently instant and planned actions
  R08/R09/R12/R13/R14 do not gain transactions from this work. R07's coexistence modifier remains pending.
- Validation: MCP health; native Blockbench project validation; deterministic regeneration; animation
  screenshots; unit tests, `gradlew build`, and staging gametests. A rendered Minecraft review remains necessary.
- Intended commits: `Add reproducible GeckoLib ritual models`; `Give staged rituals distinct visual choreography`.

## Authoring installation

Persistent machine tools live at `C:/mc/tools/minecraft-blockbench-mcp`. The package is pinned to 0.3.0;
Blockbench 5.2.1 loads `minecraft_blockbench_mcp` 0.3.0 and `geckolib` 4.2.5. Codex registers the adapter
as `blockbench`, with a per-user configuration file and broker mode so authoring clients can share it.
The authentication secret is outside the repository and never included in model sources.

Sources: [requested MCP](https://github.com/adhi-jp/minecraft-blockbench-mcp),
[GeckoLib authoring plugin](https://github.com/JannisX11/blockbench-plugins/tree/master/plugins/geckolib),
[Codex MCP configuration](https://learn.chatgpt.com/docs/extend/mcp?surface=cli).

GeckoLib runtime 5.5.6 is required on both sides and resolved from Modrinth release `IEGPh4CJ`, specifically
the NeoForge 26.2 artifact. The plain `5.5.6` Maven coordinate selected the Forge artifact, so the build pins
the release ID. The matching NeoForge jar is also installed in the configured `NeoForge 26.2 (1)` launcher
profile. Minecraft, NeoForge and Java versions are unchanged.

Blockbench folder access was requested but not confirmed. Authoring therefore used the MCP's in-memory
project, texture, animation and screenshot tools. Code writes the repository assets and editable sources;
no MCP filesystem grant is needed for that route. Direct MCP file imports/exports remain available only
after approving the repository scope in Blockbench. Secrets and machine provisioning scripts are outside
this repository.

## Implemented presentation

| Existing work | Scene | Source anchors |
| --- | --- | --- |
| Ordinary inscription | R01 Glyph Loom | Qualifying Pedestals |
| Library inscription | R02 Living Folio | The first shelf holding the exact paid copy |
| Ordinary extraction | R03 Unbinding Thread | Qualifying Unbinding Stones; traces travel outward |
| Over-cap craft inscription | R04 Borrowed Crown | Qualifying Pedestals |
| Over-cap extraction | R05 Crown Sundering | Qualifying Brazier focus; traces travel outward |
| Curse removal | R06 Warded Severance | Qualifying Warding Obelisks |
| Repair | R10 Stitchwork | Qualifying Pedestals |
| Fourth enchanting offer | R11 Sealed Constellation | Qualifying Braziers |

Forge Breath accompanies Auto-Smelt, Fire Aspect and Flame. Arcing adds a short charge pulse; Phantom
Mantle adds an opening wing frame. Unknown powers retain their task scene without an invented motif.
These are initial trace rigs and choreography, not complete implementations of every catalogue beat.
Physical artifacts, books, carriers and outcome handling continue to use the existing transactions.

The server snapshots the scene, motif and at most twelve real component positions when a rite begins.
The snapshot travels only in the altar update tag and is not saved as running work. Clients render it
without rescanning partly loaded rooms. Extraction reverses the source path; library work uses the actual
shelf that will supply the copy. Decorative emission is bounded and follows the normal particle setting.
Geometry preserves the silhouette when particles are reduced.

Every altar owns its animation cache, avoiding shared animation state between simultaneous rites. The
one-second authored clip is mapped to the operation's existing duration. A late observer seeks to the
reported progress rather than replaying the opening. The real item keeps floating, with slower ritual spin
so it remains readable. Existing server success, failure, lock and interruption effects remain in place.

## Reproduction and verification

From the repository root, with Python/Pillow and the pinned Minecraft artifact prepared:

```powershell
python tools/generate_ritual_models.py
python tools/validate_ritual_models.py
node tools/author_rituals.mjs --inline C:/mc/tools/minecraft-blockbench-mcp
python tools/validate_ritual_models.py
./gradlew build runGameTestServer
```

The generator writes the native 16x16 atlas, eleven GeckoLib geometry/animation pairs, embedded-texture
`.bbmodel` sources and the authoring specification. It also extracts pinned vanilla amethyst, gold,
phantom-membrane and echo-shard references. The MCP authoring command creates its own projects, validates
them and captures native animation frames. It leaves the last project open. The validator checks asset
references and keyframes, proves byte-identical regeneration and composes the review sheet with integer
nearest-neighbor enlargement. [`tools/rituals/README.md`](../../tools/rituals/README.md) explains source ownership.

Verified on 2026-10-03:

- Installed MCP health reports the Blockbench plugin connected with GeckoLib model capability.
- All eleven native projects report no diagnostics; [review frames](art/ritual-contact-sheet.png) captured
  inside Blockbench. These isolate geometry from Minecraft's item, room and particles.
- All generated assets regenerate byte-for-byte and use the shared 16x16 atlas.
- `gradlew build runGameTestServer` passes: 572 unit tests, 377 required gametests.
- The new staging fixture checks real extraction anchors, client update round-trip and absence of persisted
  running-work fields. Temporarily substituting Glyph Loom for extraction makes that exact fixture fail;
  restoring Unbinding Thread makes the final suite pass.

## Rendered Minecraft review still required

| Check | Expected result |
| --- | --- |
| Inscription, library, extraction, over-cap work, curse removal, repair, fourth offer | Recognizable task silhouette; item and room exits stay visible |
| Auto-Smelt, Arcing, Phantom Mantle | Local flame, short charge, opening wings; no camera-filling flashes |
| Enter halfway through, two nearby active altars | Current phase on arrival; independent animation progress |
| Minimal particles, walls near the altar, distant camera | Geometry remains legible; acceptable bounds, occlusion and frame cost |
| Finish, interrupt, fail or permanently lock a curse | Traces clear; existing truthful outcome effects play |

No rendered Minecraft review or performance measurement was performed. The built jar is ready for that
review; it has not been deployed over the existing Aetherial launcher jar during this slice.
