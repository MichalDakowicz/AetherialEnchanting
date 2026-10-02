# Power and utility

[Design reference](README.md) · [Roster](CATALOG.md) · [Previous: core powers](01-core-powers.md) · [Next: Standard enchantments](03-standard-enchantments.md)

Eighteen Aetherial powers in one reference, ordered by gameplay impact in the full roster.
All eighteen Aetherial categories and Book carriers are implemented. Entries in this section and Core
powers form the agreed Aetherial list; every other enchantment is Standard. Numeric tuning and other
explicitly unresolved parameters remain provisional unless settled. Fields are directly editable.

| Order | Enchantment | Category  | Carrier | Levels                   | Backlash                                                      |
| ----- | ----------- | --------- | ------- | ------------------------ | ------------------------------------------------------------- |
| 07    | Grounding   | Aetherial | Book    | I–IV; IV is over-cap     | None of its own                                               |
| 08    | Vein Mining | Aetherial | Book    | I–III                    | Mining slip; original ore and vein survive                    |
| 09    | Timber      | Aetherial | Book    | I–V; V is over-cap       | V only: mining slip; original log and tree survive            |
| 10    | Siphon      | Aetherial | Book    | I–III                    | Failed swing; wielder takes 2 / 4 / 6 damage                  |
| 11    | Arcing      | Aetherial | Book    | I–III                    | Failed swing; wielder takes 2 / 4 / 6 damage                  |
| 12    | Pilfer      | Aetherial | Book    | I–III                    | None                                                          |
| 13    | Airborn     | Aetherial | Book    | I–IV; II–IV are over-cap | Starts hover; early or user-ended drop without flight restart |
| 14    | Pearlshot   | Aetherial | Book    | I                        | None                                                          |
| 15    | Echo        | Aetherial | Book    | I–III                    | Failed swing; wielder takes 2 / 4 / 6 damage                  |
| 16    | Harvester   | Aetherial | Book    | I–III                    | None                                                          |
| 17    | Longreach   | Aetherial | Book    | I–III                    | None                                                          |
| 18    | Suspend     | Aetherial | Book    | I–II                     | None                                                          |
| 19    | Autoloader  | Aetherial | Book    | I–II                     | None                                                          |
| 21    | Cinderline  | Aetherial | Book    | I                        | None                                                          |
| 22    | Vision      | Aetherial | Book    | I–II                     | Incoming hit: 1.5-second blackout                             |
| 26    | Auto-Smelt  | Aetherial | Book    | I                        | Mining slip; original block survives                          |
| 28    | Double Hook | Aetherial | Book    | I–III                    | None                                                          |
| 30    | Recall      | Aetherial | Book    | I–III                    | None                                                          |

Major Aetherial powers can use books without joining the narrower Rune subset. Grounding and Airborn's
weaker levels remain within their entries rather than classifying one enchantment twice. Minecraft
over-cap enchantments are excluded.

Backlash is optional. A currently safe enchantment keeps no backlash unless a tailored consequence fits
its mechanic and is agreed. Aetherial classification alone does not require one. Grounding, Pilfer,
Pearlshot, Harvester, Longreach, Suspend, Autoloader, Cinderline, Double Hook, and Recall retain no backlash.

Existing chance/drain values are in the [shared reference](README.md#backlash-reference).
The [artifact reference](04-artifacts.md) records selected implemented requirements, including
stronger-level gates. Encounter frequency and optional Minecraft-tier reuse remain separate tuning choices;
the [implementation record](IMPLEMENTATION.md) describes current payment and transfer rules.

## Grounding

| Field              | Specification                                                          |
| ------------------ | ---------------------------------------------------------------------- |
| ID                 | aetherial:grounding                                                    |
| Category / carrier | Aetherial, reviewed / Book                                      |
| Equipment          | Durability-enchantable items                                           |
| Levels             | Normal maximum III; declared ceiling IV                                |
| Backlash           | None of its own                                                        |
| Design status      | Category reviewed; Book carrier implemented; tuning provisional; existing effects retained |

### Effect

Grounding reduces other enchantments' backlash chance on the same item. It changes chance, rather than
damage severity or integrity drain.

| Level | Reduction while integrity remains        | Reduction at zero integrity               |
| ----- | ---------------------------------------- | ----------------------------------------- |
| I     | 25% of the original chance               | 10% of the original chance                |
| II    | 50%                                      | 20%                                       |
| III   | 75%                                      | 30%                                       |
| IV    | Cancel backlash under the default config | Flat 5% backlash chance under that config |

The full-cancel config defaults to enabled. Disabling it restores the reduction curve with its existing
minimum factor; immunity is then unavailable. Grounding neither fills the pool nor reduces a firing's cost.
It does not require another enchantment merely to be placed on an item; its benefit requires actual backlash risk.

### Classification basis

Level IV changes the instability rule from ongoing risk to safety while funded. That upper mechanic drives
the reviewed Aetherial classification. Lower levels provide ordinary mitigation. Book transport retains a
support enchantment without promoting it to the most transformative rune carrier.

### Implementation

Existing effects and lack of self-backlash match the stated behavior. The Book carrier is implemented;
current access is altar-only.

## Vein Mining

| Field                         | Specification                                                                       |
| ----------------------------- | ----------------------------------------------------------------------------------- |
| ID                            | aetherial:vein_mining                                                               |
| Category / carrier            | Aetherial, reviewed / Book                                                   |
| Equipment                     | Supported mining tools, used in the main hand                                       |
| Levels                        | I–III                                                                               |
| Extra ore blocks I / II / III | Up to 8 / 16 / 32 beyond the original cut                                           |
| Design status                 | Category reviewed; Book carrier implemented; tuning provisional; existing effects and backlash retained |

### Effect and limits

Mine connected blocks of the same ore in one action. Faces, edges, and corners count as connected;
the limited scan prioritizes nearby blocks. Non-ore banks do not qualify.

Each cut uses ordinary loot and tool wear. Fortune and other supported drop effects remain relevant.
Extra cutting stops when the tool cannot continue. Sneaking mines only the original block.

### Backlash

- **Trigger:** mining with this enchantment, from level I.
- **Consequence:** the original block does not break; the vein remains intact and its drops are not destroyed.
  Mining progress is lost and a short mining slip occurs.
- **Slip:** one second of hidden mining fatigue, with a brief inventory cooldown sweep as the visual cue.
  A non-breaking durability chip is part of the existing slip.
- **Chance / drain:** shared chance; ordinary integrity drain, separate from the chip.

### Classification basis

One input replaces many ore cuts, making mining workflow and resource gathering substantially different.
Per-block wear and the ore-only limit constrain it. The Aetherial category and Book carrier are implemented.

### Implementation

Existing effect and backlash remain. Extra cuts follow the current world/game-mode checks but do not
post independent break events for every claim-mod listener. This existing compatibility limitation is not
a new design change.

## Timber

| Field                             | Specification                                                                                              |
| --------------------------------- | ---------------------------------------------------------------------------------------------------------- |
| ID                                | aetherial:timber                                                                                           |
| Category / carrier                | Aetherial, reviewed / Book                                                                          |
| Equipment                         | Axes                                                                                                       |
| Levels                            | Normal maximum IV; declared ceiling V                                                                      |
| Fell chance I / II / III / IV / V | 20% / 40% / 60% / 80% / 100%                                                                               |
| Tool wear                         | One ordinary durability use per log                                                                        |
| Design status                     | Included with Vein Mining by the reviewed classification logic; Book carrier and backlash implemented; tuning provisional |

### Effect and limits

Breaking one log can fell its connected tree. Same-kind logs connect through faces, edges, and corners.
At least three distinct natural leaves must touch a log face; player-placed persistent leaves do not count.
Clusters of 256 logs or more are refused, so 255 logs is the largest accepted cluster.

The foliage test is a heuristic rather than saved log provenance. A small log build touching enough natural
foliage can qualify. Sneaking cuts only the original log.

Each broken log uses ordinary loot and wear. Extra cuts reserve one durability point for the original cut.
Unsupported leaves decay quickly with their normal drops; Silk Touch on the axe does not transfer to leaf
decay. Leaves still supported by another tree remain.

### Replanter interaction

With Replanter on the axe, a successful fell can plant one matching sapling at the tree's base.
The sapling is paid from inventory or offhand; missing saplings or unsuitable soil prevent planting without
consuming one. Timber alone does not plant a replacement.

### Backlash

- **Trigger:** a log-cut action at level V only. Levels I–IV currently have no backlash.
- **Consequence:** the original log does not break and the tree survives. Ordinary mining slip applies:
  lost mining progress, one second of hidden mining fatigue, a brief inventory cooldown sweep, and a
  non-breaking durability chip.
- **Chance / drain:** existing over-cap chance; ordinary integrity drain, separate from the chip.
- **Level-V chance before Grounding, while funded:** 10%.

### Classification basis

Like Vein Mining, one cut replaces many gathering actions. Ore gathering and whole-tree felling use the
same Aetherial classification logic even though their existing backlash starts at different levels.
Timber belongs beside Vein Mining in this section; the Book carrier is implemented.

### Implementation

Existing tree qualification, chance ladder, per-log wear, and V-only backlash remain. This grouping does
not introduce backlash at I–IV. Extra cuts have the same existing claim-mod event limitation as Vein Mining.

## Siphon

| Field                | Specification                                                                       |
| -------------------- | ----------------------------------------------------------------------------------- |
| ID                   | aetherial:siphon                                                                    |
| Category / carrier   | Aetherial, reviewed / Book                                                   |
| Equipment            | Supported weapons; main-hand use                                                    |
| Levels               | I–III                                                                               |
| Healing I / II / III | 15% / 30% / 45% of health damage dealt                                              |
| Design status        | Category reviewed; Book carrier implemented; tuning provisional; existing effects and backlash retained |

### Effect and limits

Damaging attacks heal the wielder for a fraction of the target's actual health loss. Armor-absorbed damage
does not become healing. Higher levels change the healing share, not the weapon's base damage.

### Backlash

- **Trigger:** eligible melee attack, from level I.
- **Consequence:** the attack fizzles; the wielder takes **2 / 4 / 6 damage** at I / II / III.
  These are damage points, equivalent to **1 / 2 / 3 hearts** before mitigation.
- **Chance / drain:** shared chance; ordinary integrity drain.

The current reversal is fixed damage per level, not a percentage of the heal the successful hit would
have produced.

### Classification basis

Converts outgoing damage into sustain across a fight, rather than only increasing one strike's damage.
The reviewed Aetherial category preserves this combat role; the Book carrier is implemented.

### Implementation

Values, supported-item tags, and backlash remain unchanged. The Book carrier is implemented; current access
is altar-only. Numeric tuning remains provisional.

## Arcing

| Field                           | Specification                                                                       |
| ------------------------------- | ----------------------------------------------------------------------------------- |
| ID                              | aetherial:arcing                                                                    |
| Category / carrier              | Aetherial, reviewed / Book                                                   |
| Equipment                       | Supported weapons; main-hand use                                                    |
| Levels                          | I–III                                                                               |
| Additional targets I / II / III | Up to 1 / 2 / 3 nearby mobs                                                         |
| Damage per additional target    | 35% of the original hit's health damage                                             |
| Target range                    | Existing 4-block search around the initially struck target                          |
| Design status                   | Category reviewed; Book carrier implemented; tuning provisional; existing effects and backlash retained |

### Effect and limits

The original damaging attack produces extra strikes on nearby targets. Level increases the target count;
each extra target receives the same 35% share. The wielder and original target are excluded.

Current implementation selects nearby targets around the first victim, rather than recursively searching
from each new victim. Extra strikes retain player kill credit but cannot start another Arcing or Echo chain,
and do not proc Pilfer.

### Backlash

- **Trigger:** eligible melee attack, from level I.
- **Consequence:** the attack fizzles and the arc earths through the wielder for **2 / 4 / 6 damage**
  at I / II / III, equivalent to **1 / 2 / 3 hearts** before mitigation.
- **Chance / drain:** shared chance; ordinary integrity drain.

### Classification basis

Turns a single-target weapon hit into multi-target combat. The effect is substantial without requiring
a rune carrier, like the reviewed Ricochet book.

### Implementation

Existing target selection, damage share, and backlash remain. The Book carrier is implemented; current
access is altar-only.

## Pilfer

| Field                          | Specification                                                          |
| ------------------------------ | ---------------------------------------------------------------------- |
| ID                             | aetherial:pilfer                                                       |
| Category / carrier             | Aetherial, reviewed / Book                                      |
| Equipment                      | Swords and axes                                                        |
| Levels                         | I–III                                                                  |
| Direct-hit chance I / II / III | 5% / 10% / 15%                                                         |
| Sword sweep at III             | Separate 10% chance for each damaged sweep target                      |
| Backlash                       | None                                                                   |
| Design status                  | Category reviewed; Book carrier implemented; tuning provisional; existing effects retained |

### Effect and limits

A qualifying health-damaging melee hit rolls the mob's normal kill loot table and drops **one randomly
chosen resulting item stack**, retaining its rolled count and components. This is not a single item
stripped from that stack. Player luck, applicable Looting, and existing loot modifiers participate.

Repeated hits can proc repeatedly on the same mob; there is **no cooldown or per-mob theft limit**.
Normal death drops remain, and the Pilfer roll gives no experience or copied equipment drops.

Players, vanilla bosses, and modded bosses in the common boss tag are excluded. Projectile damage,
damage-over-time, Thorns, Echo, and Arcing do not proc it.

### Backlash

None. Aetherial classification alone does not add a penalty.

### Classification basis

Allows kill-table resources to be generated before death, repeatedly, which can change farming and
resource progression. Its Aetherial classification is reviewed even without backlash.

### Artifact interaction

The [artifact reference](04-artifacts.md#farming-and-duplication-interactions) defines actual-death-only
artifact rewards. Pilfer's before-death loot rolls do not produce them. Ordinary loot and repeatability
remain unchanged.

### Implementation

Existing rates, repeatability, exclusions, and no-backlash behavior remain. The Book carrier is implemented;
current access is altar-only.

## Airborn

| Field               | Specification                                                                                       |
| ------------------- | --------------------------------------------------------------------------------------------------- |
| ID                  | aetherial:airborn                                                                                   |
| Category / carrier  | Aetherial, reviewed / Book                                                                   |
| Equipment           | Chestplates and elytra                                                                              |
| Levels              | Normal maximum I; declared ceiling IV                                                               |
| Hover II / III / IV | 2 / 4 / 6 seconds                                                                                   |
| Hover recharge      | 5 seconds after hover ends, including a backlash exit                                               |
| Design status       | Category and activation reviewed; half-duration backlash timing implemented pending balance review |

### Effect

Level I removes the airborne mining penalty. It does not remove the underwater penalty.

At II–IV, a fresh crouch press in midair brakes into a lightly steerable hover. With recharge ready and
ordinary activation conditions met, hover always starts, even when its backlash roll fires. Crouch must
remain held.
The timer ends on expiry, release, landing, gear removal, fluids, or climbing. Recharge starts when hover
ends; a fresh press can start another hover after five seconds, even without landing. Landing does not
bypass that delay.

### Limits and interactions

Hover stops gliding and retains fall distance. Hover endings without backlash resume gliding when equipped
wings remain usable; otherwise ordinary falling continues. A hover marked by backlash drops the player
without automatically resuming flight, including when the player ends it. Creative/spectator flight,
riding, fluids, climbables, and Levitation exclude activation.

Rocketeer on the same usable flight item enables rocket-assisted takeoff and a two-block rocket lift during
hover. A hover lift resumes the existing timer rather than refilling it.

### Backlash

- **Trigger:** one roll when a valid hover starts at II–IV; the level-I mining benefit never rolls.
  Backlash does not reject the activation or delay the start.
- **Consequence:** the started hover is marked for an unsafe exit. Backlash can end it early; if the player
  ends it first, that exit also drops them instead of automatically returning to gliding. An ordinary expiry
  of a marked hover likewise uses the falling exit.
- **Early-end timing:** a marked hover lasts half its ordinary duration: 1 / 2 / 3 seconds at II / III / IV,
  unless the player ends it sooner. It always starts before the early end.
- **Exit:** ordinary falling resumes with retained fall distance. Usable wings do not automatically restart
  flight. The same five-second recharge starts when the hover actually ends, not when the roll fires.
  No additional wing lockout is specified.
- **Chance / drain:** existing over-cap chance; ordinary integrity drain on the firing roll.
- **Start chances before Grounding, while funded:** 10% / 15% / 20% at II / III / IV.

There are no repeated per-tick rolls. Half duration is the current bounded tuning choice for later balance
review.

### Classification basis

Reusable midair hovering changes movement and escape mechanics. The level-I utility remains described
within the same enchantment. Its complete mechanic is reviewed as Aetherial; the Book carrier is implemented.

### Implementation

An eligible ready hover starts even when the activation roll fires. The marked state carries through to
its early or player-ended falling exit without automatic flight restart; recharge begins at that exit.
Book transport and the existing level-I mining effect remain. Acquisition and artifact tuning are tracked
separately.

## Pearlshot

| Field              | Specification                                                |
| ------------------ | ------------------------------------------------------------ |
| ID                 | aetherial:pearlshot                                          |
| Category / carrier | Aetherial, reviewed / Book                            |
| Equipment / levels | Bows and crossbows; single level                             |
| Activation         | Crouching with an ender pearl in the offhand                 |
| Backlash           | None                                                         |
| Design status      | Category reviewed; Book carrier implemented; existing behavior retained |

### Effect and limits

A bow requires an available arrow but fires the offhand pearl instead; the arrow stays unconsumed.
The pearl uses the weapon's arrow-shot speed, including bow draw strength. In survival, the arrow must
be in the player's inventory. Creative counts as having an arrow. An armed bow without an arrow does
nothing when used, keeping the click from throwing the offhand pearl by hand.

A charged crossbow fires its loaded arrows and one offhand pearl together. Firework-only loads remain
ordinary fireworks. The pearl is consumed unless the shooter has infinite materials.

With Landmark, the aiming preview shows the pearl's path; a crossbow also shows its arrows' paths.

### Backlash

None. Moving Pearlshot into this group does not add a penalty. Any future consequence needs to fit
its teleportation mechanic and be agreed separately.

### Classification basis

Turns a ranged weapon into a pearl launcher and changes teleportation reach and trajectory.
Included with the Aetherial Book powers.

### Implementation

Existing pearl consumption, arrow requirements, launch speed, crossbow behavior, and no-backlash rule
remain. Current access is altar-only; selected artifact requirements are implemented.

## Echo

| Field                           | Specification                                                                      |
| ------------------------------- | ---------------------------------------------------------------------------------- |
| ID                              | aetherial:echo                                                                     |
| Category / carrier              | Aetherial, reviewed / Book                                                  |
| Equipment                       | Supported weapons, used in the main hand                                           |
| Levels                          | I–III                                                                              |
| Extra-strike share I / II / III | 15% / 30% / 45% of the original health damage                                      |
| Backlash                        | From I: failed attack and 2 / 4 / 6 damage to the wielder                          |
| Design status                   | Category reviewed; Book carrier implemented; tuning provisional; existing effect and backlash retained |

### Effect and limits

A health-damaging attack produces one extra strike on the same victim, using a fraction of the victim's
actual health loss. Armor-absorbed damage contributes nothing. The extra strike keeps player kill credit,
cannot start another Echo or Arcing chain, and does not proc Pilfer.

### Backlash

- **Trigger:** eligible melee attack, from level I.
- **Consequence:** the attack fails and the echo hits the wielder for 2 / 4 / 6 damage at I / II / III,
  equivalent to 1 / 2 / 3 hearts before mitigation.
- **Chance / drain:** shared chance; ordinary integrity drain. The consequence is fixed damage per level,
  rather than a percentage of the extra strike.

### Classification basis

Creates another damage event rather than only increasing the original hit. Aetherial category is reviewed,
consistent with Arcing's extra strikes. The Book carrier is implemented; the upper 45% share remains open
for balance review.

### Implementation

Existing extra-strike arithmetic and melee backlash remain. The current damage handler accepts
player-attributed health damage while an Echo weapon is in the main hand, rather than explicitly limiting
the effect to a direct melee source. That existing source breadth is recorded for review; code is unchanged.
Current access is altar-only.

## Harvester

| Field                     | Specification                                                           |
| ------------------------- | ----------------------------------------------------------------------- |
| ID                        | aetherial:harvester                                                     |
| Category / carrier        | Aetherial, reviewed / Book                                       |
| Equipment / levels        | Hoes; I–III                                                             |
| Harvest area I / II / III | 3×3 / 5×5 / 9×9                                                         |
| Wear                      | None                                                                    |
| Backlash                  | None                                                                    |
| Design status             | Category reviewed; Book carrier implemented; tuning provisional; existing behavior retained |

### Effect and limits

Right-click a crop or its supporting soil to harvest every fully grown supported crop in the centered
square on that crop's layer. Unripe crops remain; breaking by hand remains ordinary. Sneaking disables
the area action. The hoe takes no durability.

Drops use the actual hoe, so Fortune applies. With Replanter, each crop pays its own planting item;
nearby crops are replanted first when seeds run short. Creative removal produces no drops. A ripe sweet
berry bush is taken whole, rather than picked, and remains gone without Replanter.

### Backlash

None. No new penalty is added for Aetherial classification; a future consequence must fit the harvest
mechanic and be agreed.

### Classification basis

Replaces up to 81 crop breaks with one input and removes their tool-wear cost. The no-wear 9×9 harvest is
a substantial farming workflow change. Aetherial category is reviewed; the Book carrier, area, and wear
remain visible tuning parameters.

### Implementation

Existing area ladder, no-wear rule, drops, and Replanter compatibility remain. Spawn protection, world-border,
and adventure rules are checked, but no independent break event is fired for each crop; protection mods
that only cancel that event may miss the extra crops. This existing gap is not changed.
Current access is altar-only.

## Longreach

| Field                                      | Specification                     |
| ------------------------------------------ | --------------------------------- |
| ID                                         | aetherial:longreach               |
| Category / carrier                         | Aetherial, reviewed / Book |
| Equipment / levels                         | Helmets; I–III                    |
| Added block-interaction range I / II / III | 1 / 2 / 3 blocks                  |
| Backlash                                   | None                              |

### Effect and limits

While worn, extend placement, breaking, and other block interactions by one block per level.
The ordinary 4.5-block range becomes 5.5 / 6.5 / 7.5 blocks. Removing the helmet removes the bonus.
This is block-interaction range, not increased melee attack reach.

### Classification basis

Changes where the player can build and work, rather than improving only one tool's speed.
Aetherial category is confirmed.

### Implementation

Existing range values and no-backlash behavior remain. The Book carrier is implemented; current access is
altar-only.

## Suspend

| Field                 | Specification                     |
| --------------------- | --------------------------------- |
| ID                    | aetherial:suspend                 |
| Category / carrier    | Aetherial, reviewed / Book |
| Equipment / levels    | Bows; I–II                        |
| Downward speed cap    | 0.125 blocks per tick             |
| Draw threshold I / II | 20 / 10 ticks                     |
| Level-II linger       | 1 second after active draw ends   |
| Backlash              | None                              |

### Effect and limits

Drawing the bow in midair caps downward speed; upward motion is unchanged. Level II starts at half draw,
lingers after release/cancellation/swapping away if Suspend was active, and gives 50% stronger horizontal
air acceleration while fully drawn. Ordinary bow-draw movement slowdown still applies; linger gives no air-control boost.

Fall distance keeps counting, so Suspend does not prevent fall damage. Landing ends the effect and linger.
Creative/spectator flying, gliding, riding, fluids, climbable blocks, and Levitation exclude it.
A bow in either hand works; crossbows do not.

### Classification basis

Adds a bow-controlled movement mechanic in midair. Aetherial category is confirmed.

### Implementation

Existing slow descent, level-II benefits, restrictions, and no-backlash behavior remain.

## Autoloader

| Field                        | Specification                                                           |
| ---------------------------- | ----------------------------------------------------------------------- |
| ID                           | aetherial:autoloader                                                    |
| Category / carrier           | Aetherial, reviewed / Book                                       |
| Equipment / levels           | Crossbows; I–II                                                         |
| Automatic extra loads I / II | 1 / 2 successive arrow loads                                            |
| Reload time I / II           | 150% / 125% of ordinary manual charge time                              |
| Location I / II              | Held crossbow / held or in player inventory                             |
| Backlash                     | None                                                                    |
| Design status                | Category reviewed; Book carrier implemented; tuning provisional; existing behavior retained |

### Effect and limits

After a fired shot, passively reload an arrow. Level I requires the crossbow to stay held and grants one
extra load. Level II grants up to two successive extra loads and continues while the crossbow is in player
inventory. The player still fires each loaded shot; this is not automatic firing.

Quick Charge affects the underlying manual charge time. Each load uses ordinary arrow-ammunition rules;
fireworks are not automatically selected. No available arrows means the load waits. Manually reloading
starts a fresh chain rather than extending the current automatic budget.

### Backlash

None. The slower reload, finite chain, and paid ammunition are existing limits, not backlash.

### Classification basis

Moves reloading into passive time and at II frees the player's hands while an inventory crossbow charges.
Aetherial category is reviewed for that change to combat preparation despite slower loading; the Book
carrier is implemented.
The finite one/two-load budget keeps it distinct from continuous automatic fire.

### Implementation

Existing chain limits, held/inventory rules, timing, and no-backlash behavior remain. Current access is
altar-only.

## Cinderline

| Field                   | Specification                                                                                     |
| ----------------------- | ------------------------------------------------------------------------------------------------- |
| ID                      | aetherial:cinderline                                                                              |
| Category / carrier      | Aetherial, reviewed / Book                                                                 |
| Equipment / levels      | Fishing rods; single level                                                                        |
| New fishing environment | Lava in any dimension                                                                             |
| Loot                    | Separate lava-fishing table; rare blaze rods and ancient debris                                   |
| Backlash                | None                                                                                              |
| Design status           | Category reviewed; Book carrier implemented; tuning provisional; existing behavior retained; loot weights provisional |

### Effect and limits

The casting rod gives its bobber lava-fishing capability. Swapping rods or hands after casting cannot
give that capability to an ordinary bobber. Bite timing remains ordinary; water fishing and its loot
table are unchanged. Coexists with Lure and Luck of the Sea.

Lava loot includes Nether quartz, gold nuggets, Nether wart, magma cream, and obsidian, with rare blaze
rods and ancient debris. Fishing luck increases rare-entry weight; the initial weights remain provisional.
With Double Hook, each lava bobber independently uses this table.

### Presentation

Lava bites use lava/flame particles and a lava pop. Catches spawn above the fluid surface before their
ordinary reel motion carries them toward the player, avoiding destruction inside lava.

### Backlash

None. Changing the fishing environment does not force an invented penalty.

### Classification basis

Unlocks a new gathering environment and a repeatable route to Nether resources, including ancient debris.
Aetherial category is reviewed for that progression effect. The Book carrier is implemented; loot rarity
remains provisional.

### Implementation

Existing environment support, cast-time capability, loot, effects, and no-backlash behavior remain.
Current access is altar-only. Selected artifact interactions are implemented.

## Vision

| Field                 | Specification                                                      |
| --------------------- | ------------------------------------------------------------------ |
| ID                    | aetherial:vision                                                   |
| Category / carrier    | Aetherial, reviewed / Book                                  |
| Equipment / levels    | Helmets; I–II                                                      |
| Underwater visibility | Environmental far plane extended by 35%, capped by render distance |
| Level-II dark vision  | Minimum lightmap night-vision blend of 0.4                         |
| Backlash              | Incoming hit from I: 1.5-second blackout                           |

### Effect and limits

Both levels improve underwater visibility without changing water color, near-plane behavior, or ambience.
Level II adds dark vision; stronger vanilla night-vision or conduit lighting remains in control.
These benefits are rendered directly rather than granted as potion effects.

### Backlash

- **Trigger:** incoming hit while wearing the helmet, from level I.
- **Consequence:** sight blacks out for **1.5 seconds (30 game ticks)**.
- **Chance / drain:** shared backlash chance; ordinary integrity drain.

### Classification basis

Changes underwater and dark-environment perception. Aetherial category is confirmed.
Incoming-hit blackout remains its documented backlash.

### Implementation

Existing sight benefits remain. The reviewed blackout lasts 1.5 seconds (30 ticks). Book transport and
the per-hit integrity drain remain as specified; final visual appearance needs a client check.

## Auto-Smelt

| Field              | Specification                             |
| ------------------ | ----------------------------------------- |
| ID                 | aetherial:auto_smelt                      |
| Category / carrier | Aetherial, reviewed / Book         |
| Equipment / levels | Supported mining tools; single level      |
| Effect             | Eligible ore drops arrive smelted         |
| Backlash           | Mining from I: failed cut and mining slip |

### Effect and limits

Convert drops from ore blocks using their furnace smelting recipes, without a furnace or fuel.
Preserve the resulting stack quantity, including applicable Fortune yields. Drops without a matching
smelting recipe remain unchanged. Smelting experience is added using ordinary fractional-XP handling.

Works on ore cuts made by Vein Mining as well as the original cut. Non-ore materials such as ordinary
cobblestone and sand are excluded.

### Backlash

- **Trigger:** mining with Auto-Smelt, from level I.
- **Consequence:** the original block survives and the cut fails. Ordinary mining slip applies, including
  lost progress, one second of hidden mining fatigue, the inventory sweep, and a non-breaking durability chip.
- **Chance / drain:** shared chance; ordinary integrity drain, separate from the chip.

### Classification basis

Moves ore processing into the harvesting action and bypasses its furnace/fuel step.
Aetherial category is confirmed. Existing mining backlash is retained.

### Implementation

Existing conversion, ore restriction, smelting experience, and backlash remain.

## Double Hook

| Field                          | Specification                     |
| ------------------------------ | --------------------------------- |
| ID                             | aetherial:double_hook             |
| Category / carrier             | Aetherial, reviewed / Book |
| Equipment / levels             | Fishing rods; I–III               |
| Two-bobber chance I / II / III | 10% / 20% / 30% per cast          |
| Backlash                       | None                              |

### Effect and limits

A qualifying cast launches two visible bobbers with independent bite windows and loot rolls.
Reel each bite separately. If both bite, each needs a click; if neither is biting, a reel click ends the cast.
Each catch follows its own fishing event, experience, spawning, and statistics path.

Water uses ordinary fishing loot. With Cinderline, each lava bobber uses that enchantment's lava table.
The chance is fixed when casting. The effect does not duplicate an already rolled catch.

### Classification basis

Adds another independently fishable bobber and changes fishing interaction and resource output.
Aetherial category is confirmed.

### Implementation

Existing cast chances, independent catches, compatibility, and no-backlash behavior remain.

## Recall

| Field                      | Specification                     |
| -------------------------- | --------------------------------- |
| ID                         | aetherial:recall                  |
| Category / carrier         | Aetherial, reviewed / Book |
| Equipment / levels         | Bows and crossbows; I–III         |
| Return chance I / II / III | 25% / 50% / 75%                   |
| Backlash                   | None                              |

### Effect and limits

A consumed arrow that misses can return to the shooter's inventory. A block impact or despawn counts as
a miss; each arrow rolls once, including when it later despawns after a block hit. An arrow that hit a living
target is excluded. A full inventory causes the return to drop at the shooter.

Only actually consumed ammunition can return. Infinity and free extra Multishot arrows do not create new ammunition.

### Classification basis

Changes ammunition recovery after a missed shot. Aetherial category is confirmed.

### Implementation

Existing return rates, miss conditions, duplication exclusions, and no-backlash behavior remain.
