# Core powers

[Design reference](README.md) · [Roster](CATALOG.md) · [Next: power and utility](02-power-and-utility.md)

**Design status: reviewed, 2026-10-01.** The six powers use the reviewed effects and carriers.
Remaining artifact and acquisition tuning is identified separately below.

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
The separate Rune Inscriber applies its rune carrier to a chestplate.
Prepared Rune application now starts a 12-second world ceremony at the Inscriber: the menu closes, the
carrier orbits the raised item, its selected power infuses the result, and the item settles for collection.
The same staged presentation applies to Stasis, Aim Assist, Soulbound and Renewal.

### Inventory presentation

Chestplates carrying Phantom Mantle automatically receive a combined inventory icon generated from the
chestplate's inventory texture with an elytra layer **underneath**. The visible wing layer makes the
enchantment easier to identify without replacing the chestplate's own appearance.
The wing underlay omits its first visible horizontal pixel row and sits one native 16x16 pixel lower.
Both healthy and exhausted wings use this alignment; the chestplate remains in its normal position.

### Implementation

The existing bond and wing-wear mechanics remain. Rune transport and the layered inventory icon are
implemented. The final client appearance still requires a visual check.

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
cannot fund a save and does not lose a partial save cost. During cooldown, a hit has at most one Stasis
backlash opportunity, with no extra rolls from helmet, leggings, or boots.

When the cooldown is ready and the save is funded, **Stasis's own backlash never blocks the save**.

### Backlash

- **Trigger:** an incoming hit while Stasis is on cooldown.
- **Safety condition:** the increased hit must remain nonfatal.
- **Consequence:** multiply that hit by **1.5**, at most once.
- **Chance / drain:** shared backlash chance; ordinary integrity drain.
- **Exclusion:** no Stasis backlash while its cooldown is ready.

The safety check uses damage after normal armor and enchantment mitigation and counts absorption hearts
with health. If multiplying by 1.5 could be fatal, Stasis skips the roll and its integrity drain. A
surviving hit cannot become fatal from Stasis's own backlash.

### Implementation

Stasis supports chestplates and elytra only. The chest item alone owns the cooldown, fatal save, and
cooldown-only backlash. A ready funded save always takes precedence; the save cost and durations remain as
specified above.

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

The implementation chooses one uniformly distributed yaw offset in **-30 to +30 degrees** and one pitch
offset in **-15 to +15 degrees** per volley. Each arrow keeps its own starting Multishot spread and speed
under the shared offset. The arrows consume ordinary ammunition.

### Implementation

Guidance now requires a clear line to the target and does not route around obstacles. Backlash sends
normal arrows off course without a target lock. Aim Assist travels on a rune; visual aim cues still need
an interactive client check.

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

- **10% of maximum integrity remaining:** floor the whole-point result, with one point minimum for a
  positive pool.
- **About 75% of maximum durability already worn**, leaving about 25% durability. Round to the nearest
  durability point and never repair an item that was already more worn.
- No durability wear for items without a durability bar.
- No item break or deletion as a result of the wear.

### Implementation

Death rescue retains the item regardless of backlash. The returned integrity and wear use the values above;
rune carriers remain inert cargo during death rescue and backlash.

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

The first eligible redirect now rolls once. Failure leaves the original impact and ends the chain without
spawning a successor. The existing redirect count/range and Book carrier remain.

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

Existing repair mechanics and lack of backlash remain. Renewal travels on a rune. Repair cadence,
per-level yield, and essence cost above describe existing provisional tuning.

## Acquisition and application

The five Rune powers use the separate Rune Inscriber; Ricochet remains Book-carried. The
[artifact reference](04-artifacts.md) proposes sources and preparation requirements for these powers,
with remaining tuning recorded there. Runes do not enter ordinary enchanting-table or random-book
generation. Minecraft Aetherial-tier upgrades are outside these six designs.
