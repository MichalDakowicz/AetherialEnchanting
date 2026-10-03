# Enchantment-scaled ritual timing

## Change plan — 2026-10-03

- Goal: make Standard enchantment rituals much shorter than Aetherial and over-level work, with the
  reviewed six core powers longest, as requested in this chat.
- Base: `feat/ritual-infusion-finale` at `15bf426`; branch `feat/enchantment-ritual-timing`.
- Scope: a game-free timing/profile selector; all enchantment-bearing rite inputs; frozen active/synced
  timing; item/particle finale clocks; payment, staging and category regressions; deterministic previews/docs.
- Decisions: core first, then actual level above the enchantment's ordinary maximum, then the reviewed
  Aetherial category, otherwise Standard. Mixed selections use their longest profile. Include Ricochet
  among the six despite its Book carrier. Freeze the selection at commit; client never guesses a category.
  Change duration, not total prices, recipe amounts, risk, carrier rules or custody. Checkpoints retain
  their ten-tick cadence and always include the actual last tick. Repair keeps its current utility timing.
- Target successful sequences (work + infusion + seal + descent): Standard 24+8+4+16 ticks (2.6s),
  Aetherial 72+18+6+32 (6.4s), over-level 100+22+8+36 (8.3s), core 160+30+10+40 (12s).
- Validation: selection/precedence and mixed selections; exact installment totals for every profile;
  pose/particle continuity for scaled finales; real Standard/core deadlines, actual over-level inputs,
  late-viewer timing and price/custody; falsify new live fixtures; build and headless gametests;
  regenerate previews. Rendered timing feel remains a Minecraft review.
- Intended commit: `Scale ritual work and finales by enchantment importance`.

The completed Cellar ritual-design entry is `318b8fc3`; this explicit follow-up authorizes timing changes.
The reviewed category and core-power reference, rather than namespace or Rune carrier, defines importance.

## Current timing

| Selected enchantment | Work | Infusion + seal + return | Full success sequence |
| --- | --- | --- | --- |
| Standard, within its ordinary maximum | 1.2s | 1.4s | **2.6s** |
| Aetherial, within its ordinary maximum | 3.6s | 2.8s | **6.4s** |
| Above the enchantment's ordinary maximum | 5.0s | 3.3s | **8.3s** |
| Six core powers, at any level | 8.0s | 4.0s | **12.0s** |

Core powers are Phantom Mantle, Stasis, Aim Assist, Soulbound, Ricochet and Renewal. Core takes precedence
over over-level timing; over-level takes precedence over ordinary Aetherial timing. Category uses the
reviewed explicit IDs, so a mod namespace or Rune carrier does not make a power core. Multi-enchantment
extraction and fourth offers choose the longest profile among the selected entries. Unselected powers
on the worked item do not influence the clock. Repair stays at 3s of work plus its existing 2.8s return.

`RitualTiming` owns all work/finale durations. `AeRitualTiming` reads actual registered maxima and selected
levels. `ActiveRitual` freezes the profile at commit, pays the original total price over its own work
duration, and resolves on that exact deadline. The same profile is included in the altar's update-only
snapshot and used by item movement, particles and ending cleanup. Choreography is stretched to that
duration instead of playing an unchanged short loop repeatedly. No timing fields enter saved items or
block persistence; classification, carrier rules, recipes, risk and result custody are unchanged.

The [timing comparison](art/particle-tier-timing.gif) uses actual Java plans on a common clock. It is a
motion study with approximate vanilla physics, not a rendered Minecraft capture.

## Verification

`gradlew build runGameTestServer` passes **583 unit tests and 382 required gametests**. Checks cover
every profile's exact payment sum and final checkpoint, tier precedence against registered inputs,
all item/particle finale phases, selected-only Standard work followed by core work on the real ticker,
exact result deadlines, price/custody, late-viewer reconstruction and omission from disk saves.

Falsification forced core powers onto Standard timing: both new live fixtures failed, on registered
selection and the committed core snapshot. Separately omitting `ritual_timing` from update tags caused
the live late-viewer fixture to fail. Both sources were restored in finally blocks before the final
successful build. Logs are `build/tier-classification-falsification.log`, `build/tier-sync-falsification.log`
and `build/tier-timing-final.log`.

The final jar contains both timing classes and no GeckoLib classes. Updated motion studies were
regenerated from the Java planner; inspected frames show the Standard return while the other tiers
continue, followed by the longer core infusion/descent. Actual Minecraft timing feel and rendered
performance still require a client review.
