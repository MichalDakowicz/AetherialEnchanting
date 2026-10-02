[← Overview](../OVERVIEW.md)

## 9. New enchantments

### Flight enchantments (settled 2026-09-30)

**Rocketeer** (Cellar `fd85265b`) is single-level, altar-only, without backlash or an over-cap ceiling.
A fresh jump press while gliding uses one firework from any player inventory slot, including offhand.
It requires usable elytra or usable Phantom Mantle wings. With Airborn on that same chest item, two fresh
Space presses within seven game ticks activate takeoff; no two physical jumps are required. The first
press stays ordinary and spends no rocket. If still grounded at the second press, launch two blocks
through normal collision physics, then start gliding and fire the reserved rocket at its apex. If already
airborne, start gliding and fire the rocket immediately, without another upward jump impulse. Holding jump
or changing another input key cannot spend another rocket. Missing fireworks, unbound/exhausted wings,
fluids, mounts, climbables, levitation or creative flight refuse the use. Ordinary jumps remain when
takeoff is unavailable; a single grounded press is always ordinary. Creative material consumption follows vanilla.
Burden still lowers launch height. Extra presses during takeoff do not restart it or spend another rocket.
While Airborn hover is active, a fresh jump press instead spends one rocket on a collision-aware two-block
vertical lift, then resumes the same hover. It does not start gliding, refill the hover timer, or spend
additional rockets while jump stays held. A ceiling stops the lift and resumes hover at the reachable height.

**Windbreaker** (Cellar `cd927f4f`) is altar-only, levels I–III with no over-cap ceiling or backlash.
While wearing usable elytra or a usable Phantom Mantle chestplate, glide and firework flight speeds
increase by 20% / 40% / 60%. Vanilla steering and drag remain; both glide physics and attached rocket
thrust use the same scaled velocity units. Unbound or exhausted wings gain nothing.

**Airborn** (Cellar `4f53eead`) is altar-only for chestplates and elytra. Level I removes only the
airborne mining penalty; underwater penalties remain. Its ceiling is IV. Over-cap levels II / III / IV
allow a fresh crouch press in midair to brake into a lightly steerable hover for 2 / 4 / 6 seconds.
Crouch must stay held. Hover recharges five seconds after it ends, including expiry, releasing crouch,
landing, gear removal, fluids or climbing. It can be activated again in midair with a fresh crouch press
after that cooldown; landing cannot bypass the wait. Hover stops gliding and retains fall distance.
Ending hover in midair resumes ordinary gliding when worn elytra or Phantom Mantle wings remain usable;
no jump or rocket is needed. Landing or losing flight eligibility does not start gliding.
Creative flight, riding, fluids, climbables and levitation exclude it. Activation rolls ordinary
over-cap backlash against the chest item: a failure consumes the activation and integrity, and falling
continues. A failed activation starts the same five-second cooldown immediately. Level I's mining benefit
never rolls this backlash. This timed recharge replaces the original once-per-landing rule.

The following groups are registered normally as this mod's own entries.

### Curses (settled 2026-09-30)

The seven new curses are single-level, altar-only enchantments, with no over-cap ceiling or instability
backlash. They join `#minecraft:curse`, so the grindstone preserves them and the altar's curse ritual can
remove or transfer them.

**Curse of Fragility** (Cellar `9019d2d6`) fits any durability item and prevents all durability repair:
anvil materials and combining, crafting repair, grindstone combining, Mending, and Dusk. It is incompatible
with Mending and Dusk. Renaming, single-input grindstone disenchantment, and integrity repair remain allowed.
Forced Mending does not consume experience trying to repair it. Bound Phantom Mantle wings cannot be repaired
either. Removing the curse restores repair.

**Curse of Slippery Hands** (Cellar `874af33b`) fits durability items. After damage reduces the player's
health, each cursed hand independently has a 25% chance to drop its entire stack with normal pickup delay.
Absorbed, blocked, cancelled or rejected damage gives no roll; armor and inventory items cannot slip.

**Curse of the Risen** (Cellar `c404bdea`) fits swords, axes, bows and crossbows. A melee or arrow kill has
a 10% chance to return a villager as a zombie villager, piglin as a zombified piglin, horse as a zombie horse,
or zombie as its own type. Other mobs, players and bosses are excluded. Each mob returns only once, with a
saved marker on its replacement, and equipment is not copied. Arrows use their fired weapon, so swapping
hands after shooting cannot change the curse. Echo, Arcing and unattributed environmental damage do not proc.

**Curse of Volatility** (Cellar `b632cf69`) fits any durability item. Its actual durability break produces a
power-1 explosion that hurts the holder and nearby entities, without block destruction or fire. Ordinary wear,
Unbreaking-prevented wear, unbreakable items and the elytra's nonbreaking exhaustion do not explode. The broken
stack is consumed before explosion damage is applied, avoiding a recursive break of the same equipped armor.

**Curse of Burden** (Cellar `faad6c73`) fits any durability item. Holding one in either hand ramps a movement
speed penalty linearly to 60% and jump-height penalty to 50% over 30 seconds, then caps both. Jump height
uses vanilla's discrete ascent, including block factors and Jump Boost, rather than halving launch velocity.
Swapping cursed stacks or hands keeps the buildup;
holding two does not double it. Neither hand holding Burden resets the counter and penalty immediately.
Worn armor alone has no effect. The counter is transient player state and the speed modifier is not saved.
The synced speed modifier also drives jump prediction on the client.

**Curse of Overreach** (Cellar `476606f3`) fits pickaxes, shovels, axes and hoes. A successful player cut has a 10%
chance to mine one block immediately behind it, inward from the initially clicked face. The extra block uses
normal loot, wear and protection checks; air, unbreakable blocks and denied cuts are skipped. It cannot recurse.
If the original cut breaks the tool, there is no surviving cursed tool to take the extra block. Sneaking does
not suppress this curse. Cuts without a player click cannot invent a direction.

**Curse of Dusk** (Cellar `c8a1b020`) fits any durability item. Held or worn gear repairs one durability
point by day and loses one by night, every second (20 ticks), first changing after one second equipped.
Each stack has its own transient equipped-time counter; newly equipped gear cannot borrow another item's
partial second, and unequipping resets that stack's countdown. Cadence does not depend on world age.
Unequipped inventory gear is unaffected.
It follows the dimension's default clock: 0–11999 is day, 12000–23999 night; weather does not change it.
Fixed-time dimensions or dimensions without skylight/default clock are excluded. Unbreakable gear is safe.
Night wear is exactly one point, unaffected by Unbreaking, and can break gear and trigger Volatility.
Fragility is incompatible with Dusk and prevents repair if a command forces both onto one stack.

**Where each one comes from is declared per enchantment**, exactly as its over-cap ceiling is (section 7).
There is no single rule: some aetherial enchantments can be rolled by the vanilla enchanting table at high
power, others exist only through the altar, and which is which is a data field rather than a global policy.

This is what makes discovery work without weakening the altar. A player who pulls a strangely coloured
enchantment off an ordinary table has a reason to go and find out what it is — and the ones that never appear
on a table stay unmistakably the mod's own.

**Backlash-native powers** — designed so the backlash is the power inverted, which means each gets its
consequence for free:

| Enchantment | Effect | Backlash |
| --- | --- | --- |
| Siphon | hits heal the wielder for a fraction | the heal reverses onto the wielder |
| Echo | the strike repeats at reduced damage | the echo lands on the wielder |
| Arcing | damage chains to nearby mobs | the chain earths through the wielder |
| Stasis (armour) | nullifies one otherwise-fatal hit | it fails, and the hit lands doubled |

**All four are built.** Their definitions ship as generated datapack JSON and none of them carries an effects
component, because **no `post_attack` effect is handed the damage amount** — the dispatch gives an effect the
victim and the damage source, which is enough to set something alight and not enough to take a fraction of it.
They live on the game bus beside the backlash instead. **Their source is settled by a vanilla tag rather than a
fifth registry**: absence from `#minecraft:in_enchanting_table` is exactly "the table will never roll it", so
all of the mod's own enchantments ship altar-only, and adding one to the tag is how that would change.

**Vision** is a helmet enchantment with two levels and its own incoming-damage backlash. Level I extends the
underwater environmental far plane by 35% of its vanilla range, capped at the ordinary render-distance end and
leaving the vanilla near plane, water color and ambience intact; level II adds a 0.4 floor to the lightmap's
night-vision blend, while a stronger vanilla night-vision or conduit blend remains in control. Neither benefit is
a potion effect. A backlash stores an expiry 60 game ticks ahead on the firing helmet; that synced item component
drives a three-second black render override on the client, without an effect or a bespoke packet. Its base
timing makes both levels dangerous from level I.

**Stasis is paid for twice, and that is decided.** It spends **integrity** for the save — the pool is the
budget, so a dry pool means no save, which is the zero state doing its work rather than a new mechanic — *and*
it goes on a **cooldown**, because the pool alone would turn a full pool into a short spell of immortality
rather than a number of second chances spread through a fight. The level buys a shorter wait, not a cheaper
save: making it do both would mean a higher level is better in every direction at once, which is the shape the
pool exists to avoid. The wait is held in an `aetherial:stasis_ready_at` component **on the stack**, so two
pieces of Stasis armour are two independent second chances.

**Their consequences scale with level, not with depth past the cap.** All four are `base`-timed — dangerous at
levels the game itself would grant, where depth is zero — so a depth-scaled consequence would be no consequence
at all for the levels most players will ever see. This is the one place section 9's rows differ arithmetically
from section 7's.

**Utility powers** — vein mining, auto-smelt, soulbound and similar. These drift from the enchanting fantasy
and compete with mods players already have, which was weighed and accepted: tool backlash ("the vein is
consumed, nothing drops") is punchy enough to earn its place.

**Highstep** is a single-level boots enchantment. While worn, it adds 0.6 to the player's normal 0.6 step
height, giving 1.2 blocks of clearance. This lets the player step up a full block without jumping even from
lower surfaces such as dirt paths. It is altar-only and has no backlash or over-cap ceiling.

**Longreach** is a helmet enchantment with three levels. While worn, it adds one block of block-interaction
range per level: 4.5 blocks normally becomes 5.5 / 6.5 / 7.5 blocks. The same range applies to placement,
breaking and other block interactions, because all use the player's block-interaction-range attribute. Removing
the helmet removes the bonus. Longreach is altar-only and has no backlash or over-cap ceiling.

**Climber** is a chestplate enchantment with two levels (Cellar `b442cac2`, settled 2026-09-29). While worn
on ladders, regular vines, weeping vines, twisting vines, cave vines or scaffolding, looking at least 30
degrees above the horizon climbs automatically, and looking at least 30 degrees below descends automatically,
without movement keys. Level I travels at 1.5 times vanilla's climb speed and level II at twice that speed.
Within 30 degrees of the horizon, vertical movement remains vanilla, with no Climber speed boost. Horizontal
travel is unchanged. Sneaking still prevents downward sliding on ladders and vines, while scaffolding retains
its normal sneak descent. Removing the chestplate removes the bonus. Climber is altar-only and has no backlash or
over-cap ceiling.

**Pilfer is built: `aetherial:pilfer`, for swords and axes, levels I–III** (settled 2026-09-26).
Every direct player melee hit that takes health from a non-player mob has a **5% / 10% / 15%** chance to
roll that mob's normal kill loot table and drop **one randomly chosen resulting item stack**, with its rolled
count and components intact. At **level III only**, each sword sweep target that loses health gets a separate
**10%** chance; the directly struck target keeps its **15%** chance. Levels I and II do not proc on sweep
targets. A blocked, cancelled, invulnerability-rejected or fully absorbed hit gives no roll. An empty loot roll
gives no item.

The loot roll uses the actual mob, player attacker, melee damage source and player luck. Player-kill conditions
and Looting therefore work as they do for a kill with that weapon, including NeoForge loot modifiers. This is
the entity's loot table, including a custom table and seed when present; it does not copy equipment drops,
experience or special death callbacks. Pilfer itself deals no damage and never kills the mob. A lethal melee
hit is still eligible, and its ordinary death drops remain in addition to any Pilfer stack.

**Every eligible hit can proc again on the same mob.** There is no cooldown, stolen marker or per-mob limit,
and stealing a stack never consumes a later death drop. Projectile and other indirect damage, fire ticks,
Thorns, Echo and Arcing cannot proc it. Vanilla Withers and Ender Dragons are excluded, as are modded entities
in NeoForge's **`#c:bosses`** tag. A modded boss that does not join that tag needs a datapack to add it; there is
no reliable generic boss flag beyond the tag.

**Pilfer has no instability backlash and no over-cap ceiling.** It ships altar-only, like the other aetherial
enchantments. Its supported-item tag contains `#minecraft:swords` and `#minecraft:axes`, allowing modded
weapons in those tags without admitting the other weapons in vanilla's broader enchantable tags.

**Phantom Mantle** is a single-level, altar-only chestplate enchantment. It binds one physical elytra to the
chestplate, preserving the chestplate's armour and granting visible wings and elytra gliding. The elytra's
current wear becomes a separate glider durability pool; its old enchantments are discarded. The chestplate's
own Unbreaking and Mending govern both pools. When the glider pool is spent, gliding stops but the armour remains.
Mending XP repairs both pools when both are damaged, and repairs the sole damaged pool when only one needs it.
Phantom membranes repair the glider pool in an anvil. Altar membrane repair is planned with the separate
general altar repair page tracked by Cellar `c57c175d`.

**Pullback** is a bow enchantment with levels I–III (Cellar `d558bdd3`, settled 2026-09-27). After the
vanilla bow reaches full draw at 20 ticks, holding it for up to 20 more ticks linearly increases arrow launch
speed. The maximum speed bonus is 20% / 40% / 60% at levels I / II / III. Hit damage keeps the earlier
10% / 20% / 30% bonus curve; only range and travel speed increase further. This applies after Power and other
weapon damage effects, preserving their contribution and vanilla's full-draw critical shot. Holding
past 40 ticks adds nothing. Pullback is altar-only, has no backlash or over-cap ceiling, and coexists with
Power and Punch. While the player holds a Pullback bow, a small meter appears below the crosshair once vanilla
full draw is reached. It fills during the extra second, then turns white and shows **READY** at maximum speed.
It disappears when the bow is released or use stops.

**Aim Assist** is a bow and crossbow enchantment with levels I–III (Cellar `f0aa0639`, settled
2026-09-29). While a bow is drawn or a crossbow is charging or charged, it chooses the visible living
target nearest the shooter's crosshair within 32 blocks plus 4 blocks per level of Power on that bow or
crossbow (up to 60 blocks at Power VII). Mobs and players are eligible; the shooter,
dead entities and spectators are not. The target's hitbox, rather than only its center, determines how
close it is to the crosshair, so aiming directly at a large mob still counts. Levels I / II / III allow
4° / 8° / 12° off the crosshair. These are initial tuning values.

Each fired **arrow** can lock an initially visible target once. In clear flight it curves toward the target's
center by at most 2° / 4° / 6° per tick at levels I / II / III, preserving its speed before vanilla drag
and gravity. When blocks obstruct that line, it searches for an arrow-sized route through openings from
its current position to the target and recalculates each tick while guidance is active. It starts turning
when a block ahead cuts the direct route, rather than waiting until the last block, and can turn up to
90° near a detour or snap
away from an imminent collision. A route segment can slow an arrow enough to make a corner. Search is
bounded to 2048 cells and a 12-block margin around start and target; if no route is found, vanilla
collision still applies. At six blocks from the target's hitbox, guidance ends for the rest of the
flight; normal arrow motion decides the hit, even if the target moves farther away again. Moving the
crosshair or encountering another mob cannot retarget an arrow. An arrow that loses its target
continues normally. Crossbow fireworks do not home. Aim Assist adds no damage or over-cap ceiling,
and is altar-only. It coexists with Pullback and vanilla bow and crossbow enchantments.

Aim Assist can backlash at levels I–III using the ordinary backlash chance and integrity cost. Its
backlash makes the shot fire as a normal arrow without a target lock; it does not eat ammunition or
cancel the shot. Power or Punch backlash on the same weapon can still misfire normally. One roll covers
each bow shot or crossbow volley, so every Multishot arrow shares the lock failure. Firework-only
crossbow shots do not roll Aim Assist's arrow-only backlash. Because this can backlash from level I,
the altar requires a Brazier to create or apply it.

Only the shooter sees the chosen target outlined during aim. The fired arrow keeps that outline on its
locked target during the ballistic finish, until it hits that target or terrain. A backlashed shot has
no post-fire outline. An arrow that disappears or a target that dies also
ends the outline. Multiple arrows can keep their own targets outlined at once. This is a client visual;
server gametests cover the lock and its release, but the outline itself still needs a live client check.

**Bubblestream** is a single-level bow and crossbow enchantment (Cellar `502d00d8`, settled
2026-09-29). Its arrows use normal air drag (`0.99` per tick) throughout underwater flight instead of
vanilla's water drag (`0.6`), including when fired underwater. Vanilla's bubble particles already trace
underwater arrows, so no separate particle effect is needed. It is altar-only and has no backlash or
over-cap ceiling. Crossbow fireworks are unchanged.

**Autoloader** is a two-level crossbow enchantment (Cellar `405f13c3`). After a fired shot, level I
automatically loads one arrow while the crossbow stays held. Its reload takes 150% of manual charge
time. Level II loads up to two successive extra arrows, each at 125% of manual charge time, and
continues while the crossbow sits in inventory. Quick Charge affects the underlying manual duration.
Each automatic load consumes normal arrow ammunition; firing a manually loaded shot starts a new
chain. It is altar-only, with no backlash or over-cap ceiling.

**Recall** is a three-level bow and crossbow enchantment (Cellar `4966bf56`). An arrow that misses
has a 25%, 50%, or 75% chance to return at levels I, II, or III. A miss is a block impact or arrow
despawn; each arrow rolls once, even when it later despawns after hitting a block. An arrow that struck
a living target does not qualify. Only ammunition actually consumed can return, so Infinity and extra
Multishot arrows cannot create ammunition. The return goes to the shooter's inventory or drops at
the shooter when inventory is full. It is altar-only, with no backlash or over-cap ceiling.

**Pearlshot** is a single-level bow and crossbow enchantment (Cellar `42e7481f`). While crouching
with an ender pearl in the offhand, a bow needs an available arrow but fires the pearl instead;
the arrow stays unconsumed. Creative counts as having an arrow, as it does for vanilla bows. An armed
Pearlshot bow with no arrow does nothing when used, rather than letting the click throw the offhand
pearl by hand. A charged crossbow fires its loaded arrow and an offhand pearl together.
The pearl uses the weapon's arrow shot speed, including bow draw strength. The pearl is consumed
unless the shooter has infinite materials. It is altar-only, with no backlash or over-cap ceiling.
Firework-only crossbow shots remain ordinary fireworks. With Landmark, the aiming preview shows
the pearl's path; on a crossbow, beside its arrows'.

**Ricochet** is a three-level bow and crossbow enchantment (Cellar `70ab8ecd`). An arrow that hits
a block or living target redirects toward the nearest visible living target within 12 blocks.
Level I allows one redirect, level II two, and level III three. Each successor arrow keeps the
original shot's base damage and impact speed; no target leaves the ordinary impact behavior.
The same arrow ammunition is carried through the chain, so the bounces cannot duplicate pickups.
It is altar-only, with no backlash or over-cap ceiling.

**Landmark** is a single-level bow and crossbow enchantment (Cellar `b2c25abf`). It is an aiming
preview: while a bow is drawn far enough to fire (from its third tick of draw), or a crossbow is
charging or holding a charged load, every projectile the shot would launch gets a dashed white line
along its predicted flight and a small dashed white box on the first block or entity it would strike.
A Multishot volley shows each of its arrows, fanned exactly as vanilla fans them: a crossbow turns its
view about the shooter's own up vector, a bow turns its yaw, and the count and spread are read from the
enchantments' own effect data. A Pearlshot bow shows its pearl alone, since its arrow is not fired; a
Pearlshot crossbow shows its arrows and its pearl. The drawing follows ProjectilesTrajectoryPreview,
which the user pointed at (2026-09-30), except for the dashes. Dash and gap are measured by the
angle they span at the camera (provisionally 1.2 degrees on and 3 off), so they look the same size on
screen near and far; every pattern measured in blocks, PTP's half-a-tick included, closed up into
specks where the shot falls away into the distance. A shot whose first strike is an entity rather
than a block draws its line and its marker in red instead of white, per projectile. In first person the line starts at the
drawn bow or crossbow rather than under the eye, and eases into the true path by the impact; the
sideways start also lets the arc's fall show on screen, which a line from the eye cannot, because it
lies in a plane through the eye. In third person the line starts at the real launch point. The hand
offsets are provisional. The marker is a half-block cube whose twelve edges are each three dashes with
two gaps, so every corner stays solid. The lines and markers follow the crosshair, move as the bow draws
and through Pullback's overdraw, and disappear as soon as the shot is fired; nothing marks where a shot
actually landed. Each path follows its projectile until impact or until it falls below the bottom of
the world, with no fixed range, including shots that arc above the build limit. Underwater arrows take
vanilla's water drag, and Bubblestream arrows keep air drag. A projectile whose flight finds no impact
— it falls out of the world, reaches chunks the client has not loaded, or outlasts the per-frame cost
guard — shows neither line nor marker, while the rest of its volley still shows; firework entries in a
crossbow's load are never previewed. The preview ignores the random spread, Aim Assist homing and
Ricochet bounces. Only the shooter sees it; nothing is sent to other players. It hides with the HUD and
while a screen is open. It is altar-only, with no backlash or over-cap ceiling. Gametests check each
predicted path, tick by tick, and each impact against real arrows and pearls, Multishot volleys aimed
upward included; the rendered lines and markers need a live-client check.

**Suspend** is a two-level bow enchantment (Cellar `d67fda06`). While the holder is airborne with a
fully drawn Suspend bow (20 ticks of draw, Pullback's overdraw included), their downward speed is capped at
0.125 blocks per tick; upward motion is untouched. It is a slow fall only, **not** fall-damage protection:
the fall distance keeps counting through the slow descent, so a long drift still hurts on landing exactly
as the same drop would at full speed. Level II adds three things: the cap starts at half draw (10 ticks);
it lingers for 1 second (20 ticks) after the draw ends, whether the bow is released, the draw cancelled or
the bow swapped away, but only if Suspend was active at that moment; and while fully drawn, horizontal air
acceleration is 50% stronger. That boost applies on top of vanilla's bow-draw movement cut rather than lifting
it, for about 30% of normal air control. The linger gives no air control, and landing ends it, as does
anything else that switches Suspend off. Suspend does nothing on the ground, while creative or spectator
flying, gliding, riding, in water, lava or another fluid, on a climbable block, or under Levitation. A bow
drawn in either hand counts; a crossbow never does. Levels above II act as II. It is altar-only, with no
backlash or over-cap ceiling.

**Cinderline** is a single-level fishing rod enchantment (Cellar `94e3493e`, settled 2026-09-27).
Its bobber survives and fishes in lava in any dimension, using the ordinary bite timing and a separate
`aetherial:gameplay/lava_fishing` loot table. That table holds Nether quartz, gold nuggets, Nether wart,
magma cream and obsidian, with rare blaze rods and ancient debris. Initial weights are provisional; rare
entries gain weight from fishing luck. Water fishing, including its usual loot table, is unchanged. The
cast rod determines whether its bobber can fish lava, so swapping hands cannot grant the effect to a plain
cast. Cinderline is altar-only, has no backlash or over-cap ceiling, and coexists with Lure and Luck of the Sea.

Lava catches start above the fluid surface before vanilla's reel velocity carries them to the player;
spawning them at the submerged bobber burned items before they could leave. Lava bites and approaching
fish use lava and flame particles with a lava pop instead of water bubbles, fishing splashes, and the
water splash sound. Ordinary water fishing keeps vanilla's effects.

**Wrangler** is a fishing rod enchantment with levels I–III (Cellar `1df96d8a`, settled 2026-09-27).
Reeling in a hooked mob or player multiplies vanilla's one-time pull impulse by 2 / 3 / 4 at those
levels. Hooked item entities keep vanilla's pull. The level is copied from the casting rod onto the
bobber, so switching rods during a cast does not change its strength. It is altar-only, has no backlash
or over-cap ceiling, and coexists with Cinderline, Lure, and Luck of the Sea.

**Double Hook** is a fishing rod enchantment with levels I–III (Cellar `b740188b`, settled 2026-09-27).
Each cast has a 10% / 20% / 30% chance to launch two visible bobbers. They have separate bite windows.
A rod click reels one biting bobber and leaves the other fishing; if both bite, each takes a click. A click
with neither biting ends the cast. Each bitten bobber rolls its own loot table, never copies the other catch.
In water both use vanilla fishing loot, and on a Cinderline lava cast both use Cinderline's lava table. Each
catch passes through its own ordinary fishing event, item spawning, experience and statistics path. Hooked
entities use vanilla's pull path on each bobber. The chance is fixed when the rod is cast. Double Hook is
altar-only, has no backlash or over-cap ceiling, and coexists with Cinderline, Wrangler, Lure, and Luck of
the Sea.

**Furrow** is a hoe enchantment with levels I–III (Cellar `18c015e0`, settled 2026-09-30). Tilling a block
tills a flat square on that block's layer: **2x2 / 3x3 / 4x4** at levels I / II / III. The 3x3 is centred on the
clicked block. The even squares have no middle, so they lean toward the half of the clicked block the
crosshair is over: a 2x2 is the clicked block plus the three toward that corner, and a 4x4 has the clicked
block in its middle four. **Wear is one durability per block actually tilled**, so a neighbour vanilla
refuses (stone, a block over the dirt) costs nothing, and a hoe with little life left tills the blocks nearest
the click before it breaks. Each block is tilled by the hoe's own use, so coarse dirt, rooted dirt, paths and
the air-above rule behave as they do by hand, and other mods' placement protection still applies. **Sneaking
tills one block.** Furrow is altar-only and has no backlash or over-cap ceiling. It replaced an earlier
3x3 / 5x5 / 9x9 line on the Cellar entry once the per-block wear made 81 durability for a click untenable.

**Harvester** is a hoe enchantment with levels I–III (Cellar `e2f80c91`, settled 2026-09-30). **Right-click**
a crop, or the soil under one, with the hoe and every fully grown crop in a square centred on it is broken as
the player would break it, so Fortune applies: **3x3 / 5x5 / 9x9** at levels I / II / III. The jump from 5x5
to 9x9 is intended; the user was asked whether it was a slip for 7x7. Breaking a crop by hand stays vanilla.
**The hoe takes no durability**, however many crops it takes. Unripe crops are left standing, and sneaking
does nothing. It composes with Replanter without either knowing the other: the crops are dropped through the
ordinary drops path, so a hoe carrying both plants each one back, each paying its own seed, and the crops
nearest the click are replanted first when the seeds run short. A creative player gets the removal without the
drops, as by hand. A ripe sweet berry bush is taken whole rather than picked; without Replanter it is gone.
Harvester is altar-only and has no backlash or over-cap ceiling. It does not fire the break event, which claim
mods cancel and the backlash machinery rolls on, so a protection mod that only listens there does not see the
extra crops; spawn protection, the world border and adventure-mode rules are still respected per column.

**Timber** is an axe enchantment (Cellar `26f83fce`, settled 2026-09-30). Breaking one log has a
**20% / 40% / 60% / 80%** chance to fell its tree at levels **I–IV**; **V is over-cap and has a 100% fell
chance**, subject to its backlash. Logs of the struck kind connect through faces, edges and corners; at least
**three distinct natural leaves must touch a log face**. Player-placed persistent leaves do not count. The draft's
additional safety bound refuses clusters of 256 logs or more whole; 255 is the largest accepted cluster.
This is a heuristic, not saved log provenance: a small log build touching enough natural foliage can qualify.

Every broken log costs **one normal durability use**, with Unbreaking and unbreakable tools working normally.
Extra cuts stop with one durability point reserved for vanilla's original cut, so a failing axe cannot finish
that cut for free. Leaves lose their support and decay quickly through vanilla's own no-tool random tick;
**Silk Touch on the axe never carries to leaves**, and foliage still supported by another tree stays standing.
**Sneaking cuts one log.** Timber is altar-only. Only V can backlash: the original log and tree survive,
integrity is spent, and the ordinary mining slip applies, including hidden mining fatigue and the non-breaking
durability chip. The extra cuts respect loaded chunks, spawn protection, world borders and game-mode
restrictions; like Vein Mining, they do not post separate break events for claim-mod protection.

**Replanter** is a single-level hoe and axe enchantment (Cellar `39e23b12`, settled 2026-09-30). Breaking a **fully
grown** crop with the hoe plants it again at its youngest age, on the spot it grew. The seed is paid for: one
is taken from the crop's own drops, and only if those hold none, one from the player's inventory; with neither,
nothing is planted. An unripe crop is never replanted, so a field can still be cleared with the hoe that farms it,
and **sneaking breaks a crop without replanting it**. The seedling it plants is **shielded from the player who
planted it for one second** (20 ticks, provisional), so a held attack button does not break the crop it just
paid a seed for; other players, other blocks and grown crops are never shielded. It reads a crop's maturity as the top of its `age`
property and its seed as the item that places it, so it needs no table: wheat, carrots, potatoes, beetroots,
nether wart, cocoa (which returns on the same log face) and sweet berries ship in `aetherial:farm_crops`, and
a datapack adds another mod's crop there. Replanter is altar-only, with no backlash or over-cap ceiling.

**Replanter's tree half is built** (Cellar `121ae857`). Felling a tree with an axe carrying Timber and Replanter
plants **one sapling at its lowest log**, one tick after the cut. The species comes from the tree's leaf loot,
with mangrove using its propagule. One matching sapling is spent from the main inventory or offhand; with none,
nothing is planted. Leaf decay drops occur later and are not collected to pay for planting. Unsuitable soil or
an occupied base consumes nothing. The sapling shares the planter's one-second break shield. Replanter alone on
an axe does nothing, and its supported-item tag now includes `#minecraft:axes` as well as hoes.

**The stabiliser, and it is built: `aetherial:grounding`, shown as Grounding.** It competes for the same item
slots as everything else, creating the mod's central build tension: spend a slot on power, or on not being
punished for it. It also makes the new-enchantment half load-bearing rather than decorative.

**It reduces backlash *chance* — still-open 25, decided.** Fewer firings, each costing exactly what one costs
now. The other two readings were weighed and lost: reducing *severity* would mean a second set of numbers
sitting beside section 7's table and disagreeing with it, and reducing *drain* would make the stabiliser a
bigger pool wearing an enchantment's clothes, which the altar can already sell you. Reducing chance keeps the
whole of it as **one term in `BacklashChance`**, the class that already owns every number of this kind.

**Multiplicative, not subtractive**, and that is forced rather than tidy. A flat subtraction of anything at or
above the curve's floor term would take a backlash-native enchantment at level one to exactly zero — a
stabiliser that makes Siphon perfectly safe is one that deletes half of this section — and it would be worth
wildly different amounts at different depths. A proportion is the same promise everywhere and is a sentence a
player can be told: *a quarter of the danger, per level*.

**And at the fourth level it reaches nothing, which is now the shipped rule.** This paragraph used to end *it
can never reach immunity*, the mirror of the curve's own refusal to reach certainty, and that was deliberately
overturned: a quarter per level means the fourth level is where `1 - 0.25 × level` lands on exactly zero, so
the cancel is not a rule bolted onto the curve but **the curve being allowed to terminate where it always
wanted to**. The level is derived in `BacklashChance.cancelsAt()` rather than written down, so retuning the
per-level share moves it instead of leaving a stale 4 behind.

**The sentence the old rule protected survives, by a better route.** *An item that cannot backlash is an item
with nothing borrowed on it* was the argument, and it is kept by `GROUNDING_CANCELLED_DEPLETED_CHANCE`: **a dry
pool still turns on the most grounded item in the game**, at a small flat chance. So *the loan is always owed*
is still literally true at every level the mod can grant — what changed is that the loan is collected at the
moment the budget runs out rather than continuously. The residual is flat and deliberately not scaled by
depth: the cancel is total for the curve, and letting depth back in through the one branch it does not zero
would reintroduce, in the only place it still applied, the slope the player was told their Grounding removed.

**It is a config key, `full_grounding_cancels_backlash`, and it defaults to on.** Immunity is the mod's stance
rather than an accommodation; the key exists for servers that want `MIN_GROUNDING_FACTOR` back, under which no
amount of Grounding ever buys silence. Turning it off changes no other number and invalidates no item, which
is what made a config key the right shape for this rather than a datapack entry. It is a **server** config, so
it is the world's answer and not the player's, and it syncs to clients — which section 15's lookup screen
genuinely needs, since a client computing odds from its own defaults would confidently show numbers the server
was never going to roll. This is the mod's **first** config; section 6's permanent curse lock was promised one
long before and now has a spine to hang off.

**It reaches the zero state too, at a smaller rate.** *Yes*, because an enchantment that silently stops working
at the moment a player most wants it is one the altar panel cannot honestly describe — and because the zero
state *is* backlash, so a stabiliser that fought everything except it would be fighting a definition rather
than a mechanic. *Smaller*, because the pool is the budget, and a Grounding that blunted a dry pool as hard as
it blunts the curve would make running dry a thing to shrug at.

**Grounding has no handler at all**, which makes it the only one of ours that fires on no event: it is read
straight off the stack by the roll when *something else* on the item fires. **The slot it takes is the entire
cost.**

**Why it cannot backlash on itself, corrected.** This used to say it declares no backlash timing *and no
ceiling*, "so it can never reach a level at which the default timing would bite". **It has a ceiling now**, and
that reasoning is dead: at its ceiling Grounding *is* over cap, `BacklashTiming.DEFAULT` answers yes, and the
first gate opens. The only thing still refusing it is **the second gate — the absent row in section 7's flavour
table**, which an enchantment with no consequence the mod can name can never pass. That absence went from one
of two protections to the only one without a line of code changing anywhere, which is the kind of thing found
by a player rather than by a reader, so `grounding_does_not_itself_backlash` now walks every level up to and
including the ceiling instead of checking level one. It ships **altar-only** like everything else of ours — it was the obvious candidate for the
discovery hook above, being harmless, and that was decided against: everything aetherial comes from the altar.

**It is placed and priced exactly as Renewal is** — the same `#enchantable/durability`, the same `any` slot
group, the same anvil cost. The two are no longer *identical*, because Grounding now declares a ceiling and
Renewal does not; the choice the paragraph below sells is unaffected, since a ceiling is something the altar
offers afterwards rather than a term in what either costs to fit. That is deliberate rather than lazy: the paragraph below sells the two as a choice
for one slot, and a choice is only real if both fit in the same place and cost the same to fit. Pricing them
apart would have made the decision partly economic when it is meant to be entirely about which problem you
have.

The name is not the spec's own word. *Stabiliser* reads as a noun for a thing you install; every vanilla
enchantment is a participle or a state. **Grounding** is both, and it is the sentence the mod already tells —
Arcing's backlash earths through the wielder, and this is what gives the borrowed power somewhere else to go.

**Passive integrity repair** — a later enchantment that slowly restores integrity from the player's stored
essence, without a visit to the altar. This is deliberately **Mending's analogue**: Mending repairs durability
from XP orbs, this repairs integrity from essence. The parallel is the point — a player already understands the
shape, and it gives the essence pool a second job beyond ritual payments.

It is **distinct from the stabiliser**: one prevents damage, the other repairs it, and a player should be able
to choose between them or spend two slots to have both.

**It is called Renewal** (settled 2026-09-21), and it is **built**: `AeRenewalHandler` on the player tick, with
its arithmetic in `RenewalRepair`. Three things about the build are decisions rather than details. It repairs
**only what is equipped**, though it may be *placed* on anything with durability — repairing a chest full of
gear would make integrity a problem solved by owning backpacks, and Mending draws the same line. It **can never
backlash**: it ships no `enchantment_backlash` entry and no ceiling, so an enchantment whose job is repairing
instability is never a source of it, and section 14's Brazier rule does not bind it. And **a player who cannot
pay gets nothing** — not a free point, not a part-paid one. Renewal's model is Mending and Mending is free, so
that is the rule most likely to be relaxed by a later edit, and it is the one thing here with tests written
specifically to stop that.

### When an enchantment backlashes is declared per enchantment

Some aetherial enchantments are dangerous from level one; others only once pushed past their cap. **This is a
data field**, like the ceiling (section 7) and the source (above), not a global rule.

It ships as a **fourth datapack registry**, `data/<namespace>/aetherial/enchantment_backlash/<enchantment>.json`,
holding one value: `"timing": "base"` or `"timing": "over_cap"`. **Absent means `over_cap`** — the ordinary
borrowed-power rule — so only the dangerous ones have to say anything, and a half-written pack can never make
an enchantment newly dangerous. It is a registry of its own rather than a field on the ceiling entry because
the ceiling registry treats *an entry exists* as meaningful in itself; a field there could not be declared
without also declaring a ceiling, and an enchantment dangerous at level one with no over-cap levels would have
to file a decoy number.

The cost of that flexibility is real and was accepted: **"backlash means over-cap" stops being a rule that can
be taught**, and a player cannot tell whether an enchantment is safe without checking it. Something therefore
has to carry that information — an enchantment that can turn on you must say so.

**And it is not the tooltip.** This section used to say it was, and that was overruled once there was something
to weigh it against: spelling an enchantment's effects out on the tooltip is too many lines, and a tooltip that
grows a paragraph per enchantment is worse than one that says less. The warning lives in two places instead:

- **On the altar, while you are applying it.** This is the moment the information is actually load-bearing —
  the player is choosing to take the enchantment on, and the GUI has the room to say what it does and what it
  costs in full sentences rather than in a word.
- **In a lookup screen, on a shortcut**, for afterwards. Applying it is one moment and owning it is the rest of
  the game, so there has to be a way back to the same text without visiting an altar.

Section 11's tooltip therefore keeps doing only what it already does: colour by depth past the cap, and name the
enchantment as ours or vanilla's. It does not grow a danger line.

**Any enchantment that can backlash at base level requires a Brazier to create or apply** — the rule that keeps
integrity drain and integrity refill gated behind the same block. See section 14.
