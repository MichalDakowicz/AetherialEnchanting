# Ritual identities and magical spectacle

[Overview](../OVERVIEW.md) · [Ritual rules](../overview/03-rituals-the-gui-decides-the-world-performs.md) · [Components](../overview/14-the-component-roster.md) · [Enchantments](../enchantment-review/CATALOG.md) · [Artifacts](../enchantment-review/04-artifacts.md)

**Status: native particle replacement, 2026-10-03.** Cellar `318b8fc3`: creative rituals that differ by task,
type, materials and artifacts. The follow-up asks for stronger, mostly particle-based magic: flames for
some enchantments and unusual power surges rather than ordinary lightning. The user rejected the GeckoLib
experiment and requested richer Minecraft particles with no purple component-to-altar flashes. The
[particle replacement](PARTICLE-IMPLEMENTATION.md) provides eight task scenes. The
[enchantment identities](ENCHANTMENT-EFFECTS.md) give all 84 shipped powers distinct particle motion,
including flame coils for Fire Aspect and a ward shell for Protection; mixed work cycles selected powers.
The [infusion finale](PARTICLE-FINALE.md) raises the item higher, draws successful energy into it and
returns it slowly to the altar after sealing. Failed and interrupted work dissipate without claiming success.
The [tier timing](TIER-TIMING.md) scales the full successful sequence from 2.6s for Standard to 6.4s for
Aetherial, 8.3s for over-level work and 12s for the six core powers.
The broader catalogue and recipe
tables remain design candidates; prices, risks and custody are unchanged. Duration now follows the
selected enchantment's importance.

The goal is to recognize a ritual from its movement before reading its name. Pulling a glyph out,
weaving one in, breaking a curse and awakening a relic should look like different acts. Individual powers
then give those acts their own character. More particles support that character; they do not define it.

## Current foundation

The [ritual rules](../overview/03-rituals-the-gui-decides-the-world-performs.md) remain authoritative:
the GUI chooses the work and shows its price and risks; the world performs it; progress and outcomes belong
to the server. Currency is paid at checkpoints. Interruption leaves already spent resources spent and
untaken resources available. Walking away or taking damage does not interrupt the work.

The current `RitualKind` contains six staged operations: extraction, over-cap extraction, curse removal,
inscription, the fourth enchanting offer, and repair. Enchantment-bearing rites use a frozen tier timing:
1.2s of Standard work, 3.6s of Aetherial work, 5s of over-level work and 8s of core work, followed by their
scaled infusion/return. Repair keeps 3s of work. Current presentation shares higher rising/spinning items,
task-specific particle work, and a server-reported finale. The visual return does not delay the result
past the selected work deadline.
The catalogue below proposes richer identities, not fourteen new gameplay operations.

Rune application at the standalone Rune Inscriber, artifact assembly and integrity refill already exist,
but adding a staged world performance to those actions would be separate implementation work. XP-to-essence
conversion and Tome refinement/crafting remain planned economy routes with unresolved recipes and rates.
The first three enchanting offers remain instant; the fourth already has a short ritual.

Preserve these rules throughout any later selection:

- Standard/Aetherial category, Book/Rune carrier, acquisition route and backlash remain separate axes.
  A dramatic flame, surge or soul effect does not add a gameplay risk.
- Artifacts retain their exact existing gates. Fresh gated preparation pays once; a prepared carrier's
  application or extraction transfers that investment without another artifact bill.
- The five Rune powers are prepared on Rune carriers at the altar and applied only at the standalone
  Rune Inscriber. A Book or direct altar inscription onto gear cannot bypass that route. Shelf application
  below describes Book-carried powers; a stored Rune must be retrieved for the Rune Inscriber.
- Phantom Mantle's original bond still needs a physical elytra as well as Skybound Heart. Its wear travels
  with the prepared Rune and bonded equipment.
- Repair restores the selected durability pool; integrity refill restores integrity. Neither visual
  promises the other. Fragility's repair prohibition remains in force.
- Rites use the player's actual qualifying components and offerings. No new cardinal directions,
  symmetrical floor plan, exact pedestal spacing or decoration requirements.
- Flames, roots, fragments, cages, shadows and surges are visual forms. They do not ignite blocks,
  damage entities, change weather, summon mobs or consume unlisted offerings.

## How a ritual gets its identity

Use these design fields when adding a candidate. They describe the experience, not a proposed code API.

| Field                  | What must be different or explicit                                                         |
| ---------------------- | ------------------------------------------------------------------------------------------ |
| Task                   | Create, transfer, separate, purge, deepen, restore, assemble or convert                    |
| Source and destination | Which real object supplies the substance and where the result goes                         |
| Material role          | Carrier, ordinary reagent, sacrificial repair material, progression Tome or final artifact |
| Motion                 | Write, peel, braid, compress, drain, stitch, orbit, pulse, refract or fold                 |
| Shape                  | Page, thread, crown, cage, vein, wings, lens, hourglass, roots or aperture                 |
| Rhythm                 | Continuous flow, alternating voices, repeated pulses, held silence or one release          |
| Resolution             | What visibly finishes, what remains on a failed roll, and how an interruption unwinds      |

An operation supplies the main verb; the chosen power supplies the motif; actual materials supply the
visible source. An artifact is the focal offering when one is genuinely being paid. A multi-enchantment
item displays only the glyphs involved in the selected work, so unrelated powers do not obscure the scene.

## Task catalogue

Names below are working titles. Existing operations get proposed scenes; existing instant actions get
possible staged variants; planned routes get sketches rather than approved recipes.

| ID / working title           | Task and type                                           | Actual inputs or proposed material basis                                                                                                        | Components / artifact role                                                   | Distinguishing action                                                                        | Status                                              |
| ---------------------------- | ------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------- | --------------------------------------------------- |
| R01 — Glyph Loom             | Fresh inscription or ordinary upgrade; creation         | Current rarity/level recipe: lapis, then amethyst/diamond where priced; Rune powers use Rune carriers, other powers use Books or supported gear | Pedestals; existing artifact gate when crossed                               | Separate reagent threads weave the selected glyph onto the target                            | Scene for existing inscription                      |
| R02 — Living Folio           | Apply a physical Book-carried library copy; transfer    | One prepared shelf Book and current transfer currency; no fresh inscription reagents                                                            | Actual source shelf; no second artifact; Runes go through R08                | A page-like glyph ribbon opens between shelf and target, then closes onto the target         | Scene for existing shelf application                |
| R03 — Unbinding Thread       | Ordinary extraction; separation                         | Current currency and blank carriers matching the selected enchantments                                                                          | Unbinding Stones; no artifact returned                                       | Selected glyphs peel away from the item into separate receiving carriers                     | Scene for existing extraction                       |
| R04 — Borrowed Crown         | Inscribe the next over-cap level; deepening             | Current incremental recipe, assigned Tome tier, essence and XP                                                                                  | Pedestals and sufficient Brazier reach; only already selected artifact gates | Fire builds a strained crown above the existing glyph, then compresses into one added level  | Scene for existing over-cap inscription             |
| R05 — Crown Sundering        | Extract one over-cap enchantment; risky separation      | Current extraction currency and matching blank carrier, spent only as current rules require                                                     | Unbinding Stone and sufficient Brazier reach                                 | A taut crown is drawn outward in sections, holding until the final roll                      | Scene for existing over-cap extraction              |
| R06 — Warded Severance       | Curse removal; containment, relocation or destruction   | Current essence/XP; blank Book or free shelf destination when selected                                                                          | Warding Obelisks; curses remain artifact-free                                | A ward cage confines the resisting glyph; the chosen destination determines its exit         | Scene for existing curse removal                    |
| R07 — Four-Voice Convergence | Curated otherwise-exclusive combination; reconciliation | Ordinary inscription recipe and currency; no extra convergence surcharge                                                                        | Four qualifying Pedestals; existing coexistence rules                        | Two opposing glyph paths meet through four alternating voices                                | Scene modifier for existing inscription             |
| R08 — Vein Impression        | Apply a prepared Rune; physical transfer                | Prepared Rune, supported gear and current transfer payment                                                                                      | Standalone Rune Inscriber; no room requirement or second artifact            | The tablet's vein brightens and its glyph presses into the equipment like a luminous imprint | Proposed staging of existing Rune application       |
| R09 — Brazier Wellspring     | Integrity refill; replenishment                         | Current essence payment; no added rare artifact or consumable                                                                                   | Existing Brazier qualification                                               | Liquid light enters a visible reservoir around the item, filling rather than rebuilding it   | Proposed staging of existing refill                 |
| R10 — Stitchwork             | Item or bonded-wing repair; restoration                 | Real repair materials or allowed sacrificial items; phantom membranes for wings; current essence price                                          | Nearby material Pedestals; no artifact fee                                   | Moving seams stitch the selected damaged surface shut                                        | Scene for existing repair                           |
| R11 — Sealed Constellation   | Fourth enchanting offer; discovery                      | Current lapis, essence and XP price                                                                                                             | Existing room power and Brazier rules                                        | A small constellation resolves into exactly the enchantments already shown in the offer      | Scene for existing two-second rite                  |
| R12 — Relic Awakening        | One of eight optional artifact recipes; assembly        | Exact recipe materials from the artifact reference                                                                                              | Real offering Pedestals; output is the selected artifact                     | Components assemble around one recognizable relic silhouette                                 | Proposed staging of existing artifact craft         |
| R13 — Essence Distillation   | XP into personal essence; conversion                    | XP; amethyst is a possible catalyst, not an approved extra cost                                                                                 | Altar; no rare artifact proposed for basic upkeep                            | Green motes separate into violet essence, visibly changing one resource into another         | Planned route; rate, materials and staging open     |
| R14 — Crystal Foliation      | Refine or craft progression Tomes; crystallization      | Book, working-name Tome crystal, tier-dependent rare materials and XP for the altar craft route                                                 | Altar; no new boss or find-only artifact gate                                | Crystal plates flatten into pages and bind around the book's spine                           | Planned routes; recipes, yields and tier costs open |

### R01 — Glyph Loom

**Open:** lapis releases small strokes. When actually priced, amethyst holds them in a suspended lattice
and diamond pins its corners. The target turns slowly enough for its outline to stay readable.

**Work:** each payment beat braids another part of the glyph. Offerings approach along different curves,
not a shared straight beam. A plain book opens; a Rune's existing amethyst vein carries the strokes; gear
receives them across the relevant surface. The chosen power changes the weave, as described below.

**Finish:** the completed glyph folds inward and leaves a brief readable afterimage on the target.
An interrupted weave unravels toward the missing source and fades. There is no new random failure roll.

### R02 — Living Folio

**Open:** one luminous page outline emerges from the actual source shelf and unfurls toward the altar.
It carries one selected glyph, making this visibly about a physical copy rather than creating knowledge.

**Work:** the ribbon wraps the target once, like turning a page through it. The power's motif travels
along the ribbon, but fresh lapis streams and artifact awakening are absent.

**Finish:** the page closes into the item as the real carrier is transferred. If interrupted before the
carrier moves, its page outline returns to the shelf. The effect never suggests a free extra copy remains.

### R03 — Unbinding Thread

**Open:** only selected enchantments light up. Each Unbinding Stone draws a thin seam away from the item.
The direction is outward from the target, so extraction is recognizable even without color.

**Work:** glyphs peel off like threads pulled from embroidered cloth. A batch gives each selected glyph
its own short lane and receiving-carrier outline; the lanes do not merge into one undifferentiated burst.

**Finish:** each glyph closes into its matching Book or Rune when extraction succeeds. A Phantom Mantle
extraction folds the wing outline into its Rune with its existing wear, not a new elytra. Interruption
lets unfinished threads relax onto the original item; blank carriers remain governed by current payment rules.

### R04 / R05 — Borrowed Crown and Crown Sundering

These share the fiction of borrowed power but perform opposite motions.

**Deepening:** the current glyph stays on the item. Braziers flare in successive tongues, lifting a
broken crown above it. The paid Tome opens as a spectral page fan. Incoming glyph strokes force one new
segment into alignment, and the crown compresses downward into the next level. Higher depth makes the
crown less settled and the fire more forceful, without inventing additional failure odds.

**Extraction:** the existing crown pulls upward and outward toward the Unbinding Stone. Its segments
stretch apart, then hold in tense silence while the final roll is pending. On success they close into
the receiving carrier. On failure they snap back onto the item; the receiving outline stays empty.
The unchanged item is clearly visible after the spent currency's trails have faded.

If a required component disappears, its strand goes slack and the crown unwinds: a distinct interruption
cue, separate from the sharp recoil of an actual failed extraction roll.

### R06 — Warded Severance

**Open:** Obelisks send low paths of light across the room, rising into a cage around the item. Inside,
the selected curse appears as a dark, thorned knot pulling against the bars.

**Work:** successive ward pulses force the knot away from the item. Different curses can resist in
different shapes: Burden hangs down like a weight; Dusk crosses between light and shadow; The Risen
produces incomplete silhouettes that never become entities. These are scene ideas, not curse-effect changes.

**Three successful endings:** a book destination rolls the knot into a sealed page; a shelf destination
sends it along the actual shelf path; destruction collapses the knot inside the cage into fading ash.
The destination is already chosen in the GUI, never selected by an animation or a new player gesture.

**Failure:** the knot recoils onto the intact item. Only an actual server-reported permanent lock gets
a hard closing knot and a low final toll. An ordinary failure gets no lock symbol; when locks are disabled,
the scene cannot pretend that one occurred. Interruption opens the cage and dissolves its unfinished bindings.

### R07 — Four-Voice Convergence

**Open:** two distinct glyph outlines hold opposite arcs around the item. Four qualifying Pedestals
answer in sequence with four audible notes and four visible paths, wherever the player placed them.

**Work:** the arcs cross without becoming one glyph. At each crossing, one of the four paths holds them
apart. Real reagent sources still supply their paid materials; convergence-only participants show light,
not invented consumable offerings.

**Finish:** both outlines settle onto the target and remain separately legible for one beat. This is an
inscription variation with the existing ordinary price and curated compatibility list, not a new gambling rite.

### R08 — Vein Impression

**Open:** the prepared Rune remains recognizable as its calcite tablet. Light travels along its amethyst
vein and gathers in the selected glyph while the gear's receiving surface becomes outlined.

**Work:** a flat impression advances from tablet toward item in several aligned layers. Phantom Mantle
adds folded wing traces; Stasis arrests one layer in midair; Soulbound winds its impression into a knot.

**Finish:** the impression sinks into the gear exactly when the prepared Rune is consumed. Its physical
power transfers once. A staged variant would need defined input custody and interruption handling;
this sketch does not change the current instant transaction or add an altar-room requirement.

### R09 — Brazier Wellspring

**Open:** the item's existing integrity pool appears as a hollow, segmented outline. Braziers release
low, heavy streams of liquid light instead of tall tongues of upgrade fire.

**Work:** light pours upward into that outline, filling its missing portion. Its edges become steadier
as it fills. The enchantment glyph and level remain unchanged; no crack in physical durability is stitched.

**Finish:** the outline briefly shows the actual restored fraction, then drains visually into the item.
A staged variant must define payment and credited refill together; its scene cannot award integrity ahead
of the server's result. No Nullstone, Essence Vessel or other rare find becomes a basic maintenance fee.

### R10 — Stitchwork

**Open:** only the selected repair pool is outlined. Equipment shows surface seams; a Phantom Mantle
wing repair shows two torn wing panels while leaving the chestplate's own damage untouched.

**Work:** actual pedestal materials contribute their own shape: metal gives bright rivet-like stitches,
leather gives flexible lacing, and membranes mend the wing outline with pale overlapping patches.
Sacrificial-item repair contributes a temporary donor outline, not the donor's enchantments.

**Finish:** the seams close only as far as the previewed partial or full repair. A wing's remaining holes
stay visible after partial repair. Materials keep their existing successful-completion consumption;
no new repair roll, enchantment transfer, integrity refill or bypass of Fragility is implied.

### R11 — Sealed Constellation

**Open:** a compact group of bright points appears above the item. Lapis sends a quick blue sweep
through them. This stays short enough to fit the current two-second operation.

**Work:** the points connect into the exact glyphs listed in the fourth offer. If that offer contains
an over-cap raise, one small Brazier flame draws a crown around that glyph only.

**Finish:** the constellation drops into the target in one crisp release. No mid-ritual reroll, hidden
enchantment or extra failure is added. The other three offers retain their existing instant behavior.

### R12 — Relic Awakening

**Open:** each actual ingredient contributes a piece of the selected artifact's outline. The emerging
silhouette differs by recipe: lens, anchor, vessel, spindle, chalice, stormglass, bell or scarab.

**Work:** follow the recipe-specific assembly below. An artifact's own materials do the work; ordinary
lapis inscription threads are absent unless a future recipe explicitly requires lapis.

**Finish:** the outline becomes the single real artifact in the existing output destination. A proposed
staged version must define reservation and final consumption before implementation. Find-only artifacts
do not receive substitute recipes, and finding an artifact remains a complete alternative to crafting it.

### R13 / R14 — Future economy rites

**Essence Distillation:** green XP motes rise in broad arcs, separate through a suspended amethyst-like
lattice, then return as violet light toward the commissioning player's essence display. The two flows
are visibly distinct; the scene never represents the personal bank as a shared altar tank. Basic conversion
must remain reachable without a rare artifact. Rates and any catalyst consumption remain open.

**Crystal Foliation:** Tome crystal splits into thin, translucent plates. The plates flatten into pages,
orbit a real ordinary book, then bind around its spine. Tier I uses a simple page fan, II nested fans,
III a complete crystalline codex outline. These differences describe ambition, not settled crystal counts,
item names or XP prices. All three tiers retain loot, crystal-refinement and XP-craft routes; this sketch
does not merge the open refinement recipe into a free version of XP crafting.

## Power signatures and artifact focus

The table covers all 24 reviewed Aetherial enchantments and all 20 existing final artifacts.
Gate levels are repeated for orientation; [the artifact reference](../enchantment-review/04-artifacts.md)
owns their requirements. Below a gate, or during a paid carrier's transfer/extraction, the power can use
its motif without displaying a nonexistent artifact offering or charging another one.

| Power          | Existing artifact / first-entry gate                      | Proposed shape and action                                                                                                                 |
| -------------- | --------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------- |
| Phantom Mantle | Skybound Heart / I; original bond also consumes an elytra | The elytra unfolds into two broad luminous wings; the heart's pulse draws each wing root into the chestplate or prepared Rune             |
| Stasis         | Still Hourglass / I–III                                   | A ring of falling grains stops halfway down; two rings turn in opposite directions until one held beat releases them                      |
| Aim Assist     | Hunter's Prism / I–III                                    | Several wandering rays refract through one lens into a single aligned path and a tiny target glyph                                        |
| Soulbound      | Soul Anchor / I                                           | Pale chains descend toward an imagined depth, reverse, and knot tightly around the item's glyph without attaching to a real player entity |
| Ricochet       | Rebound Core / I–III                                      | A bright bead rebounds between three short-lived planes; the last rebound collapses into the target                                       |
| Renewal        | Essence Vessel / I–III                                    | A small reservoir wells up inside an open glyph, sending slow recurring pulses through its outline before it seals                        |
| Grounding      | Nullstone / IV only                                       | Erratic charge paths are drawn downward into still concentric lines; the scene ends with deliberate quiet rather than a burst             |
| Vein Mining    | Deepcore Geode / I–III                                    | A floating geode outline opens; branching mineral veins connect fragment outlines and converge along the tool's working edge              |
| Timber         | Verdant Spindle / V only                                  | One trunk-like filament grows upward and forks into a tall canopy, then winds down onto the axe                                           |
| Siphon         | Crimson Chalice / III only                                | Red light beads rise against gravity into a chalice outline, spill inward, and pulse through the weapon glyph                             |
| Arcing         | Forked Stormstone / III only                              | Forked paths charge between actual sources and the weapon in staggered surges; each fork disappears before the next pulse                 |
| Pilfer         | Usurper's Coin / III only                                 | The coin outline spins edge-on, casting displaced item-shaped shadows that fold into a single grasping glyph                              |
| Airborn        | Stormglass / II–IV only                                   | A translucent dome lifts above the boots; curved wind ribbons rise under it and leave a hovering open ring                                |
| Pearlshot      | Rift Pearl / I                                            | Two offset apertures fold through each other; a pearl-shaped trace crosses their narrow throat into the weapon                            |
| Echo           | Echo Bell / III only                                      | One sharp pulse becomes successive delayed rings, each smaller and nearer the weapon; the last ring meets its origin                      |
| Harvester      | Verdant Spindle / III only                                | Low root lines spread into an orderly field of tiny crop outlines, then gather inward along the hoe                                       |
| Longreach      | Horizon Dial / III only                                   | The dial draws a long horizontal horizon; its far end folds back toward the helmet so distance visibly contracts                          |
| Suspend        | None; all levels artifact-free                            | Falling motes stop in a loose hanging arc above the target, then settle gently into the glyph without a storm or crown                    |
| Autoloader     | Clockwork Scarab / II only                                | Copper-like segments click into a small rotating mechanism; a visual bolt follows one closed feed path into the crossbow                  |
| Cinderline     | Emberheart / I                                            | A dark molten-looking basin hangs in the air; a fiery fishing-line trace sinks into it and reels one ember into the rod                   |
| Vision         | Abyssal Iris / II only                                    | A concentric eye opens through layers of drifting murk; a narrow clear cone rotates once before folding into the helmet                   |
| Auto-Smelt     | Furnace Ember / I                                         | Ore-shaped shadows pass through a tight furnace mouth and emerge as bright ingot-like strokes along the tool                              |
| Double Hook    | None; all levels artifact-free                            | One line separates into two moving loops and closes as two distinct hooks; no artifact or guaranteed gameplay proc is suggested           |
| Recall         | None; all levels artifact-free                            | A curved arrow trace leaves the target, turns outside a loose ring, and returns along a different path to the same glyph                  |

### Wing binding, held time and soul knots

These are three different ceremonies even though they prepare core Rune powers.

- **Wing binding** is broad and horizontal. The heart pulses, the supplied elytra outline opens, and
  two wing roots latch onto the receiving glyph in sequence. The last beat folds both wings into the
  carrier. A prepared Rune's later application shows only the unfold-and-imprint motion; it does not
  conjure another heart or pristine elytra. Extraction reverses the fold and preserves paid wing wear.
- **Held time** is defined by stillness. Grains first fall, then stop; the rings continue turning while
  grains hang motionless. A muted held note resolves as every grain advances together into the Rune.
  It never freezes real entities or promises a successful future Stasis trigger.
- **Soul knots** travel vertically. Chains reach downward, return carrying pale light, and tighten into
  one persistent-looking knot for the final beat. Use a single deep chime, not a wing rush or time tick.
  No summoned spirit, player-health payment or newly required owner binding is introduced.

### Flame rites: different fire for different work

- **Auto-Smelt** is a compact forge. Amber seams crawl across mineral silhouettes; a narrow furnace
  mouth breathes inward; the finish is a brief outward shower of square sparks. Heat performs processing.
- **Cinderline** is a slow ember tide. A bowl of dark-red particles rolls upward, the line sinks below
  its rim, and an ember travels back along the taut line. Heat performs retrieval, not forging.
- **Borrowed Crown** is unstable, tall fire. Uneven tongues rise from actual Braziers, stretch toward
  the crown and fold sharply into the glyph. Depth increases strain; it does not make every inscription burn.
- **Fire-themed vanilla glyphs** can have smaller purpose-specific forms: Flame draws a thin burning
  arrow path, Fire Aspect traces the weapon edge, and Fire Protection closes a cool inner shell beneath
  an outward-moving ember layer. These are scene candidates using the existing generated recipe.

No fire block, lava block or ordinary lightning entity is part of these scenes. Their glow is an authored
visual; dynamic world lighting or shader bloom is not required to recognize them.

### Surge rites: charge, then release

Arcing should feel like a charged room discharging through a chosen circuit. Small sparks crawl along
two or three actual source paths, pause near the item, then form jagged forks for a brief surge. Paths
alternate rather than strobing the whole screen. A rising dry crackle stops just before each release.

Airborn uses smooth wind ribbons and a lifting dome instead of forks. Ricochet uses discrete beads
and impacts instead of electricity. Echo uses expanding delayed rings instead of repeated lightning.
Their related energy themes never collapse into one generic lightning animation.

If no artifact is owed for this step, use the power's glyph as the focus. A missing Forked Stormstone
must not appear as a physical offering, and no surge creates an artifact requirement below Arcing III.

### Quiet rites need equal identity

Grounding begins noisy and ends still: branches become straight, motes descend, and sound drains away.
Renewal begins hollow and ends rhythmic: a reservoir fills and sends gentle outward pulses. Vision begins
obscured and ends clear: haze parts around an iris. These are strong transformations with restrained finales,
not weaker copies of an explosive ritual.

### Standard glyphs can have distinct small scenes

These Book-carried powers keep their existing altar access and artifact-free preparation. Their scale can
be smaller without sharing one anonymous glyph shower. Each motif fits inside Glyph Loom or Living Folio;
none introduces new effects, materials, backlash or promotion to an Aetherial category.

| Standard power | Proposed motif                                                                                                           |
| -------------- | ------------------------------------------------------------------------------------------------------------------------ |
| Windbreaker    | Parallel wind ribbons comb smoothly across a usable wing outline, then converge into its glyph                           |
| Pullback       | One bowstring-shaped arc stretches slowly, holds, then releases a single taut stroke into the bow                        |
| Rocketeer      | A brief upward plume climbs behind a folded wing trace; it suggests launch without consuming a rocket during preparation |
| Bubblestream   | A single arrow trace passes through several translucent bubbles while retaining one clean straight path                  |
| Replanter      | A tiny seed-shaped mote drops into a low root outline; one new shoot closes into the target's glyph                      |
| Wrangler       | A broad loop tightens and pulls one distant light bead inward along a fishing-line trace                                 |
| Landmark       | A dotted trajectory draws itself outward and marks its endpoint before folding back into the weapon                      |
| Highstep       | Two low ledge outlines rise in sequence beneath boot traces and flatten into the soles                                   |
| Climber        | A short vertical ladder of light advances upward beside the boots one rung at a time                                     |
| Furrow         | Small ground-like tiles turn over in a compact ordered patch, then fold into the hoe                                     |

Curse inscription can use inward versions of the same knots that Warded Severance pulls outward:
Fragility closes fine cracks over a surface; Slippery Hands loosens a grip-shaped loop; The Risen folds an
incomplete shadow into the glyph; Volatility compresses a trembling ember; Burden hangs a heavy low knot;
Overreach pushes a second stroke past the first; Dusk turns half the glyph into shadow. All seven remain
Standard, Book-carried, artifact-free and without instability backlash. Their normal curse drawbacks
do not become new ritual failure rolls.

## Materials as more than a recolored particle

Existing materials already supply different visual jobs. Lapis contributes glyph strokes; amethyst
refracts and holds patterns; diamond fixes sharp corners; a Tome contributes pages from accumulated
knowledge; a blank carrier receives substance; repair materials rebuild a surface. Represent the real
offering only while it exists or is reserved, and its paid fraction only when actually consumed.

If later recipe design adds thematic variants, the following are **possible ingredients**, not approved
requirements, counts, substitutes or extra fees. Generic registered-enchantment support must remain available.

| Family        | Possible future material direction                            | Ritual job                                                      | Constraint to preserve                                                                         |
| ------------- | ------------------------------------------------------------- | --------------------------------------------------------------- | ---------------------------------------------------------------------------------------------- |
| Forge / flame | Blaze powder, magma cream or coal                             | Fuel an inward forge breath or maintain an ember tide           | Never replace find-only Furnace Ember or Emberheart with ordinary crafting supplies            |
| Wind / surge  | Copper or redstone; Breeze Rod where its source fits          | Form conductive paths or a visible wind channel                 | Forked Stormstone remains find-only; Storm Plume retains its existing separate discovery role  |
| Tide / sight  | Prismarine or glass                                           | Part murk, refract a lens or form a water-like shell            | Abyssal Iris retains its existing Vision II gate; visual water never fills the room            |
| Growth        | Seeds, saplings, moss or existing Heartwood Resin             | Distinguish a low cultivated field from a tall branching canopy | Timber V and Harvester III retain their shared Verdant Spindle gate; no mandatory new artifact |
| Echo / soul   | Echo Shard, soul sand or Ghast Tear where already appropriate | Hold a delayed pulse or tighten a descending knot               | Do not spend health, summon mobs or silently rewrite Soul Anchor's recipe                      |
| Frost / ward  | Snow or packed ice                                            | Grow faceted frost outward, then close a protective surface     | Cosmetic cold does not freeze water or create a new ritual risk                                |
| Reach / rift  | Ender Pearl or chorus-themed materials                        | Stretch distance or fold two apertures together                 | Do not turn a Rift Pearl or Horizon Dial into an ordinary ingredient substitute                |

Choose whether thematic ingredients replace part of the common recipe, add optional variants, or remain
visual associations before changing any costs. Prices, auto-preparation and the four current Ritual Storage
categories are separate design work; this catalogue does not assume these candidate items fit existing storage.

## Eight artifact assembly scenes

Recipes below repeat the implemented alternatives exactly. They are **assembly inputs**, not additional
enchantment-preparation costs. The artifact reference remains the recipe authority. A staged assembly scene
would be new presentation and transaction work; the current recipe and output stay unchanged for now.

| Artifact         | Current optional recipe → one artifact                | Proposed assembly                                                                                                                     |
| ---------------- | ----------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------- |
| Hunter's Prism   | 1 Seeker's Eye + 1 Spyglass + 2 Amethyst Shards       | The spyglass outline telescopes open; two crystalline planes close around the eye; wandering rays become one focused beam             |
| Soul Anchor      | 1 Totem of Undying + 1 Echo Shard + 4 Soul Sand       | Four pale streams descend through a totem outline; the shard catches their delayed echoes; returning strands knot into an anchor      |
| Essence Vessel   | 1 Heart of the Sea + 1 Ghast Tear + 4 Amethyst Shards | Four facets form an empty bowl around a floating heart; the tear descends through it, leaving a contained luminous reservoir          |
| Verdant Spindle  | 1 Heartwood Resin + 2 Amethyst Shards + 2 Gold Ingots | Resin stretches into a turning thread; paired gold outlines form its ends; crystalline teeth comb the thread into the spindle         |
| Crimson Chalice  | 1 Ghast Tear + 2 Gold Ingots + 4 Nether Wart          | Two gold crescents form the cup; four red streams climb into it; the suspended tear sends one slow pulse through the finished chalice |
| Stormglass       | 1 Storm Plume + 2 Glass + 2 Amethyst Shards           | The plume whips a small vortex; two glass planes enclose it; amethyst fixes its edges while the storm keeps turning inside            |
| Echo Bell        | 1 Echo Shard + 1 Bell + 2 Amethyst Shards             | The bell outline sounds once; the shard answers late; two crystal paths catch the answering ring and fold it into the bell's rim      |
| Clockwork Scarab | 1 Breeze Rod + 4 Copper Ingots + 4 Redstone Dust      | Copper segments assemble around a turning axle; four red traces close one circuit; the scarab folds its legs with a mechanical click  |

Skybound Heart, Still Hourglass, Rebound Core, Nullstone, Deepcore Geode, Forked Stormstone, Usurper's Coin,
Rift Pearl, Horizon Dial, Emberheart, Abyssal Iris and Furnace Ember remain find-only. Giving them memorable
awakening scenes during paid preparation does not create twelve new crafting recipes or alter their find routes.

## Making spectacle readable

Build each scene from three layers: a recognizable silhouette, moving traces that show the work, and a
brief finish. A dense cloud alone hides all three. Save the biggest emission for one legible beat; the
rest of the scene should lead the eye toward the real item. The current implementation keeps emission local.

- **Open / work / release** are visual phases within an operation's existing duration. They do not insert
  new payments or additional mandatory waiting. Repeated maintenance should stay brisk even if rare
  first preparations eventually receive a longer ceremony; that timing choice is still open.
- **Material cues survive reduced particles.** The wing span, ward halos, flame tongues, held grains and
  Rune impression should remain recognizable when decorative sparks are reduced. Native particles obey
  the user's particle setting; minimal-particle legibility still needs client review.
- **Shape and rhythm carry meaning alongside color.** Upward flame, forked charge, closing cage and
  returning thread remain different for players who cannot distinguish their hues. Retain action-bar
  outcome/refusal text; sound and color are supporting channels.
- **Keep the item and exits visible.** Effects fill the altar's immediate working space without component
  lines, camera engulfment or forced camera movement.
- **Keep presentation truthful.** Local effects never invent physical offerings or change obstruction,
  range, qualification and payment rules. Component-to-altar trails are removed by the latest request.
- **Strong flashes stay local and brief.** Avoid repeated full-screen white flashes and continuous
  strobing. A reduced-effects option should lower clutter and remove flash peaks while preserving the act.
- **Late viewers see the current act.** A player arriving halfway through sees the current weave, cage
  or crown, not a replay of already consumed offerings. Restart/interruption follows the existing lifecycle.
- **Presentation follows the reported outcome.** Only risky over-cap extraction and curse removal use
  their existing failure outcomes. Failed rolls, interruptions and permanent curse locks get different endings.
  No visual can decide success or suggest that a deterministic operation secretly rolled against the player.

Existing artifact and Rune art supplies the silhouettes. Any additional project artwork must follow the
repository's deterministic code-only workflow and native-resolution rules. The first implementation uses
five native 16x16 particle sprites generated from code, together with selected vanilla particle families.

## Selection and later review

The initial visual slice includes Glyph Loom, Living Folio, Unbinding Thread, Borrowed Crown, Crown
Sundering, Warded Severance, Stitchwork and Sealed Constellation, plus Forge Breath, Arcing's surge and
Phantom Mantle's wing binding, plus time, soul, growth, cold and Echo signatures. The
[animated particle motion study](art/particle-motion-study.gif) uses the actual emission planner and
approximated vanilla physics; Minecraft rendering remains unverified. Four-Voice Convergence,
staged Rune application, refill, artifact assembly and new economy routes remain pending.

Before expanding beyond this slice, choose:

1. Which working titles and scene identities to keep, merge or replace.
2. Whether first-time artifact preparation gets more ceremony than repeated work, and whether that changes duration.
3. Whether thematic materials remain visual associations or become recipe changes; if recipes change, exact items,
   counts, prices and storage behavior must be agreed separately.
4. Whether to stage currently instant Rune application, integrity refill or artifact assembly, including custody,
   interruption behavior and when each real input/output moves.
5. Exact future Tome recipes/yields and XP-to-essence conversion rates, with economy checks before adding rewards.
6. What reduced-effects controls and default effect density should be reviewed in the rendered client.

The implementation notes record build, unit, gametest and deterministic sprite validation. These checks do not
prove Minecraft visual quality, performance or rendered-client behavior; the client review remains open.
