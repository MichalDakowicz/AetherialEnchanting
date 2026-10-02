# Rocketeer double-jump takeoff

## Change plan — 2026-10-02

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

## Implemented behavior

The first grounded jump uses vanilla motion and spends no firework. Release and press jump while airborne
to trigger the existing Airborn-assisted two-block ascent. Client prediction intercepts the glide attempt
at that second press, matching the server's paid ascent; both start gliding and fire the reserved rocket
at its apex. Extra presses cannot restart an active takeoff. Gliding boosts and hover lifts keep their
existing controls, rocket components, collision behavior and costs.

## Verification

- `build` passes with all 553 unit tests, no failures, errors or skipped tests.
- All 363 required headless game tests pass, including two new first-jump/landing regressions and updated
  double-jump takeoff, Slow Falling, ceiling, wing removal and Airborn landing interactions.
- Temporarily restoring grounded takeoff eligibility made both new regressions fail on first-jump rocket
  payment. Exact source bytes were restored before the successful final build and game-test run.
- Language JSON parses and Git whitespace checks pass.
- Rendered client check: with Rocketeer and Airborn, jump normally, release, then press jump again in midair.
  Confirm one rocket is spent, ascent precedes glide, and holding jump cannot trigger another launch.
