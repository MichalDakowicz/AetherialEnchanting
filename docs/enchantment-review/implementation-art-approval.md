# Artwork approval metadata plan

Goal: record the user's approval of all current 20 artifact sprites, three ingredient sprites, and the shared R00 rune base without changing any pixels.

The user subsequently supplied a corrected native 16×16 Storm Plume PNG. That attachment is the approved M03 sprite and replaces the earlier M03 pixels. Its exact PNG bytes must survive regeneration, including its embedded metadata.

Files: `tools/generate_artifact_sprites.py` approval metadata and approved M03 PNG encoding, `tools/artifact_pixelmaps.py` M03 pixel map, the M03 texture and affected preview PNGs, `docs/enchantment-review/art/manifest.json`, `README.md`, `STYLE.md`, and this note. All other native textures retain exact bytes.

Validation: compare hashes of all 24 native item PNGs before and after two generator regenerations, with M03 matching the supplied attachment byte for byte; inspect manifest statuses and documentation for remaining draft or pending visual-approval claims. No Gradle run in this slice.

Intended commit: `art: preserve approved sprites and corrected storm plume`, owned by the main integration.

## Verification

The attached Storm Plume is 16×16 RGBA and 318 bytes, SHA-256
`8619417f04241c71fbd00319609abca3cf73927644f18b978831ae1e6d0097d0`.
The approved pixel map reproduces all 256 RGBA pixels and the generator preserves the exact attached PNG
bytes, including its metadata. Of the existing native item textures, only Storm Plume changed on the first
regeneration. A second full regeneration left all 44 native and preview PNG hashes unchanged. The manifest
contains 24 approved statuses. The earlier build-resource edit remains backed up under
`build/user-storm-plume-before-rebuild.png`; the attachment takes precedence.
The manifest now maps R00's shared texture to the registered `aetherial:rune` item.
