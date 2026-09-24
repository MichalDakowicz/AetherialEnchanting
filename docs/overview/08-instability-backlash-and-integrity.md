[← Overview](../OVERVIEW.md)

## 8. Instability, backlash and integrity

An over-cap enchantment has a **chance of backlash per use**, scaling with how far past the cap it sits.

A backlash does three things:

1. **Spends integrity** — never durability.
2. **Fizzles the action.** The swing deals no damage; the block does not break. Tempo is the currency that
   reads clearest in the moment.
3. **Applies that enchantment's own flavoured consequence**, from the table in section 7 — Sharpness makes it
   look like the player struck themselves.

Per-enchantment backlash is the mod's content, not a generic penalty, and it is what lets the new enchantments
be designed around the same spine instead of bolted beside it.

**The roll is per enchantment, not per item, and the third consequence is why.** A single combined roll is the
tidier probability, and it was rejected because it has nothing to attribute the flavoured consequence to — an
item carrying two borrowed enchantments would backlash without the mod being able to say which one did it. The
cost of rolling separately is that a use can fire twice; that is accepted and bounded, because **the action
fizzles once however many fired** — tempo cannot be spent twice — while the integrity drain is charged per
firing, so an item borrowing from two enchantments genuinely does run dry faster. The single combined figure
still exists, but only as something a *surface* states: the altar's warning panel and the lookup screen need one
number for the item, and a player shown only the larger of two chances would be told something false.

**Every roll is taken before any integrity is spent.** Charging each firing as it is found would make the result
depend on the order the enchantment component happened to iterate in once the pool ran low, which is not an
order this mod controls and not one a player could ever see.

### Aetherial integrity

A **second pool on the stack, in its own data component**, entirely separate from durability.

Backlash spends integrity and never durability, so **Mending and Unbreaking are structurally blind to it**.
This is the point: without it, a Mending item makes the entire instability system free and the mod's spine
snaps. Routing around Mending by construction beats special-casing it.

Integrity is refilled **only at the altar**, from the essence pool.

**At zero integrity the item becomes hardly usable — it never goes dormant and it never breaks.** All three
alternatives were considered and rejected for stated reasons:

- *Dormant* (over-cap levels stop applying until repaired) reframes a permanent upgrade as a rented one. The
  over-cap level is bought, not leased.
- *Breaking* deletes hours of investment; players respond by never touching the mechanic.
- *An endless escalating spiral* is untunable and cannot be explained on a tooltip.

**"Hardly usable" is backlash turned permanent: at zero integrity, every use has a high chance to fizzle.** It
is not a separate penalty with its own rules — no attack-speed modifier, no mining-speed modifier, nothing new
for a player to learn. It is the backlash roll of this same section with its chance pushed near certainty,
which means the punishment for running dry is exactly the thing the player has been avoiding all along, only
now unavoidable.

Three consequences follow, and they are the reason this is written here rather than left as a number:

- **The item still works, occasionally.** A fizzle costs the swing, not the sword. Walking home on a
  hardly-usable pickaxe is slow and infuriating and entirely possible, which is what separates this from
  breaking.
- **There is nothing extra to implement.** The zero state is a branch in the backlash chance function, so it
  cannot be built before backlash is, and it cannot drift away from it afterwards.
- **The tooltip already says it.** An enchantment that can backlash has to declare so (section 9); at zero, the
  same sentence is simply always true.

**Display:** a second durability-style bar in the inventory slot, plus an exact figure on the tooltip. The bar
exists because the punishment for ignoring integrity is severe, and a tooltip-only number is precisely what
players do not read until it is too late.

**Where a pool comes from, and where it goes.** An item gets one **whenever it carries something that can
backlash**, by whatever route put it there — the altar, the anvil, the enchanting table, `/enchant`, loot, or
another mod. That breadth is not generosity: §14 makes loot exempt from the Brazier rule on purpose, so *a found
dangerous item fades as its integrity runs out*, and that sentence requires something to give a pool to an item
it never saw created. The same rule runs backwards — an item whose last dangerous enchantment is extracted keeps
**nothing**, because an inert pool would draw a bar on an ordinary item forever. So the component's presence
means exactly one thing: *this item can backlash*.

**A pool is widened and never shrunk**, except to nothing. Reaching deeper grows the budget and keeps what is
in it, because widening is not a repair and an item that arrives damaged leaves damaged — the alternative would
make the altar's refill service free as a side effect of buying a level.

**Only a backlash spends it.** Not every use: that would be durability wearing a second name, which is the
reading this section rejected when it made integrity a second pool in the first place.
