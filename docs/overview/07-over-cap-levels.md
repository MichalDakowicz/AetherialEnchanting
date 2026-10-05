[← Overview](../OVERVIEW.md)

## 7. Over-cap levels

Each enchantment **declares its own ceiling** in data. There is no global "+3" rule: an extra Fortune level is
worth far more than an extra Sharpness level, so one global rule would either waste Sharpness or break Fortune.
The cost is that players get no one-sentence summary of the mod's limits; that was accepted.

**No datapack override of the vanilla enchantment entry, and no parallel registry entry either.** This is not a
preference — it is what the sources permit. Verified and written up as section 36 of
`../VanillaStorage/docs/API-NOTES-26.2.md`:

- `ItemEnchantments.Mutable` clamps stored levels to **255 and nothing else**. `max_level` governs the
  *generation* paths — enchanting table, loot, anvil — not what a level may legally be. A mod that writes the
  component itself is not a generation path.
- Vanilla effect values are `LevelBasedValue`, an unbounded `float calculate(int level)`. `Linear`,
  `LevelsSquared` and `Exponent` keep scaling past the cap on their own, with no datapack work.

So the extension half touches **no vanilla file**, making it compatible with every other enchantment mod by
construction. An override would have been one file two mods fight over.

WARNING: the exception is `LevelBasedValue.Lookup` with a constant fallback, which silently flatlines past the
end of its table. **Every candidate enchantment must have its effect checked before it is promised as
scaling** — a flatlined enchant would take the player's tome and give nothing, and would look like a balance
choice rather than a bug.

### The first set

Ten, combat and tools together, chosen by one rule: **an enchantment earns extension only if its backlash
writes itself.** If there is no legible way for it to go wrong, it is not a candidate. Riptide, Depth Strider
and Feather Falling all fail that rule cleanly, which is the sign the rule is doing work.

| Enchantment | Backlash |
| --- | --- |
| Sharpness / Smite / Bane of Arthropods | the blow lands on the wielder instead of the target |
| Fire Aspect | the wielder ignites |
| Knockback | the wielder is launched, not the target |
| Power / Punch | the bow misfires and the arrow is consumed |
| Thorns | the thorns turn inward — **both halves**: the wearer takes the damage, and the piece that backlashed does not also retaliate. The second half is a mixin, because vanilla's retaliation is a data-driven `post_attack` effect with no event in front of it. Suppressed per piece and per enchantment, so one unlucky boot does not stop a helmet retaliating. |
| Efficiency | a half-second burst of mining fatigue, and the block survives; backlash chance is one quarter of the usual curve |
| Fortune / Looting | the drop is consumed — nothing falls. **For Fortune this is now a slip: the block does not break, its mining progress is lost, the tool digs badly for a second and takes a chip out of its durability.** The earlier wording had the block break and destroy its own drop, which contradicts section 8 and deletes what the player was mining for. Looting needs nothing extra — a cancelled swing kills nothing. |
| Protection | the incoming hit lands unreduced |
| Unbreaking | ironic: integrity drains double for that tick |
| Mending | **excluded by construction** — it is the thing the integrity pool routes around |

The altar takes an item **already at its vanilla cap**, the Aetherial Tome tier assigned to the target level by
section 10, and **XP**, and pushes **one chosen enchantment up one level**. Deterministic and targetable, unlike
the enchanting table. Cost rises with each level, and the rising cost is the gate — level-only tier has no gate
of its own.

### The ceilings

These ship as datapack entries under `data/minecraft/aetherial/enchantment_ceiling/`, one file per enchantment
holding one number. The numbers have not been played yet, so question 20 stays open for tuning — but the
*shape* below is decided, and two of the numbers are decided for reasons that are not taste.

| Enchantment | Vanilla | Ceiling | Why this number |
| --- | --- | --- | --- |
| Sharpness | 5 | 7 | The reference ladder. Linear at +0.5/level, so VII is +4 damage against V's +3. |
| Smite | 5 | 7 | Same shape but +2.5/level, so it grows faster from the same ceiling. Its target set is narrow enough to carry that. |
| Bane of Arthropods | 5 | 7 | As Smite. Note the slowness half does **not** scale — the amplifier is a constant (§37). |
| Power | 5 | 7 | Mirrors Sharpness deliberately; the same linear at the same rate on the other weapon. |
| Efficiency | 5 | 7 | `level² + 1`, so VII is 50 against V's 26. The hard flatline is at 32 (§37), far above this. |
| Fire Aspect | 2 | 3 | Duration is 4s/level, so III burns for 12s; past that the fire outlives anything it is applied to. |
| Knockback | 2 | 4 | Doubling a short ladder, and the backlash reads perfectly — the wielder is the one launched. |
| Punch | 2 | 4 | Mirrors Knockback for the same reason. |
| **Fortune** | 3 | **5** | The ore multiplier grows fast and unbounded through the loot tables, and this is the ore economy. **V is to be punishingly hard to reach** — the gate is cost, not the ceiling. |
| **Looting** | 3 | **5** | Same shape and the same gate. Per-loot-table `limit` values make the gain uneven between mobs in a way we do not control (§37). |
| **Unbreaking** | 3 | **10** | **X is meant to be genuinely unbreakable**, which vanilla's own curve does not deliver — see below. |
| **Protection** | 4 | **6** | V saturates a full set; VI is for everyone not wearing one. See below. |
| **Thorns** | 3 | **5** | Below the level at which its chance saturates. See below. |

**Protection goes to 6, and what that buys depends on how many pieces you wear.** Protection contributes its
level, the values sum across armour pieces unclamped, and the total is then clamped to `MAX_ARMOR = 20` (§37).
That clamp binds at different levels depending on the set:

| Pieces with Protection | at IV (vanilla) | at V | at VI |
| --- | --- | --- | --- |
| 4 | 16 | **20 — clamped** | 24 → **20, no gain over V** |
| 3 | 12 | 15 | **18** |
| 2 | 8 | 10 | **12** |

So **V is the last level a full four-piece Protection set can use, and VI is for everybody else** — a set mixing
in Fire, Blast or Projectile Protection, which share the same clamped pool; anyone still assembling a set;
anyone who has given up a slot for something other than raw damage reduction.

*(An elytra player was the obvious case for VI until the altar gained the ability to enchant items vanilla
refuses — see below. With Protection placeable on an elytra, that player has four pieces again and V saturates
them too. The case for VI is narrower than it first looked, and it is the mixed and partial sets that carry it.)*

The honest way to describe it on a tooltip is therefore **not** "more protection" but "more protection per
piece" — and it is worth remembering that the flat number is what the clamp counts, so a player who reaches
20 has finished regardless of how they got there.

**Protection needs no mod-side scaling**, at either ceiling: every level here comes from vanilla's own linear
value, and the earlier plan to reach past the clamp is dropped as unnecessary.

**Thorns stops at 5 because its chance saturates at 7.** Thorns is the odd one in the set: its *damage* is a
bare constant of 1–5 at every level and never scales, while its *chance* is linear at 0.15 per level (§37). At
V that is a 75% chance against vanilla III's 45% — a real gain, and honestly described as **more often, not
harder**. Stopping at V leaves the saturation point unreached, so no level in the range is dead. Like
Protection, this means **Thorns needs no mod-side scaling either**; the constant damage is a known property of
the enchantment rather than a bug to route around.

**Unbreaking is the one that needs code.** Vanilla's curve is a `fraction` of two linears that approaches a
ceiling without reaching it — at level X a tool is at 10/11 ≈ 91% and a *piece of armour* is at 20/55 ≈ 36%
(§37). Neither is "unbreakable", and the armour number is barely above vanilla III's 30%. So Unbreaking X
meaning what it says is a mod-side behaviour, not a datapack number, and the last five levels are gated by
reagents rather than only by rising cost. The first is **built** (still-open 26): reaching the declared ceiling
writes vanilla's own `unbreakable` component, repairs the item to full, and remembers the damage it was
carrying, so extraction can take the unbreakability back and hand the wear over with it. The reagents are still
open — see question 28.

Two details of that worth stating here, because both are about not lying to the player. It keys on the
**declared ceiling**, not on the literal ten, so a datapack that stops Unbreaking at VIII means VIII to be the
level that delivers on the name. And an item that was **already unbreakable** for some other reason — an
operator handed it out that way, another mod made it so — is left alone entirely: it gets no seal, so a later
extraction cannot strip a property the altar never granted.

An enchantment with no file here gets its vanilla maximum as its ceiling, which reads as *not extendable*. That
is the safe default in both directions: a half-written pack cannot hand out levels nobody designed, and this
mod changes nothing it was not asked to.

### The altar places enchantments vanilla refuses to place

**Protection on an elytra, Efficiency on shears, Fortune on a hoe — the altar can put an enchantment on an item
the anvil and the enchanting table will not.** This is the second half of the same discovery that makes
over-cap levels possible, and it costs no more code: `supported_items` is a *generation* gate, exactly as
`max_level` is. It reaches gameplay only through NeoForge's `supportsEnchantment`, which the enchanting table
and the anvil call and nothing on the effect path does. A mod writing the component directly is not a
generation path. Verified as §39 of the workspace API notes.

It fits the spine without stretching it: the mod's one verb is *transfer*, an enchantment is a substance with a
location, and "this item will not accept it" was never a property of the substance — it was a property of the
machine doing the moving. The altar is a better machine.

**Which pairings are allowed is a curated list, not a rule.** The mod declares them as datapack entries beside
the ceilings, one file per enchantment naming the extra items it may go on. Protection onto elytra is the first.

Curation rather than an automatic predicate is the decision, and the reason is that **no automatic predicate
exists**. The obvious one — "allow it when the enchantment's `slots` can line up with the item" — does not
work, because `slots` only gates half the effects. There are two dispatch families (§39):

- Effects that fire **because you are wearing the item** — protection, thorns, mob XP — go through the
  per-slot path and *are* gated by `slots`.
- Effects that fire **because you are using the item** — weapon damage, knockback, durability, block XP,
  projectiles — are dispatched straight off the stack with **no slot check at all**.

So Sharpness on a helmet is not blocked by anything: it contributes nothing while the helmet is worn, and it
genuinely does apply if the player swings the helmet. The game will honour almost any pairing *somewhere*.
Whether a pairing is worth selling is therefore a design judgement, and a curated list is what a design
judgement looks like when it has to be written down.

The cost accepted: every new pairing is a file somebody authors, and players will ask for ones that are not
there. The gain is that every pairing in the mod was looked at by someone, and none of them is a purchase that
quietly does nothing.

**The test a pairing has to pass** is not "is it legal" — almost everything is — but **"does this enchantment
do its job in the way a player actually uses this item"**. Sharpness on a helmet fails it: the enchantment
technically applies, but only if the player swings the helmet, which nobody does. Every pairing below fires in
normal use, and each one exists because vanilla's refusal is drawn by *tag membership* rather than by anything
about the item.

**Elytra takes the armour enchantments** — Protection, Fire Protection, Blast Protection, Projectile
Protection, Thorns.

An elytra is armour you wear in the chest slot. It is excluded only because it is not in
`#minecraft:chest_armor`, and therefore not in `#minecraft:enchantable/armor` — it sits in
`enchantable/durability` and `enchantable/equippable` instead. All five enchantments are `slots: ["armor"]` or
`["any"]`, the elytra occupies `CHEST`, and `CHEST.isArmor()` is true, so all five fire on the equipment path.

**Axes take the melee enchantments swords already get** — Knockback, Fire Aspect, Looting.

Axes are in `enchantable/sharp_weapon`, which is why Sharpness, Smite and Bane of Arthropods already work on
them. They are *not* in `enchantable/melee_weapon`, which is what Knockback, Fire Aspect and Looting require.
That is the whole of vanilla's objection to a Looting axe. Knockback fires off the held stack; Fire Aspect and
Looting are `slots: ["mainhand"]`, satisfied by an axe in the main hand — including Looting's loot-table path,
which reads the mainhand through `getSlotItems`.

**Tridents take the damage enchantments** — Sharpness, Smite, Bane of Arthropods.

A trident is in `enchantable/durability` but in neither `weapon` nor `sharp_weapon`, so it can carry Mending
but not Sharpness. It fires on both the melee stab and the thrown hit: `modifyDamage` runs off the weapon stack
with no slot check, and a thrown trident carries itself as `firedFromWeapon` — which is exactly how Impaling
already works.

**Crossbows take the bow enchantments** — Power, Punch, Flame, Infinity.

`enchantable/bow` is the single item `bow`, while a crossbow fires the same arrows at the same things. The
fired arrow carries the crossbow as `firedFromWeapon`, and `AbstractArrow` calls
`EnchantmentHelper.modifyDamage(level, this.getWeaponItem(), …)` on hit, so Power and Punch apply; Flame runs at
fire time through `onProjectileSpawned`.

Infinity was refused on a first pass and that was wrong. `CrossbowItem extends ProjectileWeaponItem`, whose
`draw` calls `useAmmo`, which calls `EnchantmentHelper.processAmmoUse(level, weapon, projectile, 1)` with the
crossbow as the weapon — the same hook the bow uses. Infinity sets ammo use to zero there and the arrow comes
back marked `INTANGIBLE_PROJECTILE`, exactly as with a bow. It fires. Note that it stacks harmlessly with
Multishot, whose extra arrows were already free.

**Bows take Piercing.** A normal bow-fired arrow carries the bow as `firedFromWeapon`, and vanilla dispatches
projectile-piercing effects from the item in use. Piercing therefore reads the bow and keeps its usual
pass-through behavior on bow-fired arrows.

**Deliberately refused, as the shape of what does not qualify:**

| Pairing | Why not |
| --- | --- |
| Sharpness on a helmet | Applies only if the helmet is swung. The canonical failure. |
| Feather Falling on an elytra | `slots: ["feet"]` against a chest-slot item — it would write, show on the tooltip and **never fire**. |
| Efficiency on a sword | Would work, but swords already break cobweb and bamboo instantly. Power creep with no fantasy behind it. |
| Fortune or Silk Touch on shears | `enchantable/mining_loot` excludes shears on purpose; shear drops respond to neither. |

### The altar combines enchantments vanilla keeps apart

**Infinity with Mending, Sharpness with Smite, Multishot with Piercing.** This is the third of vanilla's three
generation gates falling to the same argument. `exclusive_set` is consulted in exactly three places —
`AnvilMenu`, and the two helpers serving the enchanting table's roll and the loot paths — and none of them is on
the effect path (§40 of the workspace API notes). An item carrying both Infinity and Mending simply has both,
and both work.

**It is a capability the structure grants, not a property of the altar.** Per section 2, a bare altar does
little and each component unlocks an operation; combining exclusives is one of those operations, and it should
be among the later ones. Making it free from the first altar would flatten the one genuine build tension the
enchanting game has — that an item has a limited number of things it can be good at.

**Which pairs are pardoned is curated**, in a registry beside the ceilings and the widenings, and it is the
same test as before asked of a pair: *does each enchantment still do its job with the other present?*

| Vanilla's exclusive group | Pardoned | Why |
| --- | --- | --- |
| bow — Infinity, Mending | **yes** | Unrelated effects: one zeroes ammo use, the other repairs from XP. The single most-asked-for combination in the game. |
| crossbow — Multishot, Piercing | **yes** | Unrelated: arrow count against pass-through. |
| boots — Frost Walker, Depth Strider | **yes** | Unrelated: one freezes the surface, the other speeds movement through liquid. |
| damage — Sharpness, Smite, Bane, Impaling, Density, Breach | **yes** | All separate `damage` effects with different requirements, so they genuinely stack rather than overwrite. Smite still only fires against the undead. |
| armor — Protection, Fire, Blast, Projectile | **yes** | All feed the same pool, so the clamp at 20 keeps this honest — it buys coverage across damage types, not a higher ceiling. |
| **mining — Fortune, Silk Touch** | **no** | Legal and pointless. Block loot tables branch on a Silk Touch `match_tool` condition first, so the Fortune branch is never reached: it would sit on the tool, read correctly, and do nothing. |
| **riptide — Riptide, Loyalty, Channeling** | **no** | These genuinely conflict in use rather than in data. Riptide means the trident is never thrown, and both Loyalty and Channeling only mean anything to a thrown trident. |

The two refusals matter more than the five pardons: they are what keeps this from being "the altar ignores the
rules" and makes it "the altar knows which rules were bookkeeping".

### The cost curve changes shape past a threshold, per enchantment

Section 3 says cost rises with each level. That is not enough on its own for the enchantments whose top levels
are meant to be landmarks rather than purchases: **past a per-enchantment threshold the altar demands
different reagents, not merely more of the same**. Unbreaking past V is the stated case, and Fortune V and
Looting V are meant to be reached rarely by anyone.

This is what stops a player with a large essence bank buying every ceiling in an afternoon, and it gives the
tome tiers in section 10 — with higher tiers weighted toward harder, more dangerous structures — something to
gate that is worth the trip. All tiers also have the crystal-refinement and altar-ritual routes described there.
The threshold and the reagents are per enchantment and undecided.
