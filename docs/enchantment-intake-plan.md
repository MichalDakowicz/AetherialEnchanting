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
Lightning Strike timing still needs the user's decision through Cellar.

## Emberwalk — Cellar cce96352

Goal: approved single-level Standard boot enchantment protects magma, campfires and ordinary fire, excluding lava.
Use vanilla data-driven damage immunity so clients, mobs and ordinary damage dispatch share the same rule.
Files: enchantment bootstrap/generated definition, localized lookup text, ritual motif, reviewed roster and gametests.
Validate definition, allowed slots, altar-only access, immunity to the four approved damage types, lava and melee damage.
Run server datagen, build and full gametests; falsify immunity regression by removing the definition's effect.
Intended commit: `Add Emberwalk fire protection for enchanted boots`.
