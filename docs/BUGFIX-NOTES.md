# Rune Inscriber and enchantment color fixes

Plan recorded 2026-10-02 before implementation. Base: `fix/rocketeer-space-presses` at `35565c9`;
branch: `fix/rune-inscriber-ui-enchantment-colors`.

| Change | Goal and files | Validation | Intended commit |
| --- | --- | --- | --- |
| Rune Inscriber | Correct the GUI outline dimensions, draw distinct inventory wells, wrap status text above the apply button, and share menu/screen geometry. Replace the temporary cube with deterministic 16px geode textures, a workstation model, and matching collision geometry. Files: RuneScreen, RuneMenu, RuneLayout, RuneInscriberBlock, AeBlockShapes, AeBlocks, block-art generator/assets, RuneGameTests, API notes, and block-art README. | Build, headless menu/application/shape checks, texture/reference/UV/collision validation, deterministic regeneration, and offline art inspection. Rendered client checks remain manual. | fix: repair rune inscriber layout and workstation assets |
| Enchantment colors | Use the reviewed Aetherial category instead of the mod namespace when coloring names. Standard names remain gray, curses red, and over-cap numerals retain their danger ramp. Files: EnchantmentTint, EnchantmentFullnameMixin, tint unit tests, reviewed-profile game tests, and tooltip spec. Lookup already obtains name styles from getFullname. | Unit tests and real getFullname/book tooltip checks for Standard, Aetherial, curse, and over-cap cases; build and headless game suite. | fix: color enchantment names by reviewed category |

Reviewed design reference takes precedence over the older namespace-based tooltip description.
Existing edits to `docs/enchantment-review/REVIEW-CHOICES.md` are outside these changes.
Cellar lookup was rejected by automatic approval review because it would share the local repository path
with an external service; implementation uses the local specifications.

Regression validation plan: temporarily restore namespace-based tinting, substitute full-cube Inscriber
collision, and move the inventory beyond the panel. Require the three new gameplay tests to fail, restore
all three source files byte for byte in `finally`, then rerun build and the complete game suite. Temporary
faults must never enter a commit.

## Verification results

- Final `build runGameTestServer` passed: 559 unit tests and all 368 required gameplay tests.
- The three temporary faults each failed their intended regression test. Source was restored byte for byte
  before the passing final build; no faults remain.
- All 229 resource JSON files parsed. New block textures are native 16x16 RGBA; model texture references,
  UVs, and Java collision boxes passed the generator's validation.
- Two repeat regenerations preserved all six hashes for the Inscriber textures/model and updated previews.
- Packaged jar contains the model, existing blockstate/item references, and all three new textures without
  duplicate resource paths. Output: `build/libs/aetherial-0.1.0.jar`.
- Offline artwork was inspected. Rendered client appearance remains untested.

Client checks: open the Inscriber at several GUI scales; inspect the bounded frame, distinct slots, wrapped
refusals and apply control; place/hold the workstation and compare its visible shape with selection/collision;
check Standard gray, Aetherial violet, curse red, and separately tinted over-cap numerals in lookup and books.

## Rune-only carriers

User direction, 2026-10-02: completely remove enchanted books carrying Rune powers; those powers use runes only.
Plan before implementation; base `cdfb430`, same fix branch. Replace the shared vanilla `createBook` factory's
Rune results with physical runes so vanilla creative parent/search catalogues cannot publish Rune books.
Remove legacy-book acceptance from the Inscriber and reject Rune books in shelf filing and mixed-book splitting.
Convert existing books during player inventory migration and shelf loading, preserving enchantment levels,
custom names, ordinary book cargo, and Phantom Mantle wear. Conversion is migration, not an application input.

Files: shared carrier factory mixin/config, Rune services and menu/screen, shelf validation/loading/splitting,
event registration, carrier/color regression tests, resource generator/language guidance, and project API notes.
Validation: real creative catalogues/factory, legacy mixed-book migration and idempotence, shelf reload,
Inscriber/anvil refusals, unchanged ordinary books, build and full headless suite. Falsify factory/migration
tests before the final passing run. Intended commit: `fix: make rune powers exclusive to rune carriers`.

Rune-only verification: final build passed with 559 unit tests and all 372 required gameplay tests.
The real vanilla creative catalogue contains all 11 prepared Rune variants and no Rune book entries in any
parent/search collection. Mixed legacy inventory stacks, login/tick idempotence, shelf persistence, wing wear,
ordinary books, and strict Inscriber/shelf/anvil refusals passed. Temporarily disabling factory routing and
resetting migrated wing wear caused their intended tests to fail; source was restored before final validation.
Resource regeneration is stable and preserves the custom Inscriber model. Packaged jar includes the factory
mixin and updated guide. Client/JEI rendering remains a manual check.
