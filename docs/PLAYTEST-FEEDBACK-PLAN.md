# Playtest feedback — 2026-10-05

Base: local main `a451ae0`; branch `fix/enchantment-playtest-feedback`.

## Goal and scope

Implement only the user's reported enchantment corrections and item-loss fixes. No new enchantments.
The user explicitly requested gradually icy zombies and physical damaging Frostbite shards; ground-fire
Emberwalk protection; burning but non-spreading Tamed Flame; safer enchanted lightning; gentler Efficiency
slips; four knockback-free Shepherd bleed pulses; working Quickstripper holds; faster direct Magnet pulls;
ore-colored, audible and rarer Prospector reveals; Stagger movement slowing; lossless workstation destruction.

Root owns Frostbite server/client presentation and projectile, Emberwalk, Lightning Strike, Efficiency,
shared configuration, entity/network/client registration, mixin registration and final validation.
Three independent concurrent agents own tool fixes, fire/block drops, and Prospector/Stagger respectively,
as permitted by AGENTS.md. Their plans list disjoint files. They do not run Gradle or mutate Git.

## Decisions and questions

Explicit user decisions override the previous enchantment reference. Preserve existing item support,
levels, acquisition, costs and other effects unless this feedback changes them. Shard damage is dealt on
physical collision, with native gravity, wall collision, owner/allied/boss exclusions and finite lifetime.
Retain the existing shatter-primary and shard damage tuning. Native art is inspected before deterministic
textures are generated; no AI artwork. Four Shepherd pulses retain the existing four-health total.

All six Cellar choices are answered: ice builds during Frostbite slow and is full during freeze; Emberwalk
retains magma/campfire protection; own Lightning Strike damage is reduced 75% and cannot ignite the caster;
Efficiency chance is quartered with half-second fatigue; Prospector uses 2/4/6% with a ten-second cooldown;
Stagger slows movement by the same 25/40/55% as attack clocks. No pending decisions or new enchantment work.

## Validation and commits

Check pinned 26.2 sources for every new API. Add meaningful unit/live regressions for changed behavior,
including physical shard hit/miss/wall/expiry, fire contact geometry, identified enchanted lightning,
tool hold lifecycle, colored payload, movement expiry and one-copy destruction drops. Falsify focused
runtime fixtures, restore, then run build and required game tests. Run datagen only if resources require it.
Rendered appearance/input/performance remains a client check. Check for live dev clients before builds.
One fix/feature per commit after passing validation. Root merges locally and deploys the complete tested
batch when the launcher is closed; no remote publication without resolving the earlier rejected push.

Intended commits: Frostbite presentation/projectiles; ground-fire Emberwalk; Tamed Flame burning;
lightning collateral protection; Efficiency tuning; Shepherd bleed cadence; Quickstripper hold;
direct Magnet attraction; Prospector presentation/rate; Stagger movement; lossless block destruction.

## Completed validation

Final restored tree: 614 unit tests, 516 required game tests, and 517 required tests with pinned JEI pass.
Deliberate behavioral mutations failed fixtures for progressive ice, physical shard damage, safe floor
fire, caster damage/fire placement, Efficiency probability/duration, Shepherd cadence/no-knockback,
Quickstripper previous-rotation and real-use lifecycle, Magnet speed, Prospector wire color, Stagger
movement/expiry, Tamed Flame fuel replacement, and altar/pedestal custody. All mutations were restored.

Falsification exposed a weak Tamed Flame fixture: unsupported replacement fire vanished before assertion.
Fresh low-age flame trials with supported adjacent fuel now detect actual spread. Existing Lightning Strike
secondary-damage coverage now follows a real shard trajectory; ranged Stagger lanes stay inside fixture
padding. Rocketeer queries use the local three-block launch area with the owner predicate retained; the
previous broad query intersected neighboring fixtures, but exact failure causality was not established.

Pinned API facts, accepted decisions, lookup text, test checklist and give commands are updated. Rendered
zombie ice, crystal geometry, Prospector colors/chime and actual client input remain user playtest checks.
