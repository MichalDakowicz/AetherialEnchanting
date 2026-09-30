[← Overview](../OVERVIEW.md)

## Still open

Nothing below has been decided unless it says so. Do not pick an answer silently; a struck-through
line carries the decision and the question it left behind.

**The magician**

1. ~~His workstation block and its basic room qualification.~~ **Decided:** it is the Magician's Desk, which
   contributes only while it is linked as the job site of a living, employed Magician and is inside the altar
   radius. His bed may be elsewhere, and momentary physical proximity is not the criterion. The Desk's cost is
   closer to expensive than cheap, but at the midgame supporting-tool level, not late-game or endgame. Exact
   ingredients remain open.
2. Which individual rituals require a living, employed Magician, and whether his ritual service is *better* than
   the player's own altar or merely *available earlier* — see the warning above.
3. Trade tiers: what unlocks at which profession level, and the prices that stop enchantment-selling becoming
   an emerald faucet.
4. ~~Whether the XP-craft tome source survives now that a trader exists.~~ **Decided:** it does, and all three
   Tome tiers are obtainable through each of section 10's three routes. Exact Tome item names, structure loot
   tables, crystal refinement recipes and yields, and the altar ritual's materials and XP costs remain open. A
   Magician trade may supplement the routes; its exact availability and terms remain open under item 3.
5. Whether trading him is the *only* early essence source, or one of several. **Decided: one of several.**
   Three are named — mob kills, his trades, and a ritual converting experience to essence — and **mob kills are
   built**, because they were the only one not waiting on an unbuilt subsystem. Open underneath it: the rate,
   provisional at a quarter-point of essence per point of experience and living only in `EssenceGain`; whether
   essence should *arrive* visibly, as a collectable orb rather than silently into the bank, which section 10
   already accepts as a known cost of an invisible resource; and what his trades and the ritual add on top.

**Rituals and operations**

6. ~~What resisting costs a curse removal — whether it consumes integrity~~ **— it does not, and the
   integrity invariant settles it rather than a decision being taken: a plain cursed item has no pool at all,
   so a ritual priced in integrity could not be performed on the items it exists for.** The **failure odds**
   are still open, provisional in `CurseRemoval` and at no call site.
7. ~~The permanent-curse-lock chance, as a number, and the config key that disables it.~~ **Both settled
   2026-09-22.** The chance is **a tenth of a per cent** all-in at one Warding Obelisk — the user's own number,
   cut from the 2% it shipped at for a day, because a permanent loss that size on a routine operation is one
   players route around by never purging. The keys are **`permanent_curse_lock`** (default true; the disable
   this section requires) and **`curse_lock_chance`** (the rate), and they are two keys because *should this
   exist* and *how rare* are two questions. `CurseRemoval.BASE_LOCK` is the conditional default the second one
   overrides; `lockChance()` is the all-in figure the GUI states.
8. Whether ordinary (non-over-cap) extraction can fail, or only the over-cap and curse rituals. *(The
   over-cap half is now **built and does fail** — see section 5 — so what is left open is narrower than it was:
   whether the ordinary operation should join it. The shape is there to be reused if so; `RitualRisk` is one
   curve serving both fallible rituals on purpose, so that a player who has learned what the odds look like on
   one does not have to learn a second shape.)*
9. Whether this mod's own enchantments have over-cap levels of their own, on top of their base range. (Their
   *source* is settled: declared per enchantment — section 9, and it turned out to need no new mechanism at
   all, since `#minecraft:in_enchanting_table` already is that field. The four backlash-native powers ship
   **no ceiling entry**, which already means "not extendable" — shipping nothing is how this question is left
   open rather than silently answered.)

   **Answered for Grounding, and only for Grounding: yes, a ceiling of 4.** It is the first of ours to get
   one. The reason is specific rather than a precedent — the stabiliser's own arithmetic terminates at the
   fourth level, so a ceiling there is what makes the level the curve already pointed at *reachable*, and
   `BacklashChanceTest` asserts the ceiling and `cancelsAt()` cannot drift apart. It is deliberately the
   mod's own verb applied to itself: **you borrow power past the cap to buy your way out of what borrowing
   costs**, and the price is the ritual plus a slot. The other four remain unanswered, and this does not
   argue they should be extendable — none of them has an arithmetic terminus to point at.

**The structure**

10. The radius, as a number. *(Provisional at **8**, in `AltarScan.RADIUS` and nowhere else. Measured as a
    **cube rather than a sphere**: a cube is the shape a player builds a room in, and a sphere would make the
    corners of a square room mysteriously not count. The cost of the scan grows with its cube, which is the
    practical argument against generosity — 4,913 positions at 8, 35,937 at 16.)*
11. The diminishing-returns curve, and the dimming factor for an obstructed component. *(The dimming factor is
    provisional in `Obstruction.DIM_PER_WALL`: **each wall halves** what a component contributes, floored by
    `StructureCurve.MIN_WEIGHT` so a walled-in component still counts for a tenth. Geometric rather than
    subtractive so the floor is approached and never crossed by the arithmetic itself.)*
12. ~~What actually counts as obstruction — any non-air block, any full cube, or something narrower.~~
    **Decided: a full solid cube, and nothing else.** So a carpet, a torch, a chandelier, a fence, a chain, a
    slab, a stair and a pane of glass are all **free**, and only a real wall dims anything. This is the answer
    that matches what free placement is for: a rule that taxed decoration would fight the detailed building
    the design exists to encourage, which is the same reason vanilla's bookshelf line-of-sight check was
    rejected. The test is `isCollisionShapeFullBlock` rather than `isSolidRender`, so it asks what a wall *is*
    rather than how it draws — a full cube of tinted glass is a wall.
13. The final slot counts for Book Storage, Ritual Storage and each Aetherial Shelf. Current layouts expose
    four ordinary-book slots in Book Storage, four slots for each of four reagent categories in Ritual Storage,
    and sixteen single-enchantment book slots per shelf. All three counts are provisional and can be settled
    independently.
14. ~~What events remove a housed Magician's room contribution.~~ **Decided:** death, zombification, loss of
    profession, or loss of the Desk's job-site link removes it. Whether the player should receive a warning when
    the contribution is lost remains open.
15. ~~The exact contents of the cheap-tier tag~~ **— shipped as `aetherial:components/ambience`: amethyst
    block, budding amethyst, the cluster and its three bud stages, plus `#minecraft:candles` and
    `#minecraft:lanterns`.** What each member is **worth** is still open, and so is whether the three
    contributions ambience makes — speed, cost, quirks — are one number or three. *(One of the three now has a
    consumer: **ambience buys better odds on a fallible ritual**, in `RitualRisk.AMBIENCE_RELIEF_PER_STEP` and
    provisional. That is section 14's own word "better" rather than a new job, and it was the one of the three
    buildable without section 3's ritual staging. It reads the role's **whole steps**, so it sits on the same
    curve as a Brazier's reach and an Unbinding Stone's batch — a player who has learned that four of something
    is worth two steps has learned it for every role at once.)*
16. ~~The name of the passive integrity-repair enchantment~~ **— it is Renewal** (2026-09-21), and it is
    built. **How fast it repairs is still open**, and so is what a point costs: both are provisional in
    `RenewalRepair` and at no call site, at one point per level every hundred ticks for one essence each. The
    cost half is really still-open 22's third part — *essence cost per point refilled* — and `RenewalRepair`
    is deliberately the file the altar's refill should take that number **from** rather than form a second
    opinion about. A repair the altar and Renewal priced differently would be an arbitrage a player finds
    before we do.
17. How much integrity a looted dangerous item carries — it sets how long the teaser window lasts before the
    item fades, which is the first impression the mod makes on most players.

**The guide**

18. ~~How the guide is opened~~ — the reference opens from a craftable guidebook and the altar's Guide tab; the
    in-world hologram launches when the player sneak-uses the altar while holding the guidebook (2026-09-24).
    That gesture launches only; it is not also a toggle or advance control.
19. Whether a hologram can teach obstruction dimming at all, or whether that one rule needs the GUI panel to
    carry it. The active hologram's step-advance and dismissal controls are also open.

**Numbers**

20. The per-enchantment ceilings. *(All thirteen now ship as datapack entries — see the table in section 7.
    Protection's 6 and Thorns' 5 are settled by the game's own limits rather than by taste — `MAX_ARMOR` and
    the chance saturation respectively, and neither needs mod-side scaling to reach its number. The rest are
    open to tuning once they have been played.)*
21. The backlash chance curve — what chance at one level past cap, and how it scales. *(The **shape** is now
    built and the numbers are provisional, all of them in `BacklashChance` and at no call site: a floor term
    plus a linear slope in depth, capped below certainty. Linear was chosen over compounding — `1 - (1 - p)^d`
    is the more natural probability but approaches certainty asymptotically and never reaches a number a player
    can be told. The floor term is not a tuning choice: section 9's backlash-native enchantments sit at depth
    zero, so a curve that was purely a multiple of depth would make declaring them dangerous mean nothing.)*
22. ~~Pool size, drain per backlash, and essence per point refilled.~~ **Pool size is decided: it scales with
    how much was borrowed.** Each enchantment on the item that can backlash contributes a floor, and each level
    past its own vanilla cap contributes more on top, summed over the item. The flat reading was weighed and
    lost because it *punishes depth twice* — a deeper item already backlashes more often, so an equal budget
    would make the deepest levels run dry fastest while also costing the most to reach. Keying it to the item's
    own durability lost hardest: §8 chose a second pool precisely so Mending could not make the system free.
    **The floor term is load-bearing rather than tidy** — §9's base-timed enchantments sit at depth zero, and a
    purely depth-scaled size would give them a pool of nothing, which is an item born into the depleted state.
    The values live in `PoolSize` and are provisional; **drain per backlash and essence per point are still
    open**, in `BacklashChance` and at the altar's refill respectively.

23. ~~What "hardly usable" means mechanically at zero integrity — attack cooldown, mining speed, something
    else.~~ **Decided: every use has a high chance to fizzle — backlash turned permanent.** No new penalty
    mechanic; the zero state is a branch in the backlash chance function, which is why it cannot be built
    before backlash is. See section 8. **The branch is now built**, so the zero state exists. Still open
    underneath it: *how* high that chance is, and whether it is flat or still scales with how far past the cap
    the item sits — it belongs with the curve in 21. **Until that is answered the branch takes the greater of
    the two**, which is the reading that cannot be wrong in the direction that matters: a deeply borrowed item
    at zero is never safer than a shallow one at zero. A "flat" answer makes it a plain return of the constant;
    a "scales" answer leaves it as it is. Either is a one-line edit to `BacklashChance`.
24. ~~The aetherial colour, as concrete values, for both tooltip halves.~~ **Decided, after looking at it in a
    client: `#B27BFF` aetherial violet and `#D44A4A` danger red, with the numeral ramping between them and
    saturating three levels past the cap.** The values live in `AeColours` and nowhere else, because they land
    on the tooltip and on the integrity bar and a second copy is how those two end up disagreeing. Saturating
    rather than normalising each enchantment against its own ceiling is part of the decision: it keeps the same
    numeral meaning the same danger on two different items, at the price of Unbreaking's depths 4–7 all reading
    alike.
25. ~~Whether the stabiliser reduces backlash *chance*, *severity*, or *integrity drain*.~~ **Decided:
    chance.** Fewer firings, each costing what one costs now, which keeps the whole of the stabiliser as one
    term in `BacklashChance` rather than a second set of numbers arguing with section 7's table or with the
    pool. It is **multiplicative and cannot reach immunity**, and it **reaches the zero state at a weaker
    rate** than it reaches the curve — the pool has to stay the thing that matters. Built as
    `aetherial:grounding`; the two rates are provisional and live with the rest of them in `BacklashChance`.

**Over-cap levels and the altar's reach** *(26 and 29 are decided; they are kept here with their
answers because each leaves a smaller question behind)*

26. ~~What Unbreaking X does that vanilla's curve does not.~~ **Decided: reaching X writes vanilla's own
    `Unbreakable` data component.** Vanilla's curve only reaches ~91% on a tool and ~36% on a piece of armour at
    X, so the name had to be made true rather than approached. Using vanilla's component rather than a mod-side
    100% skip means the item reads as unbreakable to every other mod and to the tooltip without being taught to.
    **The two questions underneath it are now decided too, and they are a pair: reaching X repairs the item to
    full**, so unbreakable and pristine arrive together rather than freezing a half-worn bar that can never move
    again, **and extraction gives the damage back** — the item returns exactly as worn as it was when it was
    sealed. Together they make the seal a loan rather than a gift: the wear is held, not forgiven, and the only
    way to keep the repair is to keep the level. The stored figure lives in an `aetherial:sealed_damage`
    component whose *presence is the mod's signature* on the vanilla one, so an item that was already
    unbreakable for some other reason is never sealed and never stripped.
27. ~~Whether upgrading Unbreaking strips Mending at every step or only on reaching X, and what "place it into
    the library if possible" falls back to when there is no library, no room, or no altar in reach.~~ **Decided
    2026-09-24, every branch the user's:** **only at the seal** — the step that takes Unbreaking to its declared
    ceiling and writes `unbreakable` — and never at the steps before it, where the item still wears and Mending
    still earns its place. **With room on the shelves and a blank book in Book Storage, Mending is filed** the
    moment the seal is written, and the book is spent — a shelf holds real books. **Otherwise it stays on the
    sealed item, inactive** — owed, not lost — and it is inactive by construction rather than by a rule: vanilla's
    Mending repairs only a damaged item, and an unbreakable one never is. **Owed Mending comes off later for free**
    — no essence, no experience — from a zero-cost row in the Extraction tab, into a shelf; **it needs an Unbinding
    Stone and spends a blank book**, as any extraction does (the user's correction, 2026-09-24, to a first version
    that asked for neither). "No altar in reach" cannot happen: the seal is only ever written by an altar's
    inscription.
    An item unbreakable for some other reason is never sealed and so keeps its Mending. `AeSealStrip` is the one
    home for all of it; "owed" is derived from the seal's marker, never stored.
28. ~~The threshold past which the altar demands different reagents.~~ **Decided:** every registered glyph
    follows one escalating rarity-and-level recipe: lapis, then amethyst, then diamond. A level past vanilla's
    cap also consumes the Tome tier assigned to its progress toward the declared ceiling; see sections 10 and
    16 for the rule and route. Exact costs, inscription and Tome recipes, and survival recipes for the altar and
    component blocks remain open.
29. ~~How wide the altar's permission to ignore `supported_items` goes.~~ **Decided: a curated list**, declared
    as datapack entries beside the ceilings, and the first fourteen pairings are written — see section 7. There
    is no automatic predicate to use instead: `slots` gates only the worn-item effects, so the game honours most
    pairings somewhere and "does this do its job in the way the item is used" stays a judgement. Open
    underneath it: what else earns a place, and whether any pairing should cost more than a legal one.
30. ~~Which structure component grants the combine-exclusives capability.~~ **Decided:** a convergence of
    four Pedestals grants the curated coexistence pairs from section 7.
31. ~~Whether a combined pair costs more than an ordinary application.~~ **Decided:** the convergence room
    requirement is the extra gate; its price is otherwise the ordinary inscription price.
32. The grindstone's aetherial multiplier, as a number, and whether an inscribe-then-grind loop is acceptable.
    *(Provisional at **4.0** against the ordinary **2.5**, in `GrindstoneXp` and nowhere else; the 2.5 was
    given, the 4.0 was not. Inscribing one of this mod's own enchantments at level I costs `4 × rarity`
    experience plus essence and lapis, and grinding it returns about `0.75 × getMinCost(1) × 4` — 36 to 102
    experience for the current ones, well above the price. Essence, lapis and the altar are what gate the loop,
    and none of them is a hard cap. Options: leave it and let those costs be the brake; lower the aetherial
    rate; or price inscription's experience against the grindstone's return. Not measured in play.)*
