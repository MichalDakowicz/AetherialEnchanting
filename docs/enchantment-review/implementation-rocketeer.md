# Rocketeer Space-press activation

## Space-press correction plan — 2026-10-02

The user clarified that activation means two Space presses, not an added physical midair jump. Preserve
the first ordinary jump and remove the second airborne jump impulse. An airborne second press starts
ordinary gliding and uses one rocket. Airborn's existing two-block grounded takeoff is available after
two fresh presses within seven ticks, using Minecraft's existing flight-toggle double-tap interval.
It does not require a physical jump between the presses. Gliding boosts and hover lifts retain their controls.

Base: `fix/rocketeer-double-jump` at `d8f2718`. Branch: `fix/rocketeer-space-presses`.
Files: `AeRocketeer`, a game-free press-timing helper and transient attachment, client input seam/mixin,
common glide/jump hooks, focused unit and game tests, Rocketeer references/translation and API notes.
The existing user edit in `REVIEW-CHOICES.md` remains outside this change.
Validation: two presses without movement, ordinary jump followed by glide/rocket without another upward
impulse, timing/held-input boundaries, existing two-block ground takeoff, ceiling and hover behavior.
Falsify the new regressions, restore exact source, then run build and headless game tests.
Intended commit: `fix: activate rocketeer with two space presses`.

## Current behavior

- Activation counts two fresh Space presses within seven game ticks: press, release, press. Holding Space
  or changing another key cannot count as the second press. A late press starts a new pair.
- The first grounded press follows ordinary jump behavior and spends no firework.
- If still grounded at the second press, Airborn's existing two-block takeoff launches and reserves one
  rocket until its apex. Input counting does not require any physical jump between the presses.
- If already airborne, the second press starts gliding and fires one rocket immediately. Position and
  vertical velocity are unchanged at activation: there is no second jump or extra upward impulse.
- Gliding boosts and hover lifts retain their existing single-press controls and physical costs.
- Client input tracks the same gesture. It permits vanilla's glide command on a confirmed airborne
  second press, while suppressing that command during the prepared grounded ascent.

## Current verification

Build passes with 558 unit tests and all 365 required game tests. New coverage checks press timing,
held/released input, expired pairs, two grounded presses without movement, and airborne activation without
another jump. Existing two-block launch, offhand rockets, collisions, Slow Falling, wing removal, landing
and hover tests pass.

Falsification restored an extra airborne `jumpFromGround()` call and required its no-extra-jump regression
to fail. A second fault required the wearer to be airborne before takeoff and caused the grounded
two-press launch/landing tests to fail. Both source faults were restored byte for byte before the final
successful build and game suite. Language JSON, document links and Git whitespace checks pass.

Client check: double-tap Space with usable Rocketeer/Airborn wings and inventory rockets. Confirm the first
press stays ordinary, the second airborne press enters rocket flight without another hop, and holding
Space does not launch or spend additional rockets.

## Earlier double-jump implementation — superseded

Goal: leave the first grounded jump ordinary and require a released, second airborne jump press before
Rocketeer reserves a firework for Airborn-assisted takeoff. Preserve existing gliding boosts and hover lifts.

Base: `feat/reviewed-enchants-runes-artifacts` at `c829801`. Branch: `fix/rocketeer-double-jump`.
The existing user edit in `REVIEW-CHOICES.md` stays outside this change.

Files in scope: `AeRocketeer`, its common input/glide/jump hooks, focused Rocketeer/Airborn game tests,
the Standard and overview references, roster and translated Rocketeer description, verified API notes and
this record. Existing transient takeoff attachment is sufficient; no extra saved or synchronized state is needed.

Input rule: ordinary grounded jump first; release and press again while airborne for the assisted launch.
The airborne jump uses the existing two-block ascent measured from activation, then fires at its apex.
An active takeoff cannot be restarted by extra presses. Grounded input inherently resets eligibility, so
landing cannot make the next first jump fire a rocket.

Validation: inspect pinned 26.2 input/glide/jump ordering; test first-jump non-consumption and ordinary
motion, second-press launch, held-input refusal, landing reset and existing rocket/hover/collision behavior.
Falsify the new regression with the old first-press behavior, restore exact source, then run build and the
headless game-test suite. Client movement prediction remains a rendered client check.

Intended commit: `fix: require double jump for rocketeer takeoff`.

### Earlier behavior

The first grounded jump uses vanilla motion and spends no firework. Release and press jump while airborne
to trigger the existing Airborn-assisted two-block ascent. Client prediction intercepts the glide attempt
at that second press, matching the server's paid ascent; both start gliding and fire the reserved rocket
at its apex. Extra presses cannot restart an active takeoff. Gliding boosts and hover lifts keep their
existing controls, rocket components, collision behavior and costs.

### Earlier verification

- `build` passes with all 553 unit tests, no failures, errors or skipped tests.
- All 363 required headless game tests pass, including two new first-jump/landing regressions and updated
  double-jump takeoff, Slow Falling, ceiling, wing removal and Airborn landing interactions.
- Temporarily restoring grounded takeoff eligibility made both new regressions fail on first-jump rocket
  payment. Exact source bytes were restored before the successful final build and game-test run.
- Language JSON parses and Git whitespace checks pass.
- Rendered client check: with Rocketeer and Airborn, jump normally, release, then press jump again in midair.
  Confirm one rocket is spent, ascent precedes glide, and holding jump cannot trigger another launch.
