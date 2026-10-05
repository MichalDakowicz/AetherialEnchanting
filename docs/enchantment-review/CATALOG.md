# Enchantment roster

[Design reference](README.md) · [Core powers](01-core-powers.md) · [Power and utility](02-power-and-utility.md) · [Standard enchantments](03-standard-enchantments.md) · [Artifacts](04-artifacts.md)

All **59 registered mod enchantments**: 52 beneficial powers and seven curses. Future ideas have an intake
list below. **Minecraft enchantments above their cap are Aetherial-tier vanilla enchantments and are excluded.**

All current categories are reviewed. Core powers, Power and utility, and the approved additions contain the Aetherial list;
every other enchantment, including the seven curses, is Standard. Draft or pending labels apply only to
unresolved tuning, severity, or other named parameters. Detailed section specs take precedence.
Five core powers use Runes; the other 54 entries use Books. All 59 currently use the altar access
route, with Rune application at the separate Rune Inscriber. None enters ordinary table or random-book
generation. See [implementation choices](IMPLEMENTATION.md).

## Powers — strongest to weakest

Each enchantment appears once, with level-specific behavior inside its section. Ranking reflects the
strongest available mechanic and is a design ordering rather than a measured numerical score.

| Order | Enchantment    | Documented effect                                                                                               | Category / carrier | Backlash                                                                                              | Design status                                                                                     |
| ----- | -------------- | --------------------------------------------------------------------------------------------------------------- | ------------------ | ----------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------- |
| 01    | Phantom Mantle | Chestplate armor plus bound elytra wings; separate wing wear; generated elytra-under-chestplate inventory icon. | Aetherial / Rune   | None.                                                                                                 | [Core](01-core-powers.md); reviewed                                                               |
| 02    | Stasis         | Chestplates/elytra only; fatal save for 8 integrity; 60 / 45 / 30s cooldown.                                    | Aetherial / Rune   | Cooldown only: x1.5 once, with a nonfatal-result requirement; never blocks a ready save.              | [Core](01-core-powers.md); reviewed                                                               |
| 03    | Aim Assist     | Clear-flight guidance; no obstacle routing; final 6 blocks unguided.                                            | Aetherial / Rune   | Random off-course arrow direction relative to player view; normal ammo consumption.                   | [Core](01-core-powers.md); reviewed                                                               |
| 04    | Soulbound      | Carried item survives death and returns on respawn.                                                             | Aetherial / Rune   | Item kept with 10% maximum integrity and about 75% durability wear.                                   | [Core](01-core-powers.md); reviewed                                                               |
| 05    | Ricochet       | 1 / 2 / 3 seeking redirects within 12 blocks; original base damage/speed.                                       | Aetherial / Book   | First eligible redirect can fail; ordinary impact, chain ends.                                        | [Core](01-core-powers.md); reviewed                                                               |
| 06    | Renewal        | Held/worn items regain integrity from essence; current tuning up to 1 / 2 / 3 points every 5s.                  | Aetherial / Rune   | None.                                                                                                 | [Core](01-core-powers.md); category/carrier reviewed                                              |
| 07    | Grounding      | I–III reduce other backlash odds; IV cancels while funded under default config; dry pool keeps 5% risk.         | Aetherial / Book   | None of its own.                                                                                      | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 08    | Vein Mining    | Connected same-ore blocks; 8 / 16 / 32 extra cuts, normal wear/loot.                                            | Aetherial / Book   | From I; original cut fails, vein survives, mining slip.                                               | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 09    | Timber         | I–V have 20% / 40% / 60% / 80% / 100% qualifying-tree fell chance; normal wear per log.                         | Aetherial / Book   | V only: original cut fails, tree survives, mining slip.                                               | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 10    | Siphon         | Melee healing for 15% / 30% / 45% of dealt damage.                                                              | Aetherial / Book   | From I; swing fails, wielder takes 2 damage per level.                                                | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 11    | Arcing         | 35% melee damage to up to 1 / 2 / 3 nearby mobs.                                                                | Aetherial / Book   | From I; swing fails, wielder takes 2 damage per level.                                                | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 12    | Pilfer         | Repeatable 5% / 10% / 15% kill-table loot on damaging hits; III adds sweep rolls.                               | Aetherial / Book   | None. Bosses excluded; no per-mob cooldown/limit.                                                     | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 13    | Airborn        | I removes airborne mining penalty; II–IV give 2 / 4 / 6s hover and 5s recharge.                                 | Aetherial / Book   | Ready hover always starts; backlash gives early or user-ended drop without flight restart; none at I. | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 14    | Pearlshot      | Weapon-speed ender pearls; crossbow can fire pearl alongside arrows.                                            | Aetherial / Book   | None. Pearl consumed unless infinite materials.                                                       | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 15    | Echo           | Extra strike for 15% / 30% / 45% of dealt melee damage.                                                         | Aetherial / Book   | From I; swing fails, wielder takes 2 damage per level.                                                | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 16    | Harvester      | One hoe click harvests 3x3 / 5x5 / 9x9 ripe crops with no wear.                                                 | Aetherial / Book   | None.                                                                                                 | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 17    | Longreach      | Helmet adds 1 / 2 / 3 blocks to all block interactions.                                                         | Aetherial / Book   | None.                                                                                                 | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 18    | Suspend        | Bow-draw slow descent; II earlier trigger, 1s linger, stronger air control.                                     | Aetherial / Book   | None. Fall damage still counts.                                                                       | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 19    | Autoloader     | Passive arrow reload chains; II continues in inventory.                                                         | Aetherial / Book   | None. Reload is slower than manual; ammo is spent.                                                    | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 20    | Windbreaker    | Usable wing glide/rocket speed +20% / 40% / 60%.                                                                | Standard / Book    | None.                                                                                                 | [Standard](03-standard-enchantments.md); category/carrier implemented; tuning provisional                  |
| 21    | Cinderline     | Adds lava fishing, including rare ancient debris.                                                               | Aetherial / Book   | None. Loot weights remain tuning.                                                                     | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 22    | Vision         | Underwater far-plane extension; II adds dark vision.                                                            | Aetherial / Book   | From I, incoming hit blacks out sight for 1.5s.                                                       | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 23    | Pullback       | Extra second of bow draw: up to +60% speed, +30% damage.                                                        | Standard / Book    | None.                                                                                                 | [Standard](03-standard-enchantments.md); category/carrier implemented; tuning provisional                  |
| 24    | Rocketeer      | Jump boosts a glide; Airborn enables two-press takeoff and hover lift.                                         | Standard / Book    | None. Needs usable wings and rockets.                                                                 | [Standard](03-standard-enchantments.md); category/carrier implemented; tuning provisional                  |
| 25    | Bubblestream   | Arrows retain air drag underwater.                                                                              | Standard / Book    | None. Fireworks unchanged.                                                                            | [Standard](03-standard-enchantments.md); category/carrier implemented; tuning provisional                  |
| 26    | Auto-Smelt     | Eligible ore drops arrive smelted.                                                                              | Aetherial / Book   | From I, cut fails with mining slip.                                                                   | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 27    | Replanter      | Spends a seed after ripe-crop harvest; Timber axe spends a sapling after felling.                               | Standard / Book    | None.                                                                                                 | [Standard](03-standard-enchantments.md); category/carrier implemented; tuning provisional                  |
| 28    | Double Hook    | 10% / 20% / 30% chance for two independently fished bobbers.                                                    | Aetherial / Book   | None.                                                                                                 | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 29    | Wrangler       | Hooked mob/player reel impulse x2 / x3 / x4.                                                                    | Standard / Book    | None.                                                                                                 | [Standard](03-standard-enchantments.md); category/carrier implemented; tuning provisional                  |
| 30    | Recall         | 25% / 50% / 75% missed consumed arrows return; no ammo duplication.                                             | Aetherial / Book   | None.                                                                                                 | [Power/utility](02-power-and-utility.md); category reviewed; remaining parameters marked in entry |
| 31    | Landmark       | Shooter-only path and first-impact preview for arrows/pearls.                                                   | Standard / Book    | None. Does not change projectile behavior.                                                            | [Standard](03-standard-enchantments.md); category/carrier implemented; tuning provisional                  |
| 32    | Highstep       | Boots add 0.6 step height for 1.2 total, enough for full blocks.                                                | Standard / Book    | None.                                                                                                 | [Standard](03-standard-enchantments.md); category/carrier implemented; tuning provisional                  |
| 33    | Climber        | Looking up/down auto-climbs ladders/vines/scaffolding at x1.5 / x2.                                             | Standard / Book    | None. Requires an existing climbable.                                                                 | [Standard](03-standard-enchantments.md); category/carrier implemented; tuning provisional                  |
| 34    | Furrow         | Hoe tills 2x2 / 3x3 / 4x4; one wear per tilled block.                                                           | Standard / Book    | None.                                                                                                 | [Standard](03-standard-enchantments.md); category/carrier implemented; tuning provisional                  |

## Classification considerations

- Whole-tree Timber and no-wear 9x9 Harvester substantially change resource-gathering workflows.
- Cinderline introduces lava-fishing loot, including ancient debris; its economic impact matters alongside combat strength.
- Echo creates an extra strike rather than changing a single damage value; its Aetherial category is reviewed in Power and utility.
- Autoloader's passive inventory charging changes combat preparation; its reviewed Aetherial category retains no backlash.
- Grounding's IV behavior changes the instability rule; Airborn's hover changes movement. Lower-level benefits
  remain described within those enchantments instead of receiving duplicate roster classifications.
- Windbreaker and Pullback can provide strong numerical bonuses while retaining the underlying action.
- Rocketeer's Airborn combination adds ground takeoff and hover lift; Rocketeer remains confirmed Standard.
- Furrow's small tilled patch retains per-block wear, unlike no-wear Harvester. Furrow is confirmed Standard; Vein Mining and Timber remain Aetherial.
- Vision and Auto-Smelt are Aetherial; Vision's reviewed blackout is 1.5 seconds, while Auto-Smelt keeps its mining backlash.
- Safe Aetherial enchantments keep no backlash unless a tailored consequence is agreed; category alone does not force one.
- Airborn always starts an eligible, ready hover. Backlash shortens it or drops the player on user end without automatically restarting flight; Suspend remains safe.
- Pearlshot joins the Aetherial Book power/utility group with its existing pearl-launching behavior and no backlash.
- Pilfer's repeatable kill-table rolls do not produce actual-death-only artifact rewards.

## Curses — severity review after beneficial powers

All seven are single-level, altar-only, book-carried, and have **no instability backlash** today.
Their normal curse effects are continuous or conditional drawbacks, not failed enchantment rolls.
Standard category and Book carrier are implemented for all seven. Order below is a proposed severity order;
remaining tuning is separate. Their ordinary curse drawbacks do not become instability backlash.

| Order | Curse          | Current drawback                                                                         | Category / carrier | Backlash | Design status                              |
| ----- | -------------- | ---------------------------------------------------------------------------------------- | ------------------ | -------- | ------------------------------------------ |
| C01   | Fragility      | All durability repair blocked, including Mending and bound-wing repair.                  | Standard / Book    | None.    | Category reviewed; severity/tuning pending |
| C02   | Burden         | Held cursed gear ramps to -60% speed and -50% jump height over 30s.                      | Standard / Book    | None.    | Category reviewed; severity/tuning pending |
| C03   | Slippery Hands | After health loss, each cursed hand has 25% chance to drop its stack.                    | Standard / Book    | None.    | Category reviewed; severity/tuning pending |
| C04   | Volatility     | Actual durability break creates power-1 entity-damaging explosion; no block damage/fire. | Standard / Book    | None.    | Category reviewed; severity/tuning pending |
| C05   | Dusk           | Equipped gear repairs 1/s by day, wears 1/s by night; only normal-clock dimensions.      | Standard / Book    | None.    | Category reviewed; severity/tuning pending |
| C06   | The Risen      | 10% eligible kills return specified mobs once, without copied gear.                      | Standard / Book    | None.    | Category reviewed; severity/tuning pending |
| C07   | Overreach      | 10% successful cuts mine one block behind the clicked face, with normal drops/wear.      | Standard / Book    | None.    | Category reviewed; severity/tuning pending |

## Approved additions — 2026-10-04

All eighteen use altar-only Books. Standard additions have no backlash; Aetherial backlash follows the explicit row. Detailed values, exclusions and verification live in [Cellar additions](05-new-enchantments.md).

| Enchantment | Equipment / levels | Category / carrier | Effect and limits |
| --- | --- | --- | --- |
| Frostbite | Sword, axe / I–III | Aetherial / Book | Gradual icy-blue mob tint; next hit kills frozen non-boss and emits physical shards; excludes fire powers; no backlash |
| Lightning Strike | Sword, axe / I | Aetherial / Book | Native lightning under thunder/open sky; own caster takes 75% less damage without ignition; five-second cooldown |
| Shepherd | Shears / I–III | Aetherial / Book | Extra wool/group shearing; backlash deals four knockback-free bleed pulses 2.5 seconds apart |
| Emberwalk | Boots / I | Standard / Book | Safe floor-fire contact, campfire/magma immunity; wall fire, existing burns and lava hurt |
| Tamed Flame | Flint and steel / I | Standard / Book | Damaging fire burns fuel without creating new fire blocks |
| Powderstep | Boots / I | Standard / Book | Leather-style powder-snow walking, with native crouch descent |
| Lightfoot | Boots / I | Standard / Book | Plates and tripwire ignore wearer; sculk sensors ignore walking and landing |
| Stonecrusher | Pickaxe / I–III | Standard / Book | Correct-tool mining of hardness 20+ blocks at 2/3/4 times current speed |
| Insight | Sword, axe / I–III | Standard / Book | Charged primary kills yield 25/50/75 percent more experience and matching essence |
| Stable Footing | Boots / I–III | Standard / Book | Adds 25/50/75 percent knockback resistance, stacking up to native cap |
| Silent Step | Boots / I | Standard / Book | Halves sculk and Warden vibration listening range |
| Curator | Brush / I–III | Standard / Book | 8/6/5-tick strokes and one 25/50/75 percent same-table rare reroll |
| Clearstrike | Sword, axe / I | Standard / Book | Primary targeting through non-solid foliage at normal reach |
| Quickstripper | Axe / I | Standard / Book | Three-second hold strips 16 connected same-wood logs with one wear each |
| Stagger | Sword, axe / I–III | Standard / Book | 15/25/35 percent primary-hit proc; movement and melee/ranged clocks slowed 25/40/55 percent for three seconds |
| Sifting | Shovel / I–III | Standard / Book | 15/30/45 percent one-item bonus from tiered pools; preserves ordinary dirt/sand/gravel loot |
| Prospector | Pickaxe / I–III | Aetherial / Book | 2/4/6 percent colored ore reveal with chime; eight-block range, three-second reveal, ten-second cooldown; backlash adds fake ore |
| Magnet | Leggings / I–III | Standard / Book | Faster direct pull of items and both orb types within 8/12/16 blocks; native collision and saved toggle |

## New-enchantment intake — preserve ideas, do not invent effects

These open Cellar ideas are not registered enchantments. Their names and stated item support are retained
for later additions. Most names do not define an effect; they cannot honestly be ranked or given backlash yet.
When reached, read that entry's full brief, prepare a small behavior list, and ask only about that group.
Known descriptions here repeat the user's words, not proposed implementations.

| Cellar ID  | Idea / item                   | Behavior available from the listing                               | Review state |
| ---------- | ----------------------------- | ----------------------------------------------------------------- | ------------ |
| `40693bff` | Upheaval / mace               | Effect not defined by the name alone.                             | Intake       |
| `e46d48ed` | Undertow / trident            | Effect not defined by the name alone.                             | Intake       |
| `0a356796` | Breakthrough / trident        | Effect not defined by the name alone.                             | Intake       |
| `4cc8c8fb` | Rebound / shield              | Effect not defined by the name alone.                             | Intake       |
| `0097e56b` | Shatter Fall / boots          | Effect not defined by the name alone.                             | Intake       |
| `edc4b8d1` | Sixth Sense / helmet          | Effect not defined by the name alone.                             | Intake       |
| `3a4e3896` | Berserk / sword, axe          | Effect not defined by the name alone.                             | Intake       |
| `2407f5c1` | Last Stand / chestplate       | Effect not defined by the name alone.                             | Intake       |
| `4e2ae2eb` | Tetherline / bow, crossbow    | Effect not defined by the name alone.                             | Intake       |
| `979c5b29` | Relentless / sword, axe       | Effect not defined by the name alone.                             | Intake       |
| `67f0ce92` | Tremor / sword, axe           | Effect not defined by the name alone.                             | Intake       |
| `e8498ddb` | Devour / sword, axe           | Effect not defined by the name alone.                             | Intake       |
| `480310bd` | Hunter's Mark / sword, axe    | Effect not defined by the name alone.                             | Intake       |
| `7cce412a` | Shoring / pickaxe, shovel     | Effect not defined by the name alone.                             | Intake       |

| `2a9a00ce` | Groundmaker / pickaxe, shovel | Effect not defined by the name alone.                             | Intake       |
| `c3e5ff4b` | Bash / shield                 | Effect not defined by the name alone.                             | Intake       |
| `cc131d67` | Boltslinger / bow             | Effect not defined by the name alone.                             | Intake       |
| `ea153375` | Binoculars / helmet           | Effect not defined by the name alone.                             | Intake       |
| `b7e6d8bd` | Glowing / chestplate          | Player emits dynamic light; integration details not reviewed.     | Intake       |

Related support ideas: `6215623f` Thorns/Protection for shields, and `d2b4a50c` Frost Walker while on horseback.
They extend existing enchantments rather than add a new named enchantment, so review separately from the original 36 new-enchantment ideas; eighteen are now implemented above. Mounted Frost Walker is implemented.

## Artifact implementation

The [artifact reference](04-artifacts.md) lists 20 findable final artifacts and three findable special
ingredients. Eight artifacts also have optional altar recipes. Its strongest-first requirement matrix
lists the original 24 Aetherial enchantments: 21 have selected gates; Suspend, Double Hook, and Recall remain
artifact-free at every level. The four added Aetherial Books (Frostbite, Lightning Strike, Shepherd and Prospector) are
also ungated. All 31 Standard enchantments, including curses, remain ungated.
Encounter frequencies and balance remain open to tuning.

Loot-entity claims, actual-death-only rare drops, Pilfer exclusions, and transfer rules are recorded beside
the artifact designs and implemented in the current artifact system. The [implementation record](IMPLEMENTATION.md)
explains one-use payment and transfer behavior.

Optional artifact reuse for Unbreaking and Protection above the vanilla cap is recorded separately in the
artifact reference. These remain Minecraft Aetherial-tier upgrades, excluded from the classification roster;
no ceiling, effect, backlash, or final gate is changed here.
