# Cellar enchantment intake — 2026-10-04

Branch: `feat/cellar-enchantments`, based on `cfe1a5f` (the existing Rune Inscriber branch).
Preserve that branch's existing work; no history rewriting.

## Mounted Frost Walker — Cellar d2b4a50c

Goal: rider boots freeze water around a controlled horse, donkey or mule using the existing Frost Walker definition.
User approved all three mounts, rider boots, vanilla radius, temporary ice and existing backlash rules.
Do not copy all rider location effects onto the mount: dispatch only Frost Walker.
Files: mounted-effect helper, LivingEntity location-change mixin, mixin configuration, gametests and API notes.
Validation: build, real gametests for eligible mounts, no boots, unsupported mounts, airborne mounts and ice radius.
Intended commit: `Let rider Frost Walker boots freeze water beneath horses`.

## Approved queue

- Frostbite (a3b948aa): I–III slow 15/25/35% for 3 seconds; III has a 10% two-second freeze;
  next hit adds 4 damage and shards deal 2 within 3 blocks; bosses only slowed;
  Aetherial Book, altar-only, no backlash; keep numbers tunable.
- Emberwalk (cce96352): single-level Standard Book, altar-only, no backlash;
  protect magma, campfires and ordinary fire, but not lava.
- Powderstep (7f668624): single-level Standard Book, altar-only, no backlash;
  vanilla leather-boots walking behavior, including crouching to descend.
- Lightfoot (7622f578): single-level Standard Book, altar-only, no backlash;
  pressure plates and tripwire ignore wearer; walking and landing vibrations suppressed, other actions audible.
- Tamed Flame (7544b0b9): single-level Standard Book, altar-only, no backlash;
  placed normal fire never spreads or destroys neighboring blocks; normal extinguishing.

Each queued entry receives its own detailed plan before changes and its own commit after validation.
Lightning Strike's approved primary-hit weather and cooldown rules are implemented.
All eighteen completed additions and mounted Frost Walker support are recorded in
[the current intake reference](enchantment-review/05-new-enchantments.md).
Prospector, Stagger, Sifting and Fire Aspect III spread are implemented from the completed Cellar decisions. The user requested stopping after these four; no further intake is started.

## Emberwalk — Cellar cce96352

Goal: approved single-level Standard boot enchantment protects magma, campfires and ordinary fire, excluding lava.
Use vanilla data-driven damage immunity so clients, mobs and ordinary damage dispatch share the same rule.
Files: enchantment bootstrap/generated definition, localized lookup text, ritual motif, reviewed roster and gametests.
Validate definition, allowed slots, altar-only access, immunity to the four approved damage types, lava and melee damage.
Run server datagen, build and full gametests; falsify immunity regression by removing the definition's effect.
Intended commit: `Add Emberwalk fire protection for enchanted boots`.

## Tamed Flame — Cellar 7544b0b9

Goal: approved single-level Standard flint-and-steel enchantment creates normal damaging fire that neither
spreads nor destroys neighboring blocks; extinguishing and aging remain vanilla.
Represent the tame state with a separate persistent fire block instead of a stale global position map.
Intercept vanilla ignition state selection and stop the inherited fire tick just before neighboring-block
burnout/spread; retain vanilla support, rain, aging, portals, extinguishing, damage and visuals.
Files: block/enchantment registration, two targeted mixins, vanilla-model blockstate assets/datagen,
fire tag/empty loot, lookup text, ritual motif, reviewed roster and gametests.
Validation: real flint-and-steel use, neighboring wool survives repeated ticks, ordinary fire still burns,
normal support/rain/extinguishing, single-level altar-only Book and inherited visual state variants.
Run both datagens, build and gametests; disable spread guard to falsify neighbor regression.
Intended commit: `Keep Tamed Flame ignition from spreading to neighboring blocks`.
