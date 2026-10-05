# Recipe identities: materials that explain the magic

[Ritual catalogue](README.md) · [Loadout balance](LOADOUT-BALANCE.md) · [Overview](../OVERVIEW.md) · [Enchantment roster](../enchantment-review/CATALOG.md) · [Artifact reference](../enchantment-review/04-artifacts.md)

**Status: docs-only recipe candidates, 2026-10-02; balance revised 2026-10-03.** Follow-up to Cellar `318b8fc3`: design recipes alongside
rituals so items and enchantments do not mostly come from the same materials. The direction is requested;
the concrete recipes, quantities and balance below are proposals. No gameplay or recipe data is changed.

The earlier catalogue gives materials a visual role but leaves most glyphs on the same lapis/amethyst/diamond
recipe. This companion proposes replacing that generic reagent mix for known enchantments with ingredients
that express their function. Copper carries charge, string carries tension, slime returns an impact, wax
holds a delicate surface, and seeds begin growth. The ritual performs a transformation of those materials.

## Recommended recipe structure

For a known enchantment outside the core group, use **two thematic offerings, a carrier when creating one, current currency costs,
and any existing first-entry artifact requirement**. The thematic offerings replace the generated gem
reagents; they are not an additional fee placed on top of lapis, amethyst and diamond. A direct inscription
uses the existing supported equipment as its target instead of charging for a blank carrier.
The six reviewed core powers use separate [complete preparations](CORE-RECIPES.md): five Rune recipes and
Ricochet on a Book, with explicit artifacts and costs sized for expected equipment copies. Broad-use Renewal
and Soulbound retain ordinary currency prices; specialist powers keep modest premiums.
Those core recipes replace their earlier cheap commodity rows and override this ordinary two-offering model.

- Lapis is the fallback writing reagent for enchantments without a selected profile. It need not appear
  in every known recipe. Amethyst and diamond appear where their actual material role fits, not at universal tiers.
- Related enchantments can share one ingredient. Their complete material combinations and transformations
  should differ; changing counts on the same two ingredients is not enough to give two powers an identity.
- Prefer existing vanilla supplies and the existing artifact roster. No new ingredient item for every glyph.
- Category alone does not set ingredient rarity. A basic movement glyph can use feathers or leather;
  transformative powers already have their reviewed artifact gates where those were selected.
- Existing artifacts remain separate first-entry payments. Replacing ordinary reagents does not replace
  their gates, make them reusable, refund them during extraction or add gates to artifact-free powers.
- Book powers keep Book/direct-equipment routes where allowed. The five Rune powers are prepared on Runes
  and applied at the standalone Rune Inscriber, without another artifact or thematic-reagent bill.
- Every registered enchantment retains a craft route. Explicit profiles take precedence for known entries;
  the current generated recipe remains the fallback for unknown datapack/mod enchantments. Do not infer
  a third-party enchantment's material family from its translated name.

The [current inscription spec](../overview/16-inscription-choose-the-glyph-build-the-rite.md) still describes
the implemented generic recipe. Adopting these candidates later would revise that material model, not silently
reinterpret it. Essence and XP pricing, exact target levels, compatibility and room gates remain separate.

## Material families and their ritual work

| Family                   | Material vocabulary                                   | What the ingredients do in the scene                        |
| ------------------------ | ----------------------------------------------------- | ----------------------------------------------------------- |
| Edge and force           | Flint, iron, quartz, bone, bamboo                     | Form edges, brace a strike or extend a shaft                |
| Tension and return       | String, slime, leads, pistons, arrows                 | Stretch, recoil, retrieve or close a feed loop              |
| Charge and machinery     | Copper, redstone, lightning rods, hoppers             | Complete a circuit, pulse a path or assemble a mechanism    |
| Heat and processing      | Coal, charcoal, blaze powder, magma cream             | Fuel a forge, sustain an ember tide or protect against heat |
| Wind and motion          | Feathers, leather, rabbit hide, Breeze Rods           | Spread a wing, cushion a step or lift a current             |
| Water and clarity        | Glass, bottles, kelp, prismarine, fish                | Hold air, part murk, streamline a flow or focus a lens      |
| Growth and preservation  | Seeds, saplings, bone meal, moss, honeycomb           | Branch, cultivate, propagate or bind without tearing        |
| Resonance and soul       | Amethyst, note blocks, soul sand, bones, rotten flesh | Hold a note, return an echo or anchor a departing trace     |
| Place and distance       | Paper, compasses, pearls, shells                      | Mark an endpoint, contract distance or fold a route home    |
| Restraint and corruption | Iron chains, cobwebs, ink, fermented spider eyes      | Bind, cloud, weaken or force a pattern past its safe shape  |

Geode stone remains the room's construction language. That does not require every effect performed inside
the room to consume the same geode minerals.

## Draft preparation recipes for all 41 mod enchantments

The six [reviewed core preparations](CORE-RECIPES.md) give complete carrier, artifact, material and currency
bills. The table below covers the **other 35 mod enchantments**. Each row is a level-I thematic reagent
proposal for one target, not a complete price. Add the correct
blank carrier only for fresh carrier preparation; add the existing artifact only when its gate is crossed.
Rune/Book assignments and exact artifact thresholds remain those in the roster and artifact reference.
The quantities are editable starting points, not a claim of equal economic value. The
[loadout review](LOADOUT-BALANCE.md) budgets broad armor/tool effects across repeated copies. These modest
commodity rows keep linear growth; a broad compatible-item list does not add a rarity surcharge.

Ingredient keys below use vanilla item names with underscores for unambiguous review. A plain key means
`minecraft:<key>`. `sapling` means any one qualifying vanilla sapling, chosen consistently for that payment.

| Enchantment    | Offering A           | Offering B               | Transformation performed by the ritual                                                                                                    |
| -------------- | -------------------- | ------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------- |
| Grounding      | 4 `clay_ball`        | 2 `copper_ingot`         | Charge moves through copper paths and dissipates into still, earthy rings                                                                 |
| Vein Mining    | 4 `flint`            | 2 `raw_iron`             | Mineral fragments connect into a branching vein along the tool's edge                                                                     |
| Timber         | 2 `sapling`          | 2 `string`               | Two growing branches are wound into one tall canopy pattern                                                                               |
| Siphon         | 4 `nether_wart`      | 2 `fermented_spider_eye` | An alchemical flow reverses direction and climbs into the weapon's chalice-shaped glyph                                                   |
| Arcing         | 4 `redstone`         | 2 `copper_ingot`         | Copper paths close; red pulses build into staggered forked discharges                                                                     |
| Pilfer         | 2 `gold_ingot`       | 2 `leather`              | A purse-like outline closes around displaced loot shadows                                                                                 |
| Airborn        | 4 `feather`          | 2 `glass`                | Wind lifts a transparent dome above the receiving glyph                                                                                   |
| Pearlshot      | 2 `ender_pearl`      | 2 `string`               | Two apertures fold around a taut projectile path                                                                                          |
| Echo           | 4 `amethyst_shard`   | 2 `note_block`           | A played pulse returns late through the crystal and meets its source                                                                      |
| Harvester      | 4 `wheat_seeds`      | 2 `bone_meal`            | A low field sprouts in an ordered wave and gathers into the hoe                                                                           |
| Longreach      | 4 `glass`            | 1 `compass`              | A distant sight line folds back onto the helmet's glyph                                                                                   |
| Suspend        | 4 `string`           | 2 `feather`              | A loose hanging arc catches falling feather traces and holds them aloft                                                                   |
| Autoloader     | 1 `hopper`           | 2 `redstone`             | A small feed loop assembles and advances a visual bolt into the crossbow                                                                  |
| Windbreaker    | 4 `feather`          | 2 `leather`              | A wing-like surface is combed into smooth parallel wind ribbons                                                                           |
| Cinderline     | 2 `magma_cream`      | 2 `string`               | A heat-resistant line sinks through an ember tide and retrieves a glowing knot                                                            |
| Vision         | 2 `ink_sac`          | 4 `glass`                | Murk gathers around a lens, then parts to reveal a clear cone                                                                             |
| Pullback       | 4 `string`           | 2 `bone`                 | A braced string arc stretches, holds and releases one taut stroke                                                                         |
| Rocketeer      | 2 `gunpowder`        | 2 `paper`                | A folded plume opens behind a wing trace; ordinary rocket use later remains unchanged                                                     |
| Bubblestream   | 2 `glass_bottle`     | 2 `dried_kelp`           | Trapped air forms bubbles around one straight underwater arrow path                                                                       |
| Auto-Smelt     | 4 `coal`             | 2 `blaze_powder`         | Fuel draws mineral shadows through a forge mouth into bright processed strokes                                                            |
| Replanter      | 2 `wheat_seeds`      | 2 `honeycomb`            | Wax holds a seed pattern intact as it passes into a new shoot                                                                             |
| Double Hook    | 4 `string`           | 2 `iron_nugget`          | One line separates into two loops and forms two distinct metal hooks                                                                      |
| Wrangler       | 4 `string`           | 2 `iron_ingot`           | A weighted loop pulls a distant light bead inward under visible tension                                                                   |
| Recall         | 4 `arrow`            | 2 `slime_ball`           | An arrow trace stretches away, rebounds and returns along a curved path                                                                   |
| Landmark       | 2 `paper`            | 1 `compass`              | A path writes itself across a map-like plane and marks its endpoint                                                                       |
| Highstep       | 4 `leather`          | 2 `rabbit_hide`          | Flexible layers stack into two short ledges beneath the boots                                                                             |
| Climber        | 2 `vine`             | 4 `string`               | A vertical braid forms rung by rung and settles beside the boot glyph                                                                     |
| Furrow         | 4 `flint`            | 2 `dirt`                 | Small ground tiles turn beneath a sharp shallow edge, then fold into the hoe                                                              |
| Fragility      | 4 `glass`            | 2 `sand`                 | A suspended surface develops fine cracks that close into the curse glyph                                                                  |
| Burden         | 4 `raw_iron`         | 2 `iron_chain`           | A low heavy knot drags its binding strands downward                                                                                       |
| Slippery Hands | 2 `slime_ball`       | 2 `ink_sac`              | A darkened grip-shaped loop loses its hold and slides around the target                                                                   |
| Volatility     | 2 `gunpowder`        | 2 `blaze_powder`         | An unstable ember compresses inside the glyph without a real explosion                                                                    |
| Dusk           | 2 `glow_ink_sac`     | 2 `phantom_membrane`     | A luminous surface turns halfway into a night-colored veil                                                                                |
| The Risen      | 4 `rotten_flesh`     | 2 `soul_soil`            | An incomplete departing shadow returns and folds into the curse                                                                           |
| Overreach      | 4 `bamboo`           | 2 `redstone`             | A straight trace extends one beat beyond its intended endpoint                                                                            |

These supply recipes for the existing powers only. Open future enchantment names in the intake list do not
receive guessed effects or recipes from their names.

## Draft profiles for the 43 vanilla enchantments

Coverage is checked against `Enchantments.java` in the pinned Minecraft 26.2 sources. These are proposed
altar preparation ingredients, not changes to vanilla table generation, anvil behavior, effects or ceilings.
Existing over-cap Tome and Brazier requirements still apply where the mod permits an upgrade.

| Enchantment key         | Offering A              | Offering B               | Recipe identity                                                                     |
| ----------------------- | ----------------------- | ------------------------ | ----------------------------------------------------------------------------------- |
| `protection`            | 4 `leather`             | 2 `iron_ingot`           | A flexible inner shell gains a firm outer brace                                     |
| `fire_protection`       | 2 `magma_cream`         | 2 `leather`              | A cool protective skin separates from an outward ember layer                        |
| `feather_falling`       | 4 `feather`             | 2 `rabbit_hide`          | Falling traces settle into soft layers under the boots                              |
| `blast_protection`      | 4 `sand`                | 2 `iron_ingot`           | Loose particles absorb a short pulse behind a rigid shield outline                  |
| `projectile_protection` | 4 `flint`               | 2 `leather`              | Sharp incoming traces turn aside from a woven receiving surface                     |
| `respiration`           | 2 `pufferfish`          | 2 `glass_bottle`         | Trapped bubbles form a breathing ring around the helmet                             |
| `aqua_affinity`         | 4 `dried_kelp`          | 2 `clay_ball`            | Submerged earthy strokes become clear, deliberate working paths                     |
| `thorns`                | 4 `cactus`              | 2 `bone`                 | Small points grow outward along the equipment outline                               |
| `depth_strider`         | 4 `dried_kelp`          | 2 `prismarine_shard`     | A flowing trail parts neatly around moving boot traces                              |
| `frost_walker`          | 4 `snowball`            | 2 `packed_ice`           | Facets grow outward beneath the boots and gather into the glyph                     |
| `binding_curse`         | 2 `iron_chain`          | 2 `cobweb`               | A fine web is cinched into a closed restraint                                       |
| `soul_speed`            | 4 `soul_sand`           | 2 `gold_nugget`          | Pale footstep traces race along a thin golden path                                  |
| `swift_sneak`           | 4 `white_wool`          | 2 `rabbit_hide`          | Footstep rings disappear into soft layers instead of radiating outward              |
| `sharpness`             | 4 `flint`               | 2 `iron_nugget`          | Small edge fragments align into one clean cutting line                              |
| `smite`                 | 4 `bone`                | 2 `gold_nugget`          | Pale skeletal traces break against a bright strike-shaped glyph                     |
| `bane_of_arthropods`    | 4 `spider_eye`          | 2 `fermented_spider_eye` | A branching insect-like pattern contracts under an alchemical pulse                 |
| `knockback`             | 2 `slime_ball`          | 2 `piston`               | A spring-like plane compresses and pushes one trace outward                         |
| `fire_aspect`           | 2 `blaze_powder`        | 2 `charcoal`             | A controlled ember line climbs along the weapon's edge                              |
| `looting`               | 2 `gold_ingot`          | 2 `emerald`              | Small reward-like facets collect around a striking glyph                            |
| `sweeping_edge`         | 4 `bamboo`              | 2 `iron_ingot`           | A long flexible stroke fans into a shallow cutting arc                              |
| `efficiency`            | 4 `redstone`            | 2 `raw_iron`             | Repeated tool strokes align into a quicker ordered rhythm                           |
| `silk_touch`            | 4 `string`              | 2 `honeycomb`            | A delicate surface is lifted whole inside a wax-held web                            |
| `unbreaking`            | 4 `obsidian`            | 2 `iron_ingot`           | Dark fragments close into an intact braced shell                                    |
| `fortune`               | 2 `emerald`             | 2 `raw_gold`             | A mineral pattern divides into several bright yield-like facets                     |
| `power`                 | 4 `flint`               | 2 `bone`                 | A braced arrow trace gathers into a stronger central stroke                         |
| `punch`                 | 2 `slime_ball`          | 2 `brick`                | A dense impact bead compresses against a springy surface and becomes an arrow glyph |
| `flame`                 | 2 `blaze_powder`        | 4 `feather`              | One burning arrow trace passes between feather-shaped flights                       |
| `infinity`              | 4 `arrow`               | 1 `ender_pearl`          | An arrow path closes through a folded loop instead of ending                        |
| `luck_of_the_sea`       | 1 `rabbit_foot`         | 2 `nautilus_shell`       | A spiral shell opens into a small favorable-current pattern                         |
| `lure`                  | 4 `wheat`               | 2 `cod`                  | Small drifting food traces draw inward along a fishing line                         |
| `loyalty`               | 1 `compass`             | 2 `nautilus_shell`       | A spiral path finds its marked origin and returns there                             |
| `impaling`              | 4 `prismarine_shard`    | 2 `flint`                | Several narrow points align into one aquatic strike                                 |
| `riptide`               | 4 `prismarine_crystals` | 2 `feather`              | A water-like helix tightens into a lifting current                                  |
| `channeling`            | 1 `lightning_rod`       | 2 `quartz`               | Charge gathers at one conductive tip before a local visual discharge                |
| `multishot`             | 6 `arrow`               | 2 `tripwire_hook`        | One tensioned path splits into three distinct outgoing traces                       |
| `quick_charge`          | 4 `redstone`            | 2 `string`               | A repeated pulse closes a short tension loop more quickly                           |
| `piercing`              | 2 `iron_ingot`          | 4 `quartz`               | A fine hard point passes through several thin visual planes                         |
| `density`               | 4 `raw_iron`            | 2 `obsidian`             | Heavy fragments compress into a downward-facing impact glyph                        |
| `breach`                | 4 `quartz`              | 2 `fermented_spider_eye` | A rigid shell opens at an alchemically weakened seam                                |
| `wind_burst`            | 2 `breeze_rod`          | 2 `gunpowder`            | A compressed current expands into one broad air ring                                |
| `lunge`                 | 4 `bamboo`              | 2 `slime_ball`           | A long trace compresses and springs straight forward                                |
| `mending`               | 2 `honeycomb`           | 2 `glow_berries`         | Living light travels through wax-held seams and closes them                         |
| `vanishing_curse`       | 2 `gunpowder`           | 2 `ink_sac`              | A dark item outline breaks into fading smoke-like fragments                         |

The arrows, reward facets, fire and discharge above are presentation only. Preparation consumes the listed
offerings; it does not create ammunition, loot, real lightning, free repair or any extra enchantment effect.

## Level growth without returning to diamonds for everything

For the other 35 mod profiles and 43 vanilla profiles, use this first-review cumulative material model:
**a level-L preparation costs L times its
row's level-I thematic vector**. Keep the current currency curve separate. An upgrade from level A to B
quotes the difference between the cumulative requirements, rather than paying the whole level-B recipe again.
This is a proposed counting rule, not a change already made to `InscriptionCost`.

For example, Arcing I uses 4 redstone and 2 copper ingots; II on a blank target uses 8 and 4; I → II uses
only another 4 and 2. Direct III and I → II → III therefore use the same total ordinary materials. Crossing
III still adds the existing Forked Stormstone requirement once. A paid III carrier's application does not
pay any of that preparation recipe again.

The core recipes separate working materials from fixed first-preparation inputs. Their normal I–III
working materials now grow linearly, with one Stasis totem total; Renewal uses modest prismarine/wax/light
supplies plus its Vessel. Currency premiums are selected by expected copy count rather than core status.
Auto-Smelt's ordinary growth remains fuel/blaze powder; Timber's remains saplings/string. They do not all turn into diamond recipes at the top. For permitted vanilla over-cap
steps, keep the assigned progression Tome and existing Brazier reach; apply material credit to the thematic
profile as well. Currency rates and the exact growth rule need later balance review against actual supplies.

Possible substitutions belong to a **named slot**, not to an arbitrary item-value score. A Timber sapling
slot can accept different tree species, and a Swift Sneak padding slot could accept different wool colors.
An Auto-Smelt fuel slot could later allow charcoal at the same count. These are explicit candidate
alternatives; they do not imply that every food, plant or ore automatically becomes interchangeable.

Found/prepared copies, extraction and transfer must carry their existing paid power without minting new
free preparations. Carrier merging and allowed level upgrades need the same material-credit rules.
Compare crafting/grindstone returns when tuning currency; the current economy already records that loop
as an unresolved balance question.

## Eight craftable artifacts: candidate recipe revisions

The implemented recipes remain in the artifact reference and the ritual catalogue. This table proposes
more distinctive alternatives for the **same eight optional crafting routes**, each yielding one finished
artifact. Hunter's Prism, Crimson Chalice and Clockwork Scarab retain their purposeful current ingredients.
Soul Anchor and Essence Vessel now avoid repeating late-adventure material gates across a full equipment
set. The other three keep their distinct candidate assembly materials. Revised find rates are in the
[artifact supply review](LOADOUT-BALANCE.md#artifact-supply-proposals).

| Artifact         | Proposed complete recipe → one artifact                   | Change and matching assembly                                                                               |
| ---------------- | --------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------- |
| Hunter's Prism   | 1 Seeker's Eye + 1 Spyglass + 2 Amethyst Shards           | Keep current recipe: the eye, sighting instrument and crystal lens already explain precision               |
| Soul Anchor      | 1 Totem of Undying + 2 Soul Sand + 2 Iron Ingots          | A single survival focus catches soul traces inside an iron anchor; no Echo Shard per carried item          |
| Essence Vessel   | 1 Nautilus Shell + 1 Ghast Tear + 4 Prismarine Crystals   | Marine facets close around a shell reservoir; a tear seals it without a treasure-only Heart of the Sea     |
| Verdant Spindle  | 1 Heartwood Resin + 2 Oak Saplings + 2 Honeycomb          | Replace amethyst/gold with growth and binding; resin threads wind around sprouting wood and wax holds them |
| Crimson Chalice  | 1 Ghast Tear + 2 Gold Ingots + 4 Nether Wart              | Keep current recipe: the gold cup receives a rising alchemical flow                                        |
| Stormglass       | 1 Storm Plume + 2 Glass + 2 Feathers                      | Replace amethyst with wind-bearing material; a plume and feather current are captured inside glass         |
| Echo Bell        | 1 Echo Shard + 1 Bell + 4 Copper Ingots                   | Replace amethyst with resonant metal; a delayed note returns through a copper rim                          |
| Clockwork Scarab | 1 Breeze Rod + 4 Copper Ingots + 4 Redstone Dust          | Keep current recipe: motion, metal and circuit assemble a small mechanism                                  |

Oak saplings above make the proposed Spindle recipe concrete; allowing other saplings would be an explicit
equivalent-slot choice, not a source or output change. All three special ingredients keep their existing
find routes. All 20 final artifacts remain directly findable. The 12 find-only artifacts receive no craft
substitute, and craftable artifacts remain optional alternatives to finding the finished relic.

Artifact assembly makes the artifact. Preparing a gated enchantment consumes that final artifact plus
the enchantment's own offerings. Do not also charge the artifact's construction ingredients to the enchantment;
a directly found artifact did not come with a crafting bill.

## Supporting items and blocks

Differentiate the working core while retaining the established calcite/smooth-basalt/amethyst construction
language. These are item-recipe directions, not new selected crafting grids or replacement cost tables.
The altar's existing expensive four-diamond core and the user's amethyst Brazier direction remain references.

| Item / block      | Proposed recipe direction                                                                                  | Why its materials differ                                                                              |
| ----------------- | ---------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------- |
| Aetherial Altar   | Retain the existing enchanting table, four diamonds and geode supports                                     | The central workstation is the major investment; diamonds are not every glyph's universal fuel        |
| Unbinding Stone   | Retain geode supports and its current diamond cost; consider a shears component in place of a support slot | A physical separating tool explains its outward thread-pulling work                                   |
| Pedestal          | Keep inexpensive calcite/basalt with an amethyst offering surface; retain two output                       | This is a reusable holder, so its recipe does not need an enchantment's unique ingredients            |
| Aetherial Shelf   | Keep books and wood as the bulk, with modest amethyst accents                                              | Library capacity comes from actual books and furniture                                                |
| Brazier           | Keep the current amethyst, campfire, netherrack and stone direction                                        | The user selected amethyst rather than copper; the fire bed explains its heat and maintenance role    |
| Warding Obelisk   | Retain stone, obsidian and the current diamond cost; consider an iron-chain binding core                   | Containment differs from Unbinding's cutting tool even with a shared stone shell                      |
| Book Storage      | Keep a chest, books, wood and a small amethyst link                                                        | Physical carrier storage is ordinary furniture rather than a gem-heavy machine                        |
| Ritual Storage    | Keep the chest, iron and basalt direction; consider a hopper-related supply component                      | The materials explain an offering bin and future supply handling, not a source of free ingredients    |
| Rune Inscriber    | Keep a geode body and diamond work surface; consider redstone in the working mechanism                     | A precise pressing/imprinting station differs from the altar's general enchanting core                |
| Blank Rune        | Retain 1 calcite + 1 amethyst shard                                                                        | A standardized physical tablet can have one common blank recipe while the powers written onto it vary |
| Guidebook         | Consider 1 ordinary book + 1 ink sac + 1 paper                                                             | A written reference should remain approachable rather than require a rare ritual find                 |
| Bottle of Essence | Retain find/trade access; no ordinary cheap-material crafting substitute selected                          | The contents represent essence earned or obtained, not free currency from glass                       |

Tome tiers are a separate progression item family. Their names and crystal unit remain working labels.
For an XP-based altar craft, possible **one-Tome material profiles** are:

| Working tier | Draft materials for one Tome, plus separately priced XP                    | Scene identity                                                             |
| ------------ | -------------------------------------------------------------------------- | -------------------------------------------------------------------------- |
| I            | 1 ordinary book + 2 Tome crystals + 4 lapis                                | Blue strokes flatten simple crystal pages around the book                  |
| II           | 1 ordinary book + 4 Tome crystals + 1 Nautilus Shell + 4 Prismarine Shards | A shell's nested spiral orders a deeper crystalline page fan               |
| III          | 1 ordinary book + 8 Tome crystals + 1 Echo Shard + 2 Blaze Rods            | A delayed resonance holds heated crystal plates as they close into a codex |

These are proposed altar-craft profiles, not ordinary shaped crafting-table recipes. XP prices and the
meaning of one crystal unit are unresolved. Each tier must still be available through structure loot,
crystal refinement and XP crafting. Refinement needs its own agreed input/yield model rather than silently
using this table without XP; no new boss, mandatory rare final artifact or Magician-only route is introduced.

## Let recipes drive the ritual

For Arcing, two commodity sources do different jobs: copper draws the circuit; redstone pulses along it.
At Arcing III, the real Forked Stormstone provides the fork focus only when its first-entry payment is owed.
For Timber, saplings grow the canopy and string winds it down. For Auto-Smelt, coal sustains the forge
mouth while blaze powder provides its sharp ignition. These are three distinct material transformations,
not three recolored copies of the same incoming glyph stream.

Offerings remain legible as their real items until their scheduled consumption. A visual may show a
material's outline or transformation, but it does not move or consume another copy ahead of the transaction.
Show the selected profile's exact ingredients and alternatives before commit; preparation fills those actual
slots. Current Ritual Storage's four reagent categories do not already support this wider catalogue.
Broadening accepted storage/preparation types would be separate implementation work.

Transfers and extraction remain physical relocation: no fresh thematic recipe is repaid. Repair uses
actual repair materials for the selected item/wing pool. Integrity refill remains an essence upkeep service
with its current Brazier qualification and no new rare-item fee. Their different tasks already explain
different materials without making every repeat operation another crafting recipe.

## Review boundary

This follow-up selects recipe variety as a design goal. It does not approve all 84 proposed enchantment
profiles or their counts. The next design review can change individual rows, commodity availability,
named substitutions and material growth while retaining the complete catalogue for comparison.

Before any implementation, reconcile chosen rows with the inscription spec, artifact authority, guide
recipe text, accepted Ritual Storage types and payment/upgrade credit. Validate ingredient availability
without requiring the same power to obtain its own supplies. No artwork, recipe JSON, gameplay classes
or balance constants are changed by this document.
