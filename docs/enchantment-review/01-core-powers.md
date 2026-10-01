# Core powers

[Design reference](README.md) · [Roster](CATALOG.md) · [Next: power and utility](02-power-and-utility.md)

**Design status: reviewed, 2026-10-01.** This section records the edited designs.
Changes to carriers, effects, backlash, item support, and icons remain unimplemented.

| Enchantment    | Category  | Carrier | Items                                          | Levels | Backlash                                                                           |
| -------------- | --------- | ------- | ---------------------------------------------- | ------ | ---------------------------------------------------------------------------------- |
| Phantom Mantle | Aetherial | Rune    | Chestplates                                    | I      | None                                                                               |
| Stasis         | Aetherial | Rune    | Chestplates, elytra                            | I–III  | During cooldown only: a nonfatal hit can become x1.5, once, without becoming fatal |
| Aim Assist     | Aetherial | Rune    | Bows, crossbows                                | I–III  | Normal arrows fire in a random direction relative to the player's view             |
| Soulbound      | Aetherial | Rune    | Supported Vanishing-enchantable items          | I      | Item kept with 10% integrity and about 75% durability wear                         |
| Ricochet       | Aetherial | Book    | Bows, crossbows                                | I–III  | First eligible redirect can fail, ending that shot's chain                         |
| Renewal        | Aetherial | Rune    | Durability-enchantable items; held/worn repair | I–III  | None                                                                               |

## Phantom Mantle

| Field                | Specification                                  |
| -------------------- | ---------------------------------------------- |
| ID                   | aetherial:phantom_mantle                       |
| Category / carrier   | Aetherial / Rune                               |
| Equipment / levels   | Chestplates; single level                      |
| Material requirement | One physical elytra for the original wing bond |
| Backlash             | None                                           |

### Effect

Bind physical elytra wings into the chestplate without losing its armor. The wings preserve the elytra's
existing wear in a separate glider durability pool. Exhausted wings stop gliding while the armor remains.
The chestplate's Unbreaking and Mending govern both durability pools; phantom membranes repair the wings.

The transported bond retains wing wear. Applying an already completed bond does not require another elytra.
Rune application details are specified with the separate application block later.

### Inventory presentation

Chestplates carrying Phantom Mantle automatically receive a combined inventory icon. Generate it from the
chestplate's inventory texture with an elytra layer **underneath**. The visible wing layer makes the
enchantment easier to identify without replacing the chestplate's own appearance.

### Implementation

The existing bond and wing-wear mechanics remain. Current transport uses an enchanted book;
rune transport and the generated layered icon are outstanding.

## Stasis

| Field                 | Specification                      |
| --------------------- | ---------------------------------- |
| ID                    | aetherial:stasis                   |
| Category / carrier    | Aetherial / Rune                   |
| Equipment / levels    | Chestplates and elytra only; I–III |
| Successful save       | Nullify an otherwise fatal hit     |
| Save cost             | 8 integrity                        |
| Cooldown I / II / III | 60 / 45 / 30 seconds               |

### Effect and limits

The equipped chest item supplies one active Stasis cooldown and one integrity pool. Insufficient integrity
cannot fund a save. There is one Stasis backlash opportunity per player per incoming hit, with no extra
multipliers from helmet, leggings, or boots.

When the cooldown is ready and the save is funded, **Stasis's own backlash never blocks the save**.

### Backlash

- **Trigger:** an incoming hit while Stasis is on cooldown.
- **Safety condition:** the increased hit must remain nonfatal.
- **Consequence:** multiply that hit by **1.5**, at most once.
- **Chance / drain:** shared backlash chance; ordinary integrity drain.
- **Exclusion:** no Stasis backlash while its cooldown is ready.

The safety requirement applies to damage that would reach the player after normal mitigation. The exact
method for handling an unsafe x1.5 result—skipping the roll or limiting the increase—remains unspecified.
The design requires that this backlash cannot turn a surviving hit into death.

### Implementation

Current Stasis supports the whole armor set, rolls on incoming hits even while ready, doubles damage per
firing piece, and can deny a save. Those rules must be replaced by the single chest-item design above.
Successful save cost and cooldown durations remain unchanged.

## Aim Assist

| Field                             | Specification                        |
| --------------------------------- | ------------------------------------ |
| ID                                | aetherial:aim_assist                 |
| Category / carrier                | Aetherial / Rune                     |
| Equipment / levels                | Bows and crossbows; I–III            |
| Lock range                        | 32 blocks + 4 blocks per Power level |
| Lock cone I / II / III            | 4 / 8 / 12 degrees                   |
| Clear-flight turning I / II / III | Up to 2 / 4 / 6 degrees per tick     |
| Unguided finish                   | Final 6 blocks                       |

### Effect and limits

Choose an initially visible living target near the crosshair, including players. Guided arrows turn toward
that target in clear flight while preserving speed before ordinary drag and gravity.

**No obstacle routing.** Arrows do not search for openings, make detours, or receive special corner turns.
Blocks use ordinary collision behavior. No target switching, added damage, or firework homing.
Guidance ends for the final six blocks and does not resume if the target moves farther away.

### Backlash

- **Trigger:** one roll per arrow shot or crossbow volley, from level I.
- **Consequence:** normal arrows fire off their standard trajectory, in a random direction relative to
  the player's view, without target guidance.
- **Cost:** ordinary integrity drain; no extra ammunition consumed.
- **Shot behavior:** arrows still fire rather than being cancelled.

The angular range/distribution and whether Multishot arrows share a deviation or deviate independently
remain unset. These parameters must be specified before implementation.

### Implementation

Current code includes obstacle pathfinding and a backlash that only removes the lock. Pathfinding must be
removed, and the loss-of-lock-only consequence replaced by the off-course shot. Rune transport is outstanding.

## Soulbound

| Field              | Specification                                                |
| ------------------ | ------------------------------------------------------------ |
| ID                 | aetherial:soulbound                                          |
| Category / carrier | Aetherial / Rune                                             |
| Equipment / levels | Supported Vanishing-enchantable items; single level          |
| Effect             | Keep the carried item through death and return it on respawn |
| Backlash trigger   | Death, independently per carried Soulbound stack             |

### Effect and limits

The item survives regardless of whether its backlash fires. With keepInventory enabled, no rescue or
backlash roll is required. The normal rescue remains per item.

### Backlash

Return the kept item with:

- **10% of maximum integrity remaining.**
- **About 75% of maximum durability already worn**, leaving about 25% durability.
- No durability wear for items without a durability bar.
- No item break or deletion as a result of the wear.

Whole-point rounding for the 10% integrity target remains unspecified.

### Implementation

Current backlash empties integrity and sets about 90% durability wear. Those values change to the targets
above. Death rescue otherwise remains; rune transport is outstanding.

## Ricochet

| Field                  | Specification                                  |
| ---------------------- | ---------------------------------------------- |
| ID                     | aetherial:ricochet                             |
| Category / carrier     | Aetherial / Book                               |
| Equipment / levels     | Bows and crossbows; I–III                      |
| Redirects I / II / III | 1 / 2 / 3                                      |
| Target search          | Nearest visible living target within 12 blocks |

### Effect and limits

On block or living-target impact, redirect the arrow toward an eligible nearby target. Successor arrows
keep the original shot's base damage and impact speed. The chain carries the original ammunition without
duplicating pickups. An impact without an available target behaves normally.

### Backlash

- **Trigger:** one roll at the first eligible redirect of a shot, from level I.
- **Consequence:** ordinary impact behavior occurs and that shot's redirect chain ends.
- **Chance / drain:** shared backlash chance; ordinary integrity drain.
- **Limits:** do not cancel the original shot, create a successor on failure, or duplicate ammunition.

### Implementation

Current Ricochet has no backlash. Add the first-redirect failure described here.
Book transport and the existing redirect count/range remain.

## Renewal

| Field               | Specification                                                                        |
| ------------------- | ------------------------------------------------------------------------------------ |
| ID                  | aetherial:renewal                                                                    |
| Category / carrier  | Aetherial / Rune                                                                     |
| Equipment           | Durability-enchantable items; repair works only while held or worn                   |
| Levels              | I–III                                                                                |
| Repair I / II / III | Up to 1 / 2 / 3 integrity points every 5 seconds                                     |
| Essence cost        | Current provisional rate: 1 essence per integrity point restored                     |
| Backlash            | None                                                                                 |
| Design status       | Core placement and Rune carrier reviewed; existing repair tuning remains provisional |

### Effect and limits

Restore equipped items' integrity from the player's stored essence without visiting an altar.
Repair requires an existing damaged integrity pool. It does not create a pool, repair item durability,
or repair items sitting unequipped in inventory.

Each tick restores only what the item is missing and the player can pay for. A full pool costs nothing;
insufficient essence gives no free or partly paid integrity point. Several equipped items each spend from
the actual remaining essence balance.

### Core role

Renewal maintains the integrity needed by dangerous powers while exploring and fighting. It belongs in
the core Rune group alongside mechanics that change survival and equipment use. Grounding prevents
backlash; Renewal repairs its cost. Both can be used together.

### Backlash

None. Restoring integrity does not itself introduce instability.

### Implementation

Current repair mechanics and lack of backlash remain. Current transport uses a book; Rune transport is
outstanding. Repair cadence, per-level yield, and essence cost above describe existing provisional tuning.

## Deferred acquisition

The [artifact reference](04-artifacts.md) proposes sources and preparation requirements for these six powers.
Those requirements remain draft. Specific acquisition/application routes and the separate Rune block remain
open. Minecraft Aetherial-tier upgrades are outside these six designs.
