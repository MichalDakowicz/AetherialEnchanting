# Standard enchantments

[Design reference](README.md) · [Roster](CATALOG.md) · [Aetherial power and utility](02-power-and-utility.md)

Ten beneficial Standard enchantments, strongest to weakest in the full roster. All categories are reviewed:
every enchantment outside Core powers and Power and utility is Standard. The seven curses are also
Standard and remain in the [roster's curse section](CATALOG.md#curses--severity-review-after-beneficial-powers).
All ten use Book carriers and currently enter through the altar route. Numeric tuning marked provisional
remains open; existing effects and fields remain directly editable.

| Order | Enchantment  | Category | Carrier | Equipment                     | Levels | Backlash |
| ----- | ------------ | -------- | ------- | ----------------------------- | ------ | -------- |
| 20    | Windbreaker  | Standard | Book    | Elytra and flight chestplates | I–III  | None     |
| 23    | Pullback     | Standard | Book    | Bows                          | I–III  | None     |
| 24    | Rocketeer    | Standard | Book    | Elytra and flight chestplates | I      | None     |
| 25    | Bubblestream | Standard | Book    | Bows and crossbows            | I      | None     |
| 27    | Replanter    | Standard | Book    | Hoes and axes                 | I      | None     |
| 29    | Wrangler     | Standard | Book    | Fishing rods                  | I–III  | None     |
| 31    | Landmark     | Standard | Book    | Bows and crossbows            | I      | None     |
| 32    | Highstep     | Standard | Book    | Boots                         | I      | None     |
| 33    | Climber      | Standard | Book    | Chestplates                   | I–II   | None     |
| 34    | Furrow       | Standard | Book    | Hoes                          | I–III  | None     |

Standard classification gives none of these an instability backlash. A different enchantment or a
Minecraft Aetherial-tier upgrade can still make the same item risky. Vanilla over-cap upgrades remain
outside this discussion. Book carrier does not settle enchanting-table or altar access.

## Windbreaker

| Field                              | Specification                                                  |
| ---------------------------------- | -------------------------------------------------------------- |
| ID                                 | aetherial:windbreaker                                          |
| Category / carrier                 | Standard, reviewed / Book                               |
| Equipment                          | Elytra and flight chestplates with usable Phantom Mantle wings |
| Levels                             | I–III                                                          |
| Flight speed increase I / II / III | 20% / 40% / 60%                                                |
| Backlash                           | None                                                           |

### Effect and limits

While worn with usable wings, increase glide and attached-firework flight speeds. Steering and drag retain
their ordinary behavior; glide and rocket thrust use the same scaled movement. Unbound or exhausted wings
gain nothing.

### Classification basis

Strong numerical speed increase within existing wing flight. It supplies neither wings nor a new flight
mode, so the confirmed category is Standard. Its 60% upper bonus remains visible for balance review.

### Implementation

Existing speed behavior and no-backlash rule remain. Current access is altar-only.

## Pullback

| Field                                   | Specification                                       |
| --------------------------------------- | --------------------------------------------------- |
| ID                                      | aetherial:pullback                                  |
| Category / carrier                      | Standard, reviewed / Book                    |
| Equipment / levels                      | Bows; I–III                                         |
| Additional draw time                    | Up to 20 ticks after the ordinary 20-tick full draw |
| Maximum launch-speed bonus I / II / III | 20% / 40% / 60%                                     |
| Maximum hit-damage bonus I / II / III   | 10% / 20% / 30%                                     |
| Backlash                                | None                                                |

### Effect and limits

Overdrawing for up to one additional second linearly increases arrow launch speed, while retaining the
existing damage-bonus curve. Holding beyond 40 total draw ticks gives no further bonus. Power and other
weapon damage contributions remain, together with the ordinary full-draw critical shot. Coexists with
Power and Punch.

### Presentation

Once ordinary full draw is reached, a small meter below the crosshair fills during overdraw. At maximum it
turns white and shows **READY**. Releasing the bow or ending use removes it.

### Classification basis

The user-confirmed Standard example: a stronger version of the existing shot, paid for by additional draw
time. A large numerical bonus does not alone make an enchantment Aetherial.

### Implementation

Existing overdraw, damage, meter, and no-backlash behavior remain. Current access is altar-only.

## Rocketeer

| Field                                | Specification                                          |
| ------------------------------------ | ------------------------------------------------------ |
| ID                                   | aetherial:rocketeer                                    |
| Category / carrier                   | Standard, reviewed / Book                       |
| Equipment / levels                   | Elytra and flight chestplates; single level            |
| Requirement                          | Usable wings and an available firework                 |
| Airborn-assisted launch / hover lift | Up to 2 blocks through ordinary movement and collision |
| Backlash                             | None                                                   |

### Effect and limits

A fresh jump press while gliding uses one firework from the player's inventory, including offhand.
Holding jump or changing another input cannot spend a second rocket.

With Airborn on the same usable flight item, two quick Space presses activate rocket takeoff. The first
press stays ordinary and uses no rocket; release Space and press again within seven game ticks. Two
physical jumps are not required. If still grounded, the second press starts the existing two-block
takeoff, then gliding and the reserved rocket at its apex. If already airborne from the first ordinary
jump, the second press starts gliding and fires one rocket immediately, without another jump impulse.
Further presses during an unfinished grounded takeoff do not restart it or spend another rocket.
During active Airborn hover, a fresh jump press instead uses one rocket for a vertical lift, then resumes
the same hover. It neither starts gliding nor refills the hover timer. A ceiling limits the reachable height.

Missing rockets or unusable wings prevent the assisted action. Fluids, riding, climbables, Levitation,
and creative flight also exclude it. A single grounded press remains ordinary. Burden still
reduces launch height; creative material consumption follows ordinary rules.

### Classification basis

The base enchantment is a shortcut for an existing rocket-powered glide, with the ordinary rocket cost.
Ground takeoff and hover lift are stronger interactions requiring Airborn on the same item.
Standard category is confirmed, including those Airborn interactions.

### Implementation

Takeoff counts two Space presses within seven game ticks, independent of physical jumps. The airborne
activation adds no second jump impulse; the first press keeps vanilla motion and no rocket cost.
Existing glide rocket use, hover lift, and no-backlash behavior remain. Airborn's revised backlash
continues to apply to its marked hover; a rocket lift does not reset that hover. Current access is altar-only.
See [Space-press implementation and checks](implementation-rocketeer.md).

## Bubblestream

| Field                 | Specification                                       |
| --------------------- | --------------------------------------------------- |
| ID                    | aetherial:bubblestream                              |
| Category / carrier    | Standard, reviewed / Book                    |
| Equipment / levels    | Bows and crossbows; single level                    |
| Underwater arrow drag | 0.99 per tick, replacing ordinary water drag of 0.6 |
| Backlash              | None                                                |

### Effect and limits

Arrows retain their normal air drag throughout underwater flight, including when fired underwater.
Existing underwater bubble particles trace them. Crossbow fireworks retain ordinary behavior.

### Classification basis

Removes one environmental penalty from an existing projectile. It does not add guidance, extra arrows,
teleportation, or a new attack action, so the confirmed category is Standard.

### Implementation

Existing arrow drag and no-backlash rule remain. Current access is altar-only.

## Replanter

| Field                             | Specification                                                |
| --------------------------------- | ------------------------------------------------------------ |
| ID                                | aetherial:replanter                                          |
| Category / carrier                | Standard, reviewed / Book                             |
| Equipment / levels                | Hoes and axes; single level                                  |
| Crop cost                         | One matching planting item per crop                          |
| Tree cost                         | One matching sapling or propagule per successful Timber fell |
| Player-only seedling break shield | 1 second (20 ticks), provisional                             |
| Backlash                          | None                                                         |

### Effect and limits

A hoe that breaks a fully grown supported crop replants it at its youngest age in the same place.
Take the planting item from that crop's drops first, then from player inventory. Without one, nothing
is planted. Unripe crops are not replanted. Sneaking allows the hoe to break a crop without replanting.

A replanted crop is briefly protected from the player who planted it, preventing a held attack from
immediately breaking it again. Other players, other blocks, and grown crops are unaffected. Supported
crops include wheat, carrots, potatoes, beetroots, Nether wart, cocoa, and sweet berries; the crop tag is
extendable. Cocoa returns on the same log face.

With Harvester, each harvested crop pays its own planting item. Nearby crops are replanted first when
inventory seeds run short.

An axe requires Timber: after a successful fell, plant one matching sapling at the lowest log, one tick
after cutting. Main inventory or offhand supplies it; later leaf drops do not pay this cost. Missing
saplings, unsuitable soil, or an occupied base consume nothing. Replanter alone on an axe does nothing.
The sapling receives the same brief player-only break shield.

### Classification basis

Repeats the ordinary planting step with its ordinary material cost. Area harvesting and whole-tree
felling belong to Harvester and Timber, so this support enchantment is confirmed as Standard.

### Implementation

Existing planting costs, supported crops, shielding, tree interaction, and no-backlash behavior remain.
Current access is altar-only.

## Wrangler

| Field                                           | Specification                    |
| ----------------------------------------------- | -------------------------------- |
| ID                                              | aetherial:wrangler               |
| Category / carrier                              | Standard, reviewed / Book |
| Equipment / levels                              | Fishing rods; I–III              |
| Mob/player reel impulse multiplier I / II / III | 2 / 3 / 4                        |
| Backlash                                        | None                             |

### Effect and limits

Reeling in a hooked mob or player multiplies the ordinary one-time pull impulse. Hooked item entities
keep their ordinary pull. Strength is copied from the casting rod onto its bobber; swapping rods during
the cast does not change it. Coexists with Cinderline, Lure, and Luck of the Sea.

### Classification basis

Strengthens the fishing rod's existing entity pull. It adds no sustained tether or control mechanic,
so the confirmed category is Standard.

### Implementation

Existing multipliers, cast-time strength, and no-backlash behavior remain. Current access is altar-only.

## Landmark

| Field              | Specification                                     |
| ------------------ | ------------------------------------------------- |
| ID                 | aetherial:landmark                                |
| Category / carrier | Standard, reviewed / Book                  |
| Equipment / levels | Bows and crossbows; single level                  |
| Effect             | Shooter-only flight path and first-impact preview |
| Backlash           | None                                              |

### Effect and limits

While a bow is drawn far enough to fire, or a crossbow is charging or charged, show a dashed path and a
small dashed box at the first predicted block or entity hit. Entity-hit paths and markers are red; other
paths and markers are white. The preview follows aiming, draw strength, and Pullback overdraw.

Preview each Multishot arrow with its ordinary spread. A Pearlshot bow shows its pearl alone; a Pearlshot
crossbow shows its arrows and pearl. Underwater prediction follows ordinary water drag or Bubblestream
air drag as appropriate. Fireworks are not previewed.

Only the shooter sees the preview. It hides with the HUD and open screens, and disappears when firing
or ending weapon use. It places no marker on the actual impact afterward. A projectile whose path finds
no impact within loaded client chunks and the prediction budget shows no path or marker.

Random shot spread, Aim Assist homing, and Ricochet bounces are excluded from the prediction.
There is no fixed distance cap on otherwise valid paths.

### Presentation

First-person lines start at the drawn weapon and ease into the true path; third-person lines start at
the launch point. Dash spacing and hand offsets remain provisional. Existing dashed impact-box styling
is retained.

### Classification basis

Adds aiming information while leaving the projectile and its inputs unchanged. Standard category is
confirmed; the benefit is predictability rather than guidance or a changed shot mechanic.

### Implementation

Existing preview, compatibility, exclusions, and no-backlash behavior remain. Current access is altar-only.

## Highstep

| Field              | Specification                                       |
| ------------------ | --------------------------------------------------- |
| ID                 | aetherial:highstep                                  |
| Category / carrier | Standard, reviewed / Book                    |
| Equipment / levels | Boots; single level                                 |
| Step-height bonus  | +0.6 blocks; 1.2 blocks total from the ordinary 0.6 |
| Backlash           | None                                                |

### Effect and limits

While worn, step over a full-block rise without jumping, including when starting on a lower dirt-path
surface. Removing the boots removes the bonus.

### Classification basis

A bounded increase to an existing movement attribute. It adds no flight, hover, or climbing surface,
so the confirmed category is Standard.

### Implementation

Existing attribute effect and no-backlash rule remain. Current access is altar-only.

## Climber

| Field                         | Specification                                  |
| ----------------------------- | ---------------------------------------------- |
| ID                            | aetherial:climber                              |
| Category / carrier            | Standard, reviewed / Book               |
| Equipment / levels            | Chestplates; I–II                              |
| Climb-speed multiplier I / II | 1.5 / 2                                        |
| Look threshold                | At least 30 degrees above or below the horizon |
| Backlash                      | None                                           |

### Effect and limits

On an existing ladder, vine, or scaffolding, looking above the threshold climbs automatically and looking
below it descends automatically, without movement keys. Regular, weeping, twisting, and cave vines are
supported. Within 30 degrees of the horizon, vertical movement remains ordinary and gets no speed bonus.

Horizontal travel is unchanged. Sneaking still prevents downward sliding on ladders and vines;
scaffolding keeps its ordinary sneak descent. Removing the chestplate removes the bonus.

### Classification basis

Speeds and simplifies travel on an existing climbable surface. It does not permit climbing arbitrary
walls, so the confirmed category is Standard.

### Implementation

Existing look-controlled movement, supported surfaces, speeds, and no-backlash behavior remain.
Current access is altar-only.

## Furrow

| Field                    | Specification                                    |
| ------------------------ | ------------------------------------------------ |
| ID                       | aetherial:furrow                                 |
| Category / carrier       | Standard, reviewed / Book                 |
| Equipment / levels       | Hoes; I–III                                      |
| Tilled area I / II / III | 2×2 / 3×3 / 4×4                                  |
| Wear                     | One durability use per successfully tilled block |
| Backlash                 | None                                             |

### Effect and limits

Till a flat square on the clicked block's layer. The 3×3 is centered; even squares lean toward the half
of the clicked block under the crosshair. A 2×2 contains the clicked block and the three toward that corner;
a 4×4 places it among the middle four.

Each block uses the hoe's ordinary till action, retaining soil rules, the air-above requirement, and
placement protection. Refused blocks cost no durability. A nearly worn-out hoe tills nearest blocks first
until it breaks. Sneaking tills only one block.

### Classification basis

A small area shortcut that preserves ordinary preparation, restrictions, and per-block wear. Standard
category is confirmed. Furrow remains Standard despite its area action; Vein Mining and Timber remain
Aetherial in the agreed list. Furrow prepares adjacent soil; those powers gather connected resources.

### Implementation

Existing area sizes, geometry, till checks, per-block wear, and no-backlash behavior remain.
Current access is altar-only.

## Deferred work

Categories and Book carriers are implemented. Remaining balance edits and curse severity retain their
separate review. Standard enchantments and curses have no artifact gates or instability backlash.
