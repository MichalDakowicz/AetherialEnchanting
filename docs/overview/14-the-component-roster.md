[← Overview](../OVERVIEW.md)

## 14. The component roster

Nine physical block types including the altar: five operation-component types, two standalone storage types and
the conditional Magician's Desk. The free ambience role comes from a tag rather than a bespoke block.

### Core

| Block | Role |
| --- | --- |
| **Aetherial Altar** | ritual surface and library search; room center and home of the floating worked item |

### Operation components — each unlocks a capability

| Block | Unlocks | Scales with count | Ritual role |
| --- | --- | --- | --- |
| **Unbinding Stone** | extraction | how many enchantments come off per ritual | the item's glyphs unravel and stream away to the altar |
| **Pedestal** | inscription — holds one reagent stack for a chosen glyph | one distinct reagent stack per pedestal | holds the offering; light travels pedestal → altar |
| **Aetherial Shelf** | the library | **16 single-enchantment book slots** (provisional; see still-open 13) | pages turn, glyphs fly to the altar |
| **Brazier** | over-cap injection **and integrity refill** | **how far past the cap you can reach**, and refill rate and essence efficiency | flares on backlash risk, the fire worsening the deeper you push; pours liquid light onto the item when refilling |
| **Warding Obelisk** | curse purging | purge odds, and **cuts the permanent-lock chance** | forms a cage of light around the altar during a purge |

**Extraction and inscription are separate blocks.** The Unbinding Stone takes an enchantment *off*; Pedestals
offer reagents to create a selected enchantment *on* the item or book in the altar. A stored library copy can
still be transferred without fresh reagents. Section 16 specifies the completed application flow.

### Standalone storage inventories

**Book Storage** currently has four ordinary-book slots. Its right-click screen opens without an altar; nearby
altars draw blank books for extraction and shelf filing. The four-slot layout is provisional (still-open 13).

**Ritual Storage** currently has four slots each for lapis, amethyst, diamond and Tome (16 total). Its
right-click screen also opens without an altar; nearby altars draw reagents for rituals. This layout is
provisional (still-open 13).

These three blocks have separate physical-inventory screens, not altar menus. The Book Storage and Ritual
Storage screens open without an altar. A shelf's screen opens only while an altar is within the shelf's
8-block component range; the altar's library search indexes the connected shelves, and filing directly
through a shelf targets that shelf. The 16 shelf slots are also provisional (still-open 13).

### Physical presentation — 2026-09-30

The user's material direction is Minecraft geodes: calcite, smooth basalt and amethyst, with original native
16×16 textures. Added motifs use even pixel dimensions and the midpoint between pixels 7 and 8; no single-pixel
ornaments or diamonds. The shelf and Book Storage are wooden furniture with amethyst patches. The Brazier has
a netherrack patch beneath its fire. The altar is a broad table with separated supports rather than another
pillar.

Ritual Storage is an open-topped bin. Offerings rise through the opening when sent to pedestals. Its front
faces the player on placement and displays one adaptive drawer field per occupied reagent type, each with
the real item sprite and total stored count. Empty types disappear; additional types add fields. Counts include
reserved offerings until they leave the physical inventory on landing. The current four reagent categories
remain accepted for now; future recipe changes will expand that roster, and the display layout must support
more than four types without a fixed field limit.

These graphics remain provisional; their code generator and offline previews live in the repository.

### Block crafting costs — revised 2026-09-30

Block recipes use smooth basalt instead of polished deepslate. The altar carries the largest increase: four
diamonds alongside an enchanting table, one amethyst block, two smooth basalt and one calcite. Other blocks
gain smaller material costs; the wooden shelf uses five books and the Brazier includes its netherrack fire bed.
Pedestals still craft in pairs. Current per-craft ingredients are recorded in
[the recipe/support plan](../RECIPE-AND-SUPPORT-TEXTURE-PLAN.md), with exact crafting patterns in the recipe JSONs.
The guide's Crafting chapter follows these costs. Balance remains provisional.

### Conditional component — the Magician's Desk

| Block | Qualification | Contribution |
| --- | --- | --- |
| **Magician's Desk** | Inside the altar radius and linked as the job site of a living, employed Magician | Makes the Magician available to rituals assigned to require him; the per-ritual mapping remains open |

**Integrity refill rides on the Brazier** rather than having a block of its own. A drafted Essence Font was cut:
refilling is upkeep, and gating upkeep behind a block a player might not have built risks stranding them with a
nearly unusable item and no way to fix it. The Brazier avoids that in the normal case by construction — anyone
holding an over-capped item necessarily built Braziers to make it, so the block is already there. It is also
thematically tight: the thing that lets you go deeper is the thing that maintains what you made.

That guarantee is only airtight because **everything that can drain integrity also requires a Brazier** — see
the end of this section.

### The two ideas the roster is built around

**Brazier count gates over-cap depth.** Sharpness VIII is not unlocked by a recipe — it is unlocked by a
visibly bigger, hotter room. **The room is the progression**, which is what makes the whole free-placement
design pay for itself. A player's power is legible from the doorway.

**This is now built**, as `UpgradeVerdict.NEEDS_MORE_BRAZIERS`. The reach is `RoomSurvey.steps(BRAZIER)` — the
power curve already in `StructureCurve`, so at the provisional exponent one Brazier reaches one level past the
cap, four reach two and nine reach three. **It is a second, separate rule from the Brazier presence gate below,
not a stronger form of it**, and the two disagree exactly where it matters: a Brazier walled in on every side is
still *present*, so it still satisfies "anything that can backlash needs a Brazier" — it is somewhere to refill
integrity — while contributing too little to the curve to reach even one level. That player owns the Brazier
they would otherwise be told to build, so they are told about their walls instead. Presence is asked first,
because a room with none at all should hear the simpler sentence. **Measured against the level being created**,
like the presence rule, since this operation is what makes an at-cap enchantment deeper.

The altar's panel carries it too: a Brazier row gains a line reading **`over-cap reach +N`**, because the curve
diminishes and no player is going to derive "four reach two" from a tally. A walled-in Brazier reading `+0`
beside a count of `1` is the whole obstruction lesson in one line.

**Warding Obelisk count cuts the permanent-curse-lock chance.** The harshest mechanic in the mod (section 6)
becomes answerable by investment rather than by luck. A player who fears it can build against it.

### Storage capacity is linear — the one exception to diminishing returns

**Each Aetherial Shelf currently has 16 real single-enchantment book slots.** Want more capacity, place more
shelves; the exact per-shelf capacity remains provisional (still-open 13).

**Literally holds them** — each shelf is the block its own enchanted books are in. The altar indexes those
physical slots rather than keeping a duplicate library, which is why breaking an altar costs a player nothing.

This deliberately breaks the global diminishing-returns rule from section 2, and the distinction is the point:

- **Power diminishes** — the tenth Brazier should be worth less than the second, or rooms become an arms race.
- **Storage is linear** — a player must be able to count shelves and know their capacity, exactly as they can
  with chests. Diminishing storage would be incomprehensible and would make a large library feel broken.

It also gives the best-looking outcome: a big library genuinely *is* a wall of shelves, rather than three
shelves quietly doing all the work.

**And shelves are never dimmed.** Obstruction has no effect on capacity at all: a shelf walled in on every side
holds exactly as many books as one standing in the open. A shelf always stores the same amount, which is the
whole reason a player can count them — a library that shrank because a torch was placed near it would be the
incomprehensible storage this section rules out, and "your library got smaller and some books are now
inaccessible" has no reading anybody would accept. Section 2's dimming rule is about what a component
contributes to power, and storage is not that kind of quantity; the blanket wording there has been corrected
rather than excepted.

⚠ **This means the aggregation code has two curve types, not one.** Whatever computes structure contribution
must treat capacity and power differently — worth knowing before it is written, not after. Capacity is
**counted, not weighed**: the obstruction weights never enter it.

### The Magician's Desk is a conditional component, not a standalone one

The Desk by itself contributes **nothing**. It supplies the room's Magician component only while it is the job
site of a living, employed Magician. The linked Desk must be inside the altar radius; his bed may be elsewhere,
and his momentary physical position does not determine whether the room gets the contribution. Death,
zombification, profession loss, or loss of the job-site link removes it. This gives the player a reason to house a
villager as part of the enchanting room without making furniture alone unlock a capability. Only rituals later
assigned to require a Magician use this component; that mapping remains open. Whether losing the contribution
should warn the player is also open.

### The free tier is a tag, not a block

Cheap decorative components are handled by an **item/block tag** rather than a bespoke block: **amethyst block,
budding amethyst and amethyst clusters**, plus vanilla candles and lanterns. Each contributes a little.

Amethyst earns this on flavour — it is already the game's own magical-looking mineral, it is renewable through
budding amethyst, and geodes become a reason to go and look for something.

**What it contributes is the process, not the power.** Every operation component above grants a capability and
scales it; the cheap tier grants none. What it does instead is make the rituals you can already perform go
better — **faster, cheaper, and with whatever quirks refine the process** — so a beautiful room is rewarded
without ever becoming a requirement, and a player who has not decorated is slower rather than blocked.

That separation is load-bearing rather than tidy: **a hall of candles must never stand in for a Brazier.** If
ambience fed the same pool as the operation components, the progression this section is built on — build the
thing that does the job — would be buyable with decoration. It is on the same diminishing curve as power and is
dimmed the same way, for the same reasons; only what it feeds is different.

The tag ships as `aetherial:components/ambience`: the amethyst block, budding amethyst and every cluster stage
including the three buds, plus vanilla's own `#minecraft:candles` and `#minecraft:lanterns` so every dyed candle
is covered without listing them. What each member is *worth* is still question 15.

Two things this buys for free:

- **Big rooms become affordable.** Filling a hall no longer means placing expensive functional blocks nobody
  needs. That was the original reason a cheap tier existed at all.
- **Decoration a player already placed starts counting.** Nothing is wasted, and no new block has to be
  learned.

A custom candle/sconce block was drafted and then dropped: amethyst does the same job, is already in the game,
and is better themed.

### Anything that can backlash needs a Brazier to create or apply

**Integrity refill is gated behind the Brazier, and so is everything that drains integrity.** That symmetry is
a rule, not a coincidence, and it is what makes the gating safe.

The obvious case is over-cap injection, which requires a Brazier already. The case that needed stating is the
other one: whether one of this mod's own enchantments backlashes at normal levels is **declared per
enchantment** (section 9), so some are dangerous at level I with no over-cap involved.

**Those enchantments also require a Brazier to create or apply.** Without that rule a player could pick up a
base-level backlashing enchantment — from a Pedestal, from loot, from the magician — while owning no Brazier,
and end up with a draining integrity bar and no way to refill it.

With it, "anyone holding an item that drains integrity has a Brazier" is **true by construction**, which is the
only kind of guarantee worth relying on. It also reads correctly in fiction: you need the fire to bind
something that can turn on you.

The side effect, accepted: base-level dangerous enchantments become mid-game rather than early, because the
Brazier is.

### Loot is a deliberate exception, and it is the mod's teaser

The Brazier rule governs what a player **makes**. **Looted and traded gear is exempt** — it can carry
base-level backlashing enchantments, and a player who has never built anything can find one.

That item will run its integrity down and become hardly usable. **This is the intended outcome, not the gap the
rule was written to close.** It is the best onboarding the mod has:

- The player finds something strong and strange, with a colour and a second bar they have never seen.
- It is excellent for a while.
- It fades, and the tooltip tells them exactly why and what would fix it.
- They now know what the altar is *for*, before they ever build one — which is the problem
  operation-gating created in the first place (section 2).

Two properties keep this generous rather than cruel, and both are requirements:

- **Nothing is destroyed.** The item goes hardly usable, never broken (section 8). Every point of integrity is
  recoverable the moment the player builds a Brazier, so the prize is deferred, not lost.
- **It must be legible while it happens.** A bar visibly draining, a tooltip naming the cause, and a guide
  entry that explains it. An item that silently gets worse reads as a bug, and players uninstall over that.
