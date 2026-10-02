# Artifact reference

[Design reference](README.md) · [Roster](CATALOG.md) · [Core powers](01-core-powers.md) · [Power and utility](02-power-and-utility.md) · [Standard enchantments](03-standard-enchantments.md)

**Artifact design status: proposal.** Enchantment categories remain settled. Every artifact must be
findable; selected artifacts may also be crafted. Names, acquisition encounters, recipes, gate levels,
rarity, and consumption below are editable candidates, not implemented requirements.
Cellar `37ced4b4`: artifacts for selected enchantments; all findable, some also craftable.

This reference proposes **20 final artifacts and three findable special ingredients**. Eight final
artifacts also have optional recipes. The first six entries follow the core powers from strongest to
weakest. Later entries follow the highest-ranked enchantment they serve. One shared artifact serves
Timber V and Harvester III; each enchantment keeps its own effect and backlash.

## Use and progression

- An artifact gates the listed enchantment or level, not every Aetherial enchantment. Standard enchantments
  and curses have no artifact requirement in this draft.
- **Proposed default:** consume one final artifact to create a new gated Rune/Book or first inscribe that
  gated power directly, where the eventual access route permits it. Artifacts are additional to the ordinary
  essence, experience, and material price. They do not replace Aetherial Tomes for over-cap steps.
- Applying an already prepared carrier transfers its paid-for power and does not charge a second artifact.
  Rune application still requires the separately planned special block; the block or multiblock design is open.
- With an upper-level gate, crossing into that level on an existing item consumes one artifact. Improving a
  power already inside its gated range adds no further artifact charge to that same item. Creating another
  fresh gated carrier or item requires another artifact. Combining two already paid carriers is a transfer,
  not a new artifact fee.
  Every permitted upgrade or creation path must honor the gate, including any allowed anvil combination
  that first crosses into a gated level; ordinary merging is not an artifact bypass.
- A found, already enchanted Rune/Book/item is already prepared; finding it does not create an additional
  artifact bill. Extraction moves the existing paid-for enchantment rather than refunding its artifact.
  Library knowledge must not generate free new gated copies: a fresh creation still needs the artifact.
- Artifacts introduce no active power, item tier, extra backlash, or automatic Rune promotion.
  Ricochet remains Book-carried. Existing backlash is shown beside each enchantment below.
- Every final artifact has a direct finished-item find route; finding only a recipe ingredient does not
  satisfy that rule. Eight artifacts also have optional altar recipes. Craft recipes yield one final artifact.
  Proposed materials and quantities are written explicitly so they can be edited without changing the
  enchantment's category.

Findability is confirmed for every artifact; crafting is an alternate route for selected artifacts.
Consumption remains unresolved. The one-use model above is a draft; reusable catalysts or a one-time
discovery unlock would be different models. Approving find routes does not confirm consumption or gates.

## Enchantment requirements — strongest to weakest

All 24 Aetherial enchantments are listed once. Twenty-one receive a proposed artifact gate; Suspend,
Double Hook, and Recall remain artifact-free at every level. Levels below an upper-level gate remain
artifact-free. All 17 Standard enchantments, including curses, remain artifact-free; see the
[settled roster](CATALOG.md).

| Order | Enchantment / carrier | Artifact                                     | Gated levels             | Existing reviewed/draft backlash                                                                      |
| ----- | --------------------- | -------------------------------------------- | ------------------------ | ----------------------------------------------------------------------------------------------------- |
| 01    | Phantom Mantle (Rune) | [Skybound Heart](#a01--skybound-heart)       | I; original wing bond    | None.                                                                                                 |
| 02    | Stasis (Rune)         | [Still Hourglass](#a02--still-hourglass)     | I–III                    | Cooldown only: x1.5 once, with a nonfatal-result requirement; never blocks a ready save.              |
| 03    | Aim Assist (Rune)     | [Hunter's Prism](#a03--hunters-prism)        | I–III                    | Random off-course arrow direction relative to player view; normal ammo consumption.                   |
| 04    | Soulbound (Rune)      | [Soul Anchor](#a04--soul-anchor)             | I                        | Item kept with 10% maximum integrity and about 75% durability wear.                                   |
| 05    | Ricochet (Book)       | [Rebound Core](#a05--rebound-core)           | I–III                    | First eligible redirect can fail; ordinary impact, chain ends.                                        |
| 06    | Renewal (Rune)        | [Essence Vessel](#a06--essence-vessel)       | I–III                    | None.                                                                                                 |
| 07    | Grounding (Book)      | [Nullstone](#a07--nullstone)                 | IV only                  | None of its own.                                                                                      |
| 08    | Vein Mining (Book)    | [Deepcore Geode](#a08--deepcore-geode)       | I–III                    | From I; original cut fails, vein survives, mining slip.                                               |
| 09    | Timber (Book)         | [Verdant Spindle](#a09--verdant-spindle)     | V only                   | V only: original cut fails, tree survives, mining slip.                                               |
| 10    | Siphon (Book)         | [Crimson Chalice](#a12--crimson-chalice)     | III only                 | From I; swing fails, wielder takes 2 damage per level.                                                |
| 11    | Arcing (Book)         | [Forked Stormstone](#a13--forked-stormstone) | III only                 | From I; swing fails, wielder takes 2 damage per level.                                                |
| 12    | Pilfer (Book)         | [Usurper's Coin](#a14--usurpers-coin)        | III only                 | None. Bosses excluded; no per-mob cooldown/limit.                                                     |
| 13    | Airborn (Book)        | [Stormglass](#a10--stormglass)               | II–IV only               | Ready hover always starts; backlash gives early or user-ended drop without flight restart; none at I. |
| 14    | Pearlshot (Book)      | [Rift Pearl](#a15--rift-pearl)               | I                        | None. Pearl consumed unless infinite materials.                                                       |
| 15    | Echo (Book)           | [Echo Bell](#a16--echo-bell)                 | III only                 | From I; swing fails, wielder takes 2 damage per level.                                                |
| 16    | Harvester (Book)      | [Verdant Spindle](#a09--verdant-spindle)     | III only                 | None.                                                                                                 |
| 17    | Longreach (Book)      | [Horizon Dial](#a17--horizon-dial)           | III only                 | None.                                                                                                 |
| 18    | Suspend (Book)        | None proposed                                | All levels artifact-free | None. Fall damage still counts.                                                                       |
| 19    | Autoloader (Book)     | [Clockwork Scarab](#a18--clockwork-scarab)   | II only                  | None. Reload is slower than manual; ammo is spent.                                                    |
| 21    | Cinderline (Book)     | [Emberheart](#a11--emberheart)               | I                        | None. Loot weights remain tuning.                                                                     |
| 22    | Vision (Book)         | [Abyssal Iris](#a19--abyssal-iris)           | II only                  | From I, incoming hit blacks out sight for 1.5s.                                                       |
| 26    | Auto-Smelt (Book)     | [Furnace Ember](#a20--furnace-ember)         | I                        | From I, cut fails with mining slip.                                                                   |
| 28    | Double Hook (Book)    | None proposed                                | All levels artifact-free | None.                                                                                                 |
| 30    | Recall (Book)         | None proposed                                | All levels artifact-free | None.                                                                                                 |

The backlash column repeats the enchantment reference and is not an artifact balance change.
Artifact selection does not make safe enchantments backlashing.

The nine added proposals mostly gate upper levels: Siphon III, Arcing III, Pilfer III, Echo III,
Longreach III, Autoloader II, and Vision II. Pearlshot I and Auto-Smelt I are single-level preparation
gates. These gates remain candidates; the earlier category decisions do not confirm an artifact price.

## Artifact catalogue

All **20 final artifacts are directly findable**. Eight can also be crafted; twelve have no recipe.
The find route awards the finished artifact, ready for its eventual preparation use. Special ingredients
are listed separately and do not add another enchantment fee.

Stable IDs are retained when entries are added. Display order follows the strongest enchantment served,
so newly added IDs appear between older ones.

| ID  | Artifact                                     | Direct find route                                                 | Find rarity / availability                                                               | Optional altar craft   |
| --- | -------------------------------------------- | ----------------------------------------------------------------- | ---------------------------------------------------------------------------------------- | ---------------------- |
| A01 | [Skybound Heart](#a01--skybound-heart)       | Drifting Reliquary above an outer End island                      | Rare world encounter; one guaranteed heart per unclaimed reliquary                       | No                     |
| A02 | [Still Hourglass](#a02--still-hourglass)     | Silent Reliquary in an Ancient City side chamber                  | Rare world encounter; one guaranteed hourglass per unclaimed reliquary                   | No                     |
| A03 | [Hunter's Prism](#a03--hunters-prism)        | Rare finished-artifact drop from a player-credited Shulker death  | 1% Hunter's Prism per eligible death; mutually exclusive with the 5% Seeker's Eye reward | Yes; recipe in profile |
| A04 | [Soul Anchor](#a04--soul-anchor)             | Rare finished-artifact drop from a player-credited Evoker death   | 3% per eligible Evoker death, provisional                                                | Yes; recipe in profile |
| A05 | [Rebound Core](#a05--rebound-core)           | Rare Breeze drop from a player-credited death                     | Provisional 8% per eligible Breeze death                                                 | No                     |
| A06 | [Essence Vessel](#a06--essence-vessel)       | Rare finished artifact in buried-treasure chest loot              | 8% per qualifying treasure chest, provisional                                            | Yes; recipe in profile |
| A07 | [Nullstone](#a07--nullstone)                 | Quiet Monolith loot entity in a deep cavern                       | Rare world encounter; one guaranteed stone per unclaimed monolith                        | No                     |
| A08 | [Deepcore Geode](#a08--deepcore-geode)       | Buried Reliquary beside an abandoned mineshaft                    | Rare world encounter; one guaranteed geode per unclaimed reliquary                       | No                     |
| A09 | [Verdant Spindle](#a09--verdant-spindle)     | Rare finished artifact in Woodland Mansion chest loot             | 8% per qualifying mansion chest, provisional                                             | Yes; recipe in profile |
| A12 | [Crimson Chalice](#a12--crimson-chalice)     | Rare finished artifact in Woodland Mansion chest loot             | 8% per qualifying mansion chest, provisional                                             | Yes; recipe in profile |
| A13 | [Forked Stormstone](#a13--forked-stormstone) | Rare finished-artifact drop from a player-credited Breeze death   | 4% per eligible Breeze death; separate result in the same pool as Rebound Core           | No                     |
| A14 | [Usurper's Coin](#a14--usurpers-coin)        | Rare finished-artifact drop from a player-credited Ravager death  | 5% per eligible Ravager death, provisional                                               | No                     |
| A10 | [Stormglass](#a10--stormglass)               | Rare finished-artifact drop from a player-credited Phantom death  | 1% Stormglass per eligible death; mutually exclusive with the 5% Storm Plume reward      | Yes; recipe in profile |
| A15 | [Rift Pearl](#a15--rift-pearl)               | Rare finished-artifact drop from a player-credited Enderman death | 2% per eligible Enderman death, provisional                                              | No                     |
| A16 | [Echo Bell](#a16--echo-bell)                 | Resonant Chime loot entity inside an amethyst-geode cavern        | Rare world encounter; one guaranteed finished bell per unclaimed chime                   | Yes; recipe in profile |
| A17 | [Horizon Dial](#a17--horizon-dial)           | Rare finished artifact in stronghold-library chest loot           | 6% per qualifying library chest, provisional                                             | No                     |
| A18 | [Clockwork Scarab](#a18--clockwork-scarab)   | Rare finished artifact in Trial Chamber chest loot                | 8% per qualifying chamber chest, provisional                                             | Yes; recipe in profile |
| A11 | [Emberheart](#a11--emberheart)               | Rare drop from a player-credited large Magma Cube death           | Provisional 5% per eligible large Magma Cube death                                       | No                     |
| A19 | [Abyssal Iris](#a19--abyssal-iris)           | Rare finished-artifact drop from a player-credited Guardian death | 3% per eligible Guardian death, provisional                                              | No                     |
| A20 | [Furnace Ember](#a20--furnace-ember)         | Rare finished-artifact drop from a player-credited Blaze death    | 5% per eligible Blaze death, provisional                                                 | No                     |

## Special ingredients

| ID  | Ingredient      | Source                                          | Chance / availability                                        | Crafted artifact |
| --- | --------------- | ----------------------------------------------- | ------------------------------------------------------------ | ---------------- |
| M01 | Seeker's Eye    | Player-credited Shulker death                   | 5%, provisional                                              | Hunter's Prism   |
| M02 | Heartwood Resin | Ancient Root loot entity in an old-growth grove | Guaranteed once per unclaimed root; encounter frequency open | Verdant Spindle  |
| M03 | Storm Plume     | Player-credited Phantom death                   | 5%, provisional                                              | Stormglass       |

All three special ingredients are findable. Seeker's Eye and Storm Plume retain their proposed 5% death
chances and now share their mob's rare pool with the finished artifact; a death cannot award both.
Heartwood Resin remains guaranteed once from an unclaimed Ancient Root. Ingredient discovery remains
an alternate crafting route, alongside direct finds of the final artifacts.

## Rare-drop and chest tuning

Percentages below are **provisional**, editable starting values. Each listed mob death rolls its rare
reward pool once, with at most one artifact or special ingredient from that pool. Listed chances are
absolute chances per eligible death, not conditional percentages after another rare roll. The remaining
chance yields none of these rare rewards. Ordinary mob loot is separate and remains available.

| Eligible player-credited death | Rare-pool outcomes                      | No rare reward |
| ------------------------------ | --------------------------------------- | -------------- |
| Shulker                        | Hunter's Prism: 1%; Seeker's Eye: 5%    | 94%            |
| Evoker                         | Soul Anchor: 3%                         | 97%            |
| Breeze                         | Rebound Core: 8%; Forked Stormstone: 4% | 88%            |
| Phantom                        | Stormglass: 1%; Storm Plume: 5%         | 94%            |
| Large Magma Cube               | Emberheart: 5%                          | 95%            |
| Ravager                        | Usurper's Coin: 5%                      | 95%            |
| Enderman                       | Rift Pearl: 2%                          | 98%            |
| Guardian                       | Abyssal Iris: 3%                        | 97%            |
| Blaze                          | Furnace Ember: 5%                       | 95%            |

Exact Looting interaction remains open; no multiplier is assumed. Artifact drops are actual-death-only,
subject to the Pilfer, The Risen, and Magma Cube exclusions below.

Chest chances apply per qualifying chest when its loot is first generated, not on each opening. Proposed
sources are buried-treasure chests, Woodland Mansion chests, stronghold-library chests, and Trial Chamber
chests. The Clockwork Scarab chest route does not require a Vault or an Ominous Vault. Existing chest-loot
claiming rules apply; reopening, moving, or reloading a chest grants no extra rare roll. Where two artifacts
share a chest family, their proposed rolls are independent; the one-outcome limit applies to mob pools.

World encounter frequency remains open. Finding an unclaimed listed loot entity gives its stated reward
with no second random reward roll. A guaranteed reward per encounter is separate from encounter rarity.

## A01 — Skybound Heart

| Field       | Proposal                                                               |
| ----------- | ---------------------------------------------------------------------- |
| Item ID     | aetherial:skybound_heart; not registered                               |
| Used for    | Phantom Mantle                                                         |
| Acquisition | Find only                                                              |
| Find route  | Drifting Reliquary above an outer End island                           |
| Find rarity | Rare world encounter; one guaranteed heart per unclaimed reliquary     |
| Recipe      | None; only the listed discovery/drop route                             |
| Use         | 1 consumed per new gated enchant/carrier; draft                        |
| Status      | Artifact proposal; category and carrier assignments stay as documented |

A broken wing-shaped reliquary hangs above an End island, with a visible pale trail leading toward it. Reach and open it by building, climbing, or flying; Phantom Mantle is never required to obtain its own artifact. Opening leaves a visibly empty relic.

The heart supplies the binding power; the physical elytra supplies the actual wings. The reviewed one-elytra bond and separate wing wear remain. Applying an already prepared bond does not demand another elytra or heart.

## A02 — Still Hourglass

| Field       | Proposal                                                               |
| ----------- | ---------------------------------------------------------------------- |
| Item ID     | aetherial:still_hourglass; not registered                              |
| Used for    | Stasis                                                                 |
| Acquisition | Find only                                                              |
| Find route  | Silent Reliquary in an Ancient City side chamber                       |
| Find rarity | Rare world encounter; one guaranteed hourglass per unclaimed reliquary |
| Recipe      | None; only the listed discovery/drop route                             |
| Use         | 1 consumed per new gated enchant/carrier; draft                        |
| Status      | Artifact proposal; category and carrier assignments stay as documented |

A small suspended hourglass marks a Silent Reliquary away from the city's central route. Its opening rings a short audible chime, making extraction an escape moment as well as a discovery. The artifact comes from reaching the relic; killing a Warden is not required.

Time held in the glass fits the fatal-hit reprieve. It pays for preparing Stasis, not for each save; the existing eight-integrity save cost, cooldown, and nonfatal cooldown backlash remain.

## A03 — Hunter's Prism

| Field       | Proposal                                                                                 |
| ----------- | ---------------------------------------------------------------------------------------- |
| Item ID     | aetherial:hunters_prism; not registered                                                  |
| Used for    | Aim Assist                                                                               |
| Acquisition | Find; optional altar craft                                                               |
| Find route  | Rare finished-artifact drop from a player-credited Shulker death                         |
| Find rarity | 1% Hunter's Prism per eligible death; mutually exclusive with the 5% Seeker's Eye reward |
| Recipe      | 1 Seeker's Eye + 1 Spyglass + 2 Amethyst Shard → 1 Hunter's Prism                        |
| Use         | 1 consumed per new gated enchant/carrier; draft                                          |
| Status      | Artifact proposal; category and carrier assignments stay as documented                   |

Retrieve a Seeker's Eye from a Shulker, then focus it inside the prism. Its narrow glint makes it read as a targeting relic rather than a general damage upgrade. The recipe is an alternate route to the same finished artifact.

The eye suggests guidance; the spyglass suggests deliberate aim. This adds an exploration/combat ingredient to crafting the rune without restoring obstacle routing or changing its off-course shot backlash.

A defeated Shulker can also drop the finished Hunter's Prism directly. Finding the final prism requires no subsequent assembly; the eye-and-spyglass recipe remains an alternate route.

## A04 — Soul Anchor

| Field       | Proposal                                                               |
| ----------- | ---------------------------------------------------------------------- |
| Item ID     | aetherial:soul_anchor; not registered                                  |
| Used for    | Soulbound                                                              |
| Acquisition | Find; optional altar craft                                             |
| Find route  | Rare finished-artifact drop from a player-credited Evoker death        |
| Find rarity | 3% per eligible Evoker death, provisional                              |
| Recipe      | 1 Totem of Undying + 1 Echo Shard + 4 Soul Sand → 1 Soul Anchor        |
| Use         | 1 consumed per new gated enchant/carrier; draft                        |
| Status      | Artifact proposal; category and carrier assignments stay as documented |

Bind a totem's protection around an echo shard in a small anchor-shaped relic. Crafting uses existing adventure materials. The recipe remains directly editable.

The anchor is paid when the Soulbound carrier is prepared. It is not paid again on death, and does not replace the reviewed item rescue or its 10%-integrity, roughly 75%-wear backlash.

An Evoker can rarely leave a finished Soul Anchor. It is usable as found; crafting from a totem, echo shard, and soul sand remains an alternate route.

## A05 — Rebound Core

| Field       | Proposal                                                               |
| ----------- | ---------------------------------------------------------------------- |
| Item ID     | aetherial:rebound_core; not registered                                 |
| Used for    | Ricochet                                                               |
| Acquisition | Find only                                                              |
| Find route  | Rare Breeze drop from a player-credited death                          |
| Find rarity | Provisional 8% per eligible Breeze death                               |
| Recipe      | None; only the listed discovery/drop route                             |
| Use         | 1 consumed per new gated enchant/carrier; draft                        |
| Status      | Artifact proposal; category and carrier assignments stay as documented |

A dense, springing wind core sometimes survives a defeated Breeze. It is a final artifact, not a component with an alternative ordinary-material recipe. Trial Chamber combat is its intended discovery setting.

The core stores a redirect, fitting the impact-to-new-target mechanic. Ricochet stays an Aetherial Book enchantment, with its reviewed first-redirect failure; an artifact requirement does not promote it to Rune.

## A06 — Essence Vessel

| Field       | Proposal                                                                |
| ----------- | ----------------------------------------------------------------------- |
| Item ID     | aetherial:essence_vessel; not registered                                |
| Used for    | Renewal                                                                 |
| Acquisition | Find; optional altar craft                                              |
| Find route  | Rare finished artifact in buried-treasure chest loot                    |
| Find rarity | 8% per qualifying treasure chest, provisional                           |
| Recipe      | 1 Heart of the Sea + 1 Ghast Tear + 4 Amethyst Shard → 1 Essence Vessel |
| Use         | 1 consumed per new gated enchant/carrier; draft                         |
| Status      | Artifact proposal; category and carrier assignments stay as documented  |

A small vessel focuses stored essence into equipment integrity. Treasure exploration supplies the heart; the remaining materials give the craft a recovery theme. The artifact does not itself become a portable essence battery.

It gates preparation of the Renewal rune. It grants no free integrity, extra essence storage, durability repair, or inventory-wide repair. Renewal's existing held/worn restriction and essence payment remain.

Buried treasure can also contain a finished Essence Vessel. The Heart of the Sea recipe remains an alternate route; finding that material alone is not counted as finding the vessel.

## A07 — Nullstone

| Field       | Proposal                                                               |
| ----------- | ---------------------------------------------------------------------- |
| Item ID     | aetherial:nullstone; not registered                                    |
| Used for    | Grounding                                                              |
| Acquisition | Find only                                                              |
| Find route  | Quiet Monolith loot entity in a deep cavern                            |
| Find rarity | Rare world encounter; one guaranteed stone per unclaimed monolith      |
| Recipe      | None; only the listed discovery/drop route                             |
| Use         | 1 consumed per new gated enchant/carrier; draft                        |
| Status      | Artifact proposal; category and carrier assignments stay as documented |

A dark stone rests inside a rare, visibly quiet cavern relic. Nearby motes stop moving as the player approaches. Claiming the stone leaves the monolith empty; mining ordinary deepslate or amethyst cannot create it.

Only Grounding IV is proposed to need it, where funded mitigation becomes cancellation. Levels I–III remain artifact-free. The artifact adds no new backlash and does not alter Grounding's chance reduction or dry-pool rule.

## A08 — Deepcore Geode

| Field       | Proposal                                                               |
| ----------- | ---------------------------------------------------------------------- |
| Item ID     | aetherial:deepcore_geode; not registered                               |
| Used for    | Vein Mining                                                            |
| Acquisition | Find only                                                              |
| Find route  | Buried Reliquary beside an abandoned mineshaft                         |
| Find rarity | Rare world encounter; one guaranteed geode per unclaimed reliquary     |
| Recipe      | None; only the listed discovery/drop route                             |
| Use         | 1 consumed per new gated enchant/carrier; draft                        |
| Status      | Artifact proposal; category and carrier assignments stay as documented |

A compact geode is held in a mining relic tucked off a mineshaft's main route. Exposed mineral glints give a discovery clue. Opening the relic is the source; ordinary ore drops and automatic vein cuts do not produce geodes.

The geode ties connected-ore harvesting to an underground expedition. All Vein Mining levels use the same artifact type; the existing 8 / 16 / 32 extra-block limits, per-cut wear, and mining-slip backlash remain.

## A09 — Verdant Spindle

| Field       | Proposal                                                                |
| ----------- | ----------------------------------------------------------------------- |
| Item ID     | aetherial:verdant_spindle; not registered                               |
| Used for    | Timber, Harvester                                                       |
| Acquisition | Find; optional altar craft                                              |
| Find route  | Rare finished artifact in Woodland Mansion chest loot                   |
| Find rarity | 8% per qualifying mansion chest, provisional                            |
| Recipe      | 1 Heartwood Resin + 2 Amethyst Shard + 2 Gold Ingot → 1 Verdant Spindle |
| Use         | 1 consumed per new gated enchant/carrier; draft                         |
| Status      | Artifact proposal; category and carrier assignments stay as documented  |

An Ancient Root loot entity hides in an old-growth grove, recognizable by amber sap and a gentle leafy glow. It yields one resin lump when opened and remains depleted afterward. The spindle is then crafted; ordinary logs, leaf decay, and saplings do not yield its resin.

Share one growing-world artifact between Timber V's guaranteed qualifying-tree fell and Harvester III's no-wear 9×9 harvest. Timber I–IV and Harvester I–II remain artifact-free. Their effects, replanting interactions, and existing backlash rules stay separate.

Woodland Mansion treasure can also contain a finished Verdant Spindle. Ancient Root resin remains a findable crafting ingredient, so either route can supply the final artifact.

## A12 — Crimson Chalice

| Field       | Proposal                                                               |
| ----------- | ---------------------------------------------------------------------- |
| Item ID     | aetherial:crimson_chalice; not registered                              |
| Used for    | Siphon                                                                 |
| Acquisition | Find; optional altar craft                                             |
| Find route  | Rare finished artifact in Woodland Mansion chest loot                  |
| Find rarity | 8% per qualifying mansion chest, provisional                           |
| Recipe      | 1 Ghast Tear + 2 Gold Ingot + 4 Nether Wart → 1 Crimson Chalice        |
| Use         | 1 consumed per new gated enchant/carrier; draft                        |
| Status      | Artifact proposal; category and carrier assignments stay as documented |

A dark chalice rests among a mansion's ritual valuables. Its bowl catches a red gleam without holding a liquid. It is a complete artifact when found, not a fragment that still demands a recipe.

Propose it for Siphon III only. Levels I–II remain artifact-free. It gates the strongest sustain share without changing the 15% / 30% / 45% healing, ordinary melee backlash, or item support.

## A13 — Forked Stormstone

| Field       | Proposal                                                                       |
| ----------- | ------------------------------------------------------------------------------ |
| Item ID     | aetherial:forked_stormstone; not registered                                    |
| Used for    | Arcing                                                                         |
| Acquisition | Find only                                                                      |
| Find route  | Rare finished-artifact drop from a player-credited Breeze death                |
| Find rarity | 4% per eligible Breeze death; separate result in the same pool as Rebound Core |
| Recipe      | None; only the listed discovery/drop route                                     |
| Use         | 1 consumed per new gated enchant/carrier; draft                                |
| Status      | Artifact proposal; category and carrier assignments stay as documented         |

Two wind-lit branches remain inside a split stone after a Breeze is defeated. It is a different reward from Rebound Core: one stores a redirect, while this one suggests a hit forking toward several targets.

Propose it for Arcing III only, where one hit can reach three additional mobs. Levels I–II remain artifact-free; range, damage share, target selection, kill credit, and self-damage backlash stay as documented.

## A14 — Usurper's Coin

| Field       | Proposal                                                               |
| ----------- | ---------------------------------------------------------------------- |
| Item ID     | aetherial:usurpers_coin; not registered                                |
| Used for    | Pilfer                                                                 |
| Acquisition | Find only                                                              |
| Find route  | Rare finished-artifact drop from a player-credited Ravager death       |
| Find rarity | 5% per eligible Ravager death, provisional                             |
| Recipe      | None; only the listed discovery/drop route                             |
| Use         | 1 consumed per new gated enchant/carrier; draft                        |
| Status      | Artifact proposal; category and carrier assignments stay as documented |

A heavy, stolen-looking coin sometimes survives a Ravager encounter. Its mismatched faces make it read as a token of taking another creature's fortune. Obtain it from the actual kill, not by repeatedly stealing from a live mob.

Propose it for Pilfer III only, including its sweep-target rolls. Levels I–II remain artifact-free. Ordinary repeatable loot, boss exclusions, and the no-backlash rule remain unchanged; artifact rewards are separately actual-death-only.

## A10 — Stormglass

| Field       | Proposal                                                                            |
| ----------- | ----------------------------------------------------------------------------------- |
| Item ID     | aetherial:stormglass; not registered                                                |
| Used for    | Airborn                                                                             |
| Acquisition | Find; optional altar craft                                                          |
| Find route  | Rare finished-artifact drop from a player-credited Phantom death                    |
| Find rarity | 1% Stormglass per eligible death; mutually exclusive with the 5% Storm Plume reward |
| Recipe      | 1 Storm Plume + 2 Glass + 2 Amethyst Shard → 1 Stormglass                           |
| Use         | 1 consumed per new gated enchant/carrier; draft                                     |
| Status      | Artifact proposal; category and carrier assignments stay as documented              |

A Phantom's rare storm plume is suspended inside a light glass bead. Night hunts supply the ingredient, giving hover an acquisition path that does not first require reaching the End or owning usable wings.

Gate Airborn II–IV only; the level-I airborne mining benefit remains artifact-free. This artifact does not change the reviewed ready-hover start, early/user-ended falling backlash, retained fall distance, or five-second recharge from actual exit.

A Phantom can also drop finished Stormglass directly. The final artifact and plume share one rare-reward pool; a death cannot award both. Crafting remains the other route.

## A15 — Rift Pearl

| Field       | Proposal                                                               |
| ----------- | ---------------------------------------------------------------------- |
| Item ID     | aetherial:rift_pearl; not registered                                   |
| Used for    | Pearlshot                                                              |
| Acquisition | Find only                                                              |
| Find route  | Rare finished-artifact drop from a player-credited Enderman death      |
| Find rarity | 2% per eligible Enderman death, provisional                            |
| Recipe      | None; only the listed discovery/drop route                             |
| Use         | 1 consumed per new gated enchant/carrier; draft                        |
| Status      | Artifact proposal; category and carrier assignments stay as documented |

A cracked pearl with a distant violet horizon sometimes drops beside ordinary Enderman loot. It is visibly distinct from an ordinary ender pearl and is a final artifact. The encounter can be sought before acquiring the launcher it prepares.

Propose it for Pearlshot I. It pays for preparing the enchantment, not each shot: shots still spend ordinary pearls, retain the bow's available-arrow requirement, and add no backlash. It does not itself teleport the player.

## A16 — Echo Bell

| Field       | Proposal                                                               |
| ----------- | ---------------------------------------------------------------------- |
| Item ID     | aetherial:echo_bell; not registered                                    |
| Used for    | Echo                                                                   |
| Acquisition | Find; optional altar craft                                             |
| Find route  | Resonant Chime loot entity inside an amethyst-geode cavern             |
| Find rarity | Rare world encounter; one guaranteed finished bell per unclaimed chime |
| Recipe      | 1 Echo Shard + 1 Bell + 2 Amethyst Shard → 1 Echo Bell                 |
| Use         | 1 consumed per new gated enchant/carrier; draft                        |
| Status      | Artifact proposal; category and carrier assignments stay as documented |

A small hanging chime sounds twice when approached, pointing toward a nearby geode chamber. Opening it yields a finished Echo Bell and leaves it depleted. The bell may also be assembled from existing adventure materials at an altar.

Propose it for Echo III only. Levels I–II remain artifact-free. Its theme is one strike sounding again; it does not alter the extra-strike share, current source breadth, recursion exclusions, or inward-hit backlash.

## A17 — Horizon Dial

| Field       | Proposal                                                               |
| ----------- | ---------------------------------------------------------------------- |
| Item ID     | aetherial:horizon_dial; not registered                                 |
| Used for    | Longreach                                                              |
| Acquisition | Find only                                                              |
| Find route  | Rare finished artifact in stronghold-library chest loot                |
| Find rarity | 6% per qualifying library chest, provisional                           |
| Recipe      | None; only the listed discovery/drop route                             |
| Use         | 1 consumed per new gated enchant/carrier; draft                        |
| Status      | Artifact proposal; category and carrier assignments stay as documented |

A tarnished dial hides among old maps and books. Its rings seem to shift the edge of the room when viewed from different sides. It can be reached and opened through ordinary exploration; Longreach is not needed to collect it.

Propose it for Longreach III only. Levels I–II remain artifact-free. The helmet's block-interaction range remains 5.5 / 6.5 / 7.5 blocks, without increased melee reach or new backlash.

## A18 — Clockwork Scarab

| Field       | Proposal                                                               |
| ----------- | ---------------------------------------------------------------------- |
| Item ID     | aetherial:clockwork_scarab; not registered                             |
| Used for    | Autoloader                                                             |
| Acquisition | Find; optional altar craft                                             |
| Find route  | Rare finished artifact in Trial Chamber chest loot                     |
| Find rarity | 8% per qualifying chamber chest, provisional                           |
| Recipe      | 1 Breeze Rod + 4 Copper Ingot + 4 Redstone Dust → 1 Clockwork Scarab   |
| Use         | 1 consumed per new gated enchant/carrier; draft                        |
| Status      | Artifact proposal; category and carrier assignments stay as documented |

A palm-sized copper scarab folds around a tiny charging mechanism. Trial Chamber treasure can contain a complete one. The alternate recipe uses existing components rather than adding a fourth special ingredient.

Propose it for Autoloader II only, where inventory charging frees the player's hands. Level I remains artifact-free. Normal ammunition payment, slower charge, Quick Charge interaction, and the two-extra-load budget stay unchanged; no backlash is added.

## A11 — Emberheart

| Field       | Proposal                                                               |
| ----------- | ---------------------------------------------------------------------- |
| Item ID     | aetherial:emberheart; not registered                                   |
| Used for    | Cinderline                                                             |
| Acquisition | Find only                                                              |
| Find route  | Rare drop from a player-credited large Magma Cube death                |
| Find rarity | Provisional 5% per eligible large Magma Cube death                     |
| Recipe      | None; only the listed discovery/drop route                             |
| Use         | 1 consumed per new gated enchant/carrier; draft                        |
| Status      | Artifact proposal; category and carrier assignments stay as documented |

A solid ember core sometimes remains after a large Magma Cube is defeated. Only the large phase rolls: medium and small split descendants cannot multiply the opportunities from that kill. The final artifact has no ordinary-material crafting substitute.

Require a Nether combat trip before opening lava fishing's resource route. The rod still fishes water normally. Existing lava loot, independent Double Hook catches, and Cinderline's no-backlash rule remain; rare-loot weights stay a separate balance parameter.

## A19 — Abyssal Iris

| Field       | Proposal                                                               |
| ----------- | ---------------------------------------------------------------------- |
| Item ID     | aetherial:abyssal_iris; not registered                                 |
| Used for    | Vision                                                                 |
| Acquisition | Find only                                                              |
| Find route  | Rare finished-artifact drop from a player-credited Guardian death      |
| Find rarity | 3% per eligible Guardian death, provisional                            |
| Recipe      | None; only the listed discovery/drop route                             |
| Use         | 1 consumed per new gated enchant/carrier; draft                        |
| Status      | Artifact proposal; category and carrier assignments stay as documented |

A glassy iris survives a Guardian's death, its center pale even in shadow. The source is ordinary Guardian combat, giving the find a renewable ocean route rather than relying on one finite boss encounter.

Propose it for Vision II only. Level I remains artifact-free. Underwater far-plane behavior, the 0.4 dark-vision floor, and the reviewed 1.5-second incoming-hit blackout stay as documented.

## A20 — Furnace Ember

| Field       | Proposal                                                               |
| ----------- | ---------------------------------------------------------------------- |
| Item ID     | aetherial:furnace_ember; not registered                                |
| Used for    | Auto-Smelt                                                             |
| Acquisition | Find only                                                              |
| Find route  | Rare finished-artifact drop from a player-credited Blaze death         |
| Find rarity | 5% per eligible Blaze death, provisional                               |
| Recipe      | None; only the listed discovery/drop route                             |
| Use         | 1 consumed per new gated enchant/carrier; draft                        |
| Status      | Artifact proposal; category and carrier assignments stay as documented |

An unusually dense ember remains after a Blaze is defeated. It is stored as a finished artifact, distinct from blaze rods and powder. Its glow suggests processing ore at the moment of harvesting.

Propose it for Auto-Smelt I. It pays for preparing the enchantment, not each ore cut; ore restrictions, Fortune quantity, furnace XP, Vein Mining compatibility, and existing mining-slip backlash remain unchanged.

## Loot entities and availability

The Drifting Reliquary, Silent Reliquary, Quiet Monolith, Buried Reliquary, Ancient Root, and Resonant Chime
are **new proposed world loot entities**, not existing mobs or registered blocks. Each is visible in its environment and has
one claimable reward. Empty relics remain visibly depleted. Breaking, reloading, or revisiting one cannot
refill it; two players cannot both claim the same reward.

Their named End, city, cavern, mineshaft, forest, and amethyst-geode placements are proposed discovery regions.
Generation frequency, exact placement, interaction range, and migration into existing explored chunks are
unsettled. These encounters must remain obtainable without already owning the enchantment they gate.
The sky relic explicitly permits ordinary building/climbing access; none requires an unacquired Rune.

Mob drops are renewable through eligible kills, including legitimate farms. Their rarity belongs in the
chance and combat-source tuning. Every artifact is findable, including the eight that can also be crafted.
Find-only means no crafting substitute; it does not mean a mob reward can be obtained only once per player.

## Farming and duplication interactions

- **Pilfer:** proposed artifact and special-ingredient mob rewards are actual-death-only. Pilfer's repeatable
  pre-death kill-table rolls do not award them. Ordinary Pilfer loot and repeatability remain unchanged.
- **The Risen:** a returned version of a previously killed mob does not create another artifact opportunity.
  This condition matters if a returned mob ever overlaps an artifact-drop source.
- **Magma Cube splitting:** only the large phase can roll Emberheart. Smaller descendants never roll.
- **Cinderline / Double Hook:** neither ordinary nor lava fishing gains artifact drops in this proposal.
  Two bobbers do not duplicate artifacts. Cinderline's rare ancient debris remains ordinary lava loot.
- **Rare mob pools:** one listed rare outcome at most per eligible death. Hunter's Prism/Seeker's Eye,
  Rebound Core/Forked Stormstone, and Stormglass/Storm Plume each share their source's pool.
- **Chests:** one loot-generation opportunity per qualifying chest; no repeated roll from reopening.
- **World relics:** one shared claim per persistent relic, not one reward each visit or each player.
- **Transfer:** shelf application, extraction, anvil merging where allowed, and transport do not duplicate
  artifacts or return ingredients. Fresh gated copies must pay the listed requirement.
- Existing ordinary ingredient farms remain allowed. The Soul Anchor and Essence Vessel deliberately use
  existing materials; this draft adds no retroactive restriction to their sources.

These are proposed artifact eligibility rules. Current loot, Pilfer, fishing, curses, and transfer code are
unchanged. The exclusions must be implemented explicitly if adopted.

## Optional Minecraft Aetherial-tier gates

These candidates concern artifact access only. Minecraft over-cap enchantments remain **Aetherial tier**,
not Aetherial enchantments, and remain outside the classification roster. No ceiling, effect, or existing
backlash is changed or newly confirmed here.

| Existing upgrade family          | Possible artifact reuse | Status                                             |
| -------------------------------- | ----------------------- | -------------------------------------------------- |
| Unbreaking above its vanilla cap | Nullstone               | Optional candidate; exact gated steps not selected |
| Protection above its vanilla cap | Still Hourglass         | Optional candidate; exact gated steps not selected |

No blanket gate for all vanilla upgrades is proposed. Other upgrade families can be added here later,
after their artifact purpose is clear.

## Integration and implementation

The [current inscription spec](../overview/16-inscription-choose-the-glyph-build-the-rite.md) generates glyph
prices from rarity and level. This artifact proposal adds explicit exceptions for the listed powers.
Non-gated entries keep their ordinary route. Phantom Mantle still consumes one physical elytra for its
original bond; Skybound Heart is a proposed additional binding ingredient, not a replacement.

Under the draft one-use model, prepared offerings must show the artifact before committing and consume it
only with a successful craft. Refusal consumes nothing; no completed power should be granted with its
artifact still refundable. This payment behavior depends on the unresolved consumption choice.
Current Ritual Storage supports four named reagent categories, so artifact auto-storage/preparation is not
already available. Manual pedestal offerings are the proposed starting route; storage expansion is separate.

Rune transport, the separate application block, artifact items/recipes, world loot entities, eligible death
rewards, and payment tracking all remain unimplemented. Ordinary Book access versus altar-only access stays
an independent review. No gameplay or resource changes are made by this document.

## Sprite reference

All 20 artifacts and three special ingredients have native 16×16, code-drawn sprites.
The [sprite reference](art/README.md) links every texture, the actual drawing generator, vanilla study,
and labeled previews. The [rune base preview](art/rune-base-preview.png) reproduces the stone from the
[user's reference](art/reference/rune-tablets.png), removes its icon/shadow, recolors it to calcite, and adds
a full-distance amethyst lightning vein with branches spreading to both sides. The reference's bevel and
shaded underside remain. The rune is the sole user-authorized 32×32 exception: stone uses doubled 16px
pixels, while veins and glyphs use individual 1px strokes. The glyph workspace remains 16×14.

Artwork is generated only through code for this project. Sprite creation does not implement item
registration, loot, recipes, Rune mechanics, or any gameplay requirement in this reference.

## Adding artifacts later

Append a stable artifact ID and an editable profile with: name, item ID, target enchantment and levels,
mandatory direct finished-item find route, find chance/frequency, optional craft recipe, consumption,
interactions, and status. Give any new special ingredient its own find source. Acquiring the artifact must
not require already owning the power it gates.
Reuse an existing artifact when its theme and progression fit; otherwise add a distinct one. Add or update
the requirement row beside the enchantment's existing backlash. Keep this file as the single artifact
reference even when chat reviews it in small groups.
