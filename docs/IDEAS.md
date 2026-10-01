# Parked ideas

Ideas raised while designing Aetherial Enchanting that are **not in scope and not decided**, kept because they
were good enough to come back to rather than because they were rejected. Nothing here is a commitment. Before
building anything on this page, it has to graduate: get argued through, get confirmed by the user, and get
written into the spec and back into Cellar.

Each entry says what the idea is, what it was weighed against, and _why it lost at the time_ — because the
reason it lost is usually a constraint that may not hold later.

---

## Aetherial item tier — a cap-gating axis separate from enchantment level

**Raised** 2026-09-20, during the first design pass. **Parked**, not rejected — the user called it "a cool
idea" while choosing the simpler model for now.

The idea: an item carries its own **aetherial tier** (say 0–III), stored on the stack and independent of any
enchantment on it. The tier does not change an enchantment's strength directly; it raises the **ceiling** every
enchantment on that item is allowed to reach:

| Item tier | Enchantment ceiling     |
| --------- | ----------------------- |
| 0         | vanilla `max_level`     |
| I         | vanilla `max_level` + 1 |
| II        | vanilla `max_level` + 2 |
| III       | vanilla `max_level` + 3 |

So Sharpness VIII would exist, but only on a tier-III sword. Progression becomes two-step and legible: you tier
the _item_ through some aetherial process, then you enchant it higher through the ordinary one. A new
enchantment of this mod's own would declare its own base cap and be raised by exactly the same rule, which is
what made the idea attractive — one number, one meaning, identical behaviour on both halves of the mod.

**Why it was parked.** The user's original thought was literally about levels — "extended enchant levels",
Sharpness VI — and item tier adds a second number the player has to learn before they see the first one. Two
axes is a bigger mod than the one being started. The decision taken instead was that **tier simply _is_ the
level**: Sharpness VI is tier VI, and there is no separate per-item axis at all.

**What would bring it back.** If the level-only model turns out to have no natural gate — that is, if there is
nothing stopping a player walking an item straight to Sharpness VIII the moment they can reach the mechanic —
then item tier is the ready-made gate, and it gates every enchantment at once instead of needing a rule per
enchantment.

**Open if revived:** where the tier is stored (a data component on the stack), whether it survives grindstone
and anvil repair, whether it is visible on the tooltip as its own line or folded into the existing tier colour,
and what happens to a tier-III item's over-cap enchantments if the tier is ever lowered.
