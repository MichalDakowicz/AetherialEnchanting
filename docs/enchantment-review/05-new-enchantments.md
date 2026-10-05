# New enchantment intake decisions

These additions are approved through Cellar on 2026-10-04. They extend the reviewed roster;
the earlier 41-enchantment review remains the reference for existing powers.

## Mounted Frost Walker — d2b4a50c

Frost Walker on the controlling rider's boots freezes water beneath horses, donkeys and mules.
The rider supplies the enchantment level; the mount supplies the effect position and grounded state.
Only Frost Walker is dispatched, using its existing datapack definition. Vanilla radius, water/air
predicates, temporary frosted ice and ordinary on-foot behavior remain intact. No enchantment is added
to horse armor, and unsupported vehicles gain nothing. The mod currently declares no Frost Walker backlash.

Implemented and verified with the full 410-test headless suite. Disabling the new location hook fails
the mount regression. Rendered riding and melting behavior remain client checks.

## Emberwalk — cce96352

Single-level Standard Book enchantment for boots; altar-only, without backlash or over-cap levels.
Worn boots block magma and lit campfire damage. Supported fire at the feet cannot ignite or contact-damage
the wearer. Unsupported wall fire, fire above the feet, existing burns and lava remain dangerous.
The 2026-10-05 Cellar answer retains magma/campfire protection and narrows ordinary fire protection to walking.

Implementation uses vanilla's damage-immunity effect with the explicit
`aetherial:emberwalk_protected` damage-type tag for magma/campfires, excluding bypassing damage. A native
BaseFireBlock contact hook suppresses floor ignition while preserving freeze clearing and existing burns.
It has its own warm flame/footprint ritual signature and lookup explanation.

## Tamed Flame — 7544b0b9

Single-level Standard Book for flint and steel; altar-only, no backlash or over-cap levels.
New normal fire is saved as `aetherial:tamed_fire`: it hurts normally and consumes neighboring fuel,
but never creates new fire blocks. Native support, rain, aging and extinguishing remain. Neighbor updates
retain the tame identity. Soul fire, candles, campfires and TNT retain their ordinary ignition branches.
Portals remain native. The block has no item or loot and reuses vanilla fire models and animated textures.
Its ritual draws a small flame contained inside a closed hearth ring.

The headless fixture temporarily enables fire ticks outside player range and restores the shared rule;
an ordinary-fire control must burn adjacent wool, proving the tame-fire assertion is meaningful.

## Powderstep — 7f668624

Single-level Standard Book for boots; altar-only, no backlash or over-cap levels.
Worn enchanted boots receive the same powder-snow collision eligibility as leather boots.
Standing above snow supports the wearer; crouching still permits descent. Falling and freezing rules
remain vanilla, so this adds no freezing immunity. Its ritual draws wide snowy footprints.

## Lightfoot — 7622f578

Single-level Standard Book for boots; altar-only, no backlash or over-cap levels.
Pressure plates (ordinary and weighted) and tripwire ignore the wearer; other nearby entities still
trigger them. Normal and calibrated sculk sensors ignore footsteps and landings, even when stepped
on directly. Item use, breaking and other vibrations remain detectable. Wardens and other listeners
retain their ordinary behavior. The user's category correction from the initial proposal is Standard.
Its ritual draws light, narrow tiptoe footprints.

## Frostbite — a3b948aa

Three-level Aetherial Book for swords and axes; altar-only, no backlash or over-cap levels.
Hits slow targets by 15/25/35% for three seconds. Level III has a 10% chance to freeze for two seconds.
The next successful Frostbite hit consumes the freeze, instantly kills the frozen non-boss, and emits eight physical two-damage shards
outward in randomized angular sectors. Gravity, swept collision, walls and finite range/lifetime govern hits.
Owner, shattered target, allies and bosses are excluded from shards; bosses can only be slowed.
All affected mobs gradually gain a synchronized icy-blue color tint during slow, strongest during freeze.
Their original texture, model geometry, animation and native transparency remain; no ice texture overlay
or extra model layer is added. Native model collection also covers special renderers and translucent shells.
Blue blends into the sampled texture color, so green/brown skins and dark mobs visibly turn blue rather
than only darkening. Gradual slow tint retains texture detail; freeze is stronger. Native hurt and white-flash
feedback compose with the frost color instead of hiding it during repeated strikes.
Server config controls slow, freeze and shard tuning; the frozen target's shatter is always lethal.
Absorbed blows count as successful hits; zero-damage and fully blocked blows do not.
Freeze stops voluntary horizontal movement and jumping while
gravity remains active. Transient modifiers sync movement and expire without changing ordinary effects.
Nested Echo, Arcing and shard damage cannot proc Frostbite or generate secondary power/Pilfer procs.
Fire Aspect, Flame and Lightning Strike are incompatible through a datapack enchantment tag, which packs may extend.
Lightning Strike belongs in this set because vanilla lightning ignites its victims.
Its ritual draws upright ice splinters, distinct from Frost Walker's ground crystal.

## Lightning Strike — f399529e

Single-level Aetherial Book for swords and axes; altar-only, no backlash or over-cap levels.
A successful primary melee hit summons a real vanilla lightning bolt during thunderstorms when the
victim can see the sky. The attacker owns a five-second cooldown shared across weapon swaps.
Sweeps, Echo, Arcing and Frostbite follow-up damage cannot trigger it. The bolt keeps vanilla damage,
fire, transformations and player attribution for other entities. Its caster takes 75% less damage from that
specific enchanted bolt and is not ignited by it; fire placement avoids cells intersecting the caster.
Ordinary and Channeling lightning retain native behavior. Its ritual draws a downward forked bolt.

## Stonecrusher — 81b17e8c

Three-level Standard Book for pickaxes; altar-only, no backlash or over-cap levels.
Correct pickaxes mine blocks with hardness at least 20 at 2/3/4 times the current mining speed.
This includes obsidian, crying obsidian and ancient debris. Vanilla efficiency, effects, underwater and
airborne penalties are preserved; incorrect tools, ordinary stone, unbreakable blocks and creative
mining are unchanged. Server config controls each multiplier. Its ritual draws a stone hammer.

## Insight — 83d6a39a

Three-level Standard Book for swords and axes; altar-only, no backlash or over-cap levels.
A direct killing blow with at least 90% attack charge grants 25/50/75% extra mob XP, with unbiased
fractional rounding. The existing essence source converts the increased XP total once, also rewarding
the extra XP with essence. Server config controls the bonus fractions. Primary-hit weapon and charge
are captured before inventory listeners can change them. Sweeps, secondary power damage, weak hits,
nonfatal hits and zero-XP mobs gain nothing. Its ritual draws a rising green experience spiral.

## Stable Footing — 597834ab

Three-level Standard Book for boots; altar-only, no backlash or over-cap levels.
Worn boots add 25/50/75 percentage points of knockback resistance. This uses vanilla's equipment
attribute effect, stacking with netherite and other armor up to the native 1.0 cap. Removing the boots
removes the contribution. Its ritual draws wide planted armored footprints.

## Silent Step — 387a4ee1

Single-level Standard Book for boots; altar-only, no backlash or over-cap levels.
Wearer-origin vibrations reach ordinary sculk sensors within four blocks and calibrated sensors or
Wardens within eight, half their native listener radius. The boundary remains audible. Movement,
block use and other wearer actions share this limit; other listeners remain unchanged. Lightfoot
independently silences sensor footsteps and landings, so both effects compose. Its ritual draws
shrinking, damped vibration rings.

## Curator — cf6ec881

Three-level Standard Book for brushes; altar-only, no backlash or over-cap levels.
Brush animation and suspicious-block cooldown both use 8/6/5 ticks per stroke. Common archaeology
finds have a 25/50/75% chance for one fresh-seed draw from the same site table. A tagged rare result
replaces the first result; already rare finds stay, and no additional item drops. The rare tag contains
pottery sherds, sniffer eggs and four trail-ruins armor trims. Separate common-only site pools retain
their pools, so this is a reroll opportunity rather than a guaranteed rare percentage. Its ritual draws
a small archaeology brush.

## Shepherd — 772e7b47

Three-level Aetherial Book for shears; altar-only with base backlash. Each sheep has a 20/35/50% chance for one extra color-matched wool. Level II shears eligible sheep within three blocks of the clicked sheep; III within five. Native shears handling spends one durability per sheep and stops when shears break. One backlash roll covers the action, cancels all shearing, and applies four one-health bleeding pulses 2.5 seconds apart, bypassing armor, enchantment reduction and hit cooldown without knockback. The ritual draws scissors.

## Clearstrike — bebb93ff

Single-level Standard Book for swords and axes; altar-only, no backlash. Primary melee targeting ignores tagged non-solid foliage at the weapon's normal reach. Leaves and walls stay opaque, including walls behind foliage. Native attack damage and sweep handling remain in use. Its ritual parts foliage with a narrow rising cut. Headless tests cover targeting and real primary damage; client crosshair and mixin binding require a rendered client check.

## Quickstripper — d41f7a88

Single-level Standard Book for axes; altar-only, no backlash. Ordinary first right click strips one log immediately. Holding right click for one second while stationary and aiming at that stripped log processes up to fifteen more connected logs of the same wood, including all 26 adjacent directions. Logs and wood share their species family. Each additional log passes through native axe use and costs one durability. Release, movement, changed aim, changed held stack or replacement of the first log cancels the batch. Its ritual peels bark from a column. Rendered hold gesture still needs a client check.

## Magnet — 3d89f4c2

Three-level Standard Book for equipped leggings; altar-only, no backlash. Dropped items, experience orbs and essence orbs within 8/12/16 blocks accelerate directly toward the nearest enabled wearer, without route planning, teleportation or chunk loading. Native collision stops items at walls; movement and pickup remain in force, respecting item ownership and pickup delay. The rebindable Magnet key defaults to M and works from level I. Its per-player default-on setting survives reconnect and death; the server reports toggles. Ritual silhouette shows an attracting horseshoe magnet. Key input and presentation require a rendered client check.

## Prospector — 32702f1c

Aetherial Book for pickaxes, I–III; altar-only, base backlash. Completed stone or deepslate mining has a 2/4/6 percent chance to reveal tagged ores within eight blocks of the miner for three seconds. Successful activations share a ten-second cooldown. Only loaded chunks are scanned. The snapshot goes solely to the miner; depth-free ore-colored cube outlines show through walls and expire or clear on world/dimension changes. A local chime signals each reveal even when the ores are behind the miner. Modded ore identifiers use a deterministic material-name palette fallback.

One backlash roll per activation spends the usual integrity point on the surviving real pickaxe and adds one uniformly selected solid non-ore false outline, visually matching real ores. Real outlines, native mining drops and wear remain intact. A derived ore-reveal action avoids cancelling mining or rolling Unbreaking twice. A pickaxe broken by the same mining action has no surviving pool to charge. The ritual traces four square ore pockets.

Verification: real ServerPlayerGameMode mining of both substrates, native loot and wear, ore tags/radius, cooldown renewal, chance/tool/substrate gates, one fake addition and actual integrity spend, category, bounded payload round trip and expiry rules. The headless suite does not prove rendered through-wall appearance or owner-only network delivery; those remain client checks.

## Sifting — b595f09a

Standard Book for shovels, I–III; altar-only, no backlash. Direct player harvests of dirt, sand or gravel have a 15/30/45 percent chance to add exactly one bonus item. Level I equally rolls clay ball, flint, bone or bone meal; II adds copper nuggets; III adds iron and gold nuggets. The bonus joins the native drop list, preserving Silk Touch and Fortune loot and respecting block-drop cancellation and gamerules. Other blocks, tools and non-player breaks do not qualify. The ritual shakes a sieve grid and releases grains below it.

Verification uses real ServerPlayerGameMode.destroyBlock for all substrates and levels, exact bonus counts, Silk Touch/Fortune preservation, failed chance and wrong tool/block, no-player mining, reviewed category/access and game-free chance/pool boundaries.

## Fire Aspect III spread — 10cb1d2c

Existing vanilla enchantment, still capped at II with the mod's over-cap ceiling III and existing wielder-ignites backlash. Native III ignition keeps its twelve-second burn on the struck primary mob, then spreads four-second fire once to non-allied mobs within 1.5 blocks. A hostile primary spreads only to hostile neighbors; a passive primary permits both hostile and passive neighbors. Allies and fire-immune mobs are excluded, and the four-second secondary burns never propagate again.

The native post-attack ignition is the anchor. Native sweep hits that dispatch Fire Aspect can spread; Echo/Arcing raw hurtServer calls do not synthesize twelve-second ignition or additional spread. Vanilla I/II remain unchanged. Axe application continues through the mod's existing altar widening, not a new vanilla support rule. Lookup text describes the approved perk.

Verification drives actual Player.attack for twelve-second primary burn, four-second neighbors, hostile/passive targeting, allies, radius and no chain, vanilla II, raw secondary-damage exclusion, retained ceiling/support and an actual forced self-ignite backlash that cancels primary fire and spread.

## Stagger — 2e2d060f

Standard Book for swords and axes, I–III; altar-only, no backlash. A successful primary melee hit has a 15/25/35 percent chance to slow a non-player mob's movement and melee/ranged attack clocks by 25/40/55 percent for three seconds. Wither, Ender Dragon and Warden are immune. Nested power damage, sweeps and failed hits do not activate it. A stronger active slowdown wins; a later successful proc renews the window. Aim, navigation and damage remain native. A separate transient movement modifier composes with Frostbite and expires even without an attack poll. The ritual pauses a weapon-shaped pendulum in an arc.

Hooks cover ordinary melee and ranged goals, actual bow/crossbow charging and release, brain melee/crossbows, and Blaze, Ghast, Shulker, Guardian, Ocelot, Phantom, Vex, Slime/Magma Cube and spell warmup paths. Phantom and spell goals sample their native half-rate clock; world-tick sampling previously doubled Phantom I's slowdown. Brain cooldown expiry counts only future held ticks before the effect ends. Ravager roar and passive retaliation effects remain outside the attack-cadence hooks.

Verification includes actual primary Player.attack, player/boss immunity, expiry and refresh, real melee health changes, snowball and Blaze fireball launches, Skeleton/Pillager charge counters, half-rate Phantom timer progression and construction of all additional private-goal owners on a dedicated server. Game-free rules verify tier values, exact held-tick fractions and brain expiry arithmetic. Disabling primary/clock behavior, weapon-charge holding, and the half-rate correction each fails its corresponding live regressions.
