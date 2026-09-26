[← Overview](../OVERVIEW.md)

## 16. Inscription: choose the glyph, build the rite

**Inscription** is the altar's application ritual. Put one item or an ordinary book in the altar, open the
Inscription tab, search the full registered enchantment catalogue, and choose the exact resulting level. The
level shown is the level received; there is no random downgrade or undisclosed roll. An ordinary book becomes
an enchanted book. Existing compatible enchantments remain on the item. The altar checks item support,
curated widened placements, coexistence, the enchantment's data-defined ceiling, and room gates before
taking anything.

**Every registered enchantment has a craft route, including curses, treasure enchantments and glyphs from
other datapacks.** No enchantment needs a bespoke recipe or a lucky table roll. A common recipe generates
each glyph from lapis; rarity and requested level add amethyst and diamond. Rarity comes from the
enchantment's registered weight and anvil cost, so new enchantments receive a price without a hard-coded
list. One pedestal holds each distinct reagent stack. The altar consumes only the required counts, leaving
surplus visible. Empty-hand use takes an offering back; breaking a pedestal drops it.

Phantom Mantle adds exactly one physical elytra to its craft route, whether the target is a chestplate or an
ordinary book. The rite captures that elytra's current wear and consumes it when the bond completes. Its old
enchantments do not transfer. Applying the already crafted transport book from a shelf costs no second elytra;
the physical book carries its glider wear into the chestplate. Its application is altar-only, not an anvil
combination.

**Ritual storage** is an optional reagent cache within the altar's room. One block holds one stack each of
lapis, amethyst shards, diamonds and Aetherial Tomes. Right-click with a reagent to deposit it; the four
visible stacks occupy the four quadrants of the lid, and an empty-hand click on a quadrant takes its
unreserved stack back. Breaking the block drops everything it holds. On the Inscription tab, **Prepare
Offerings** fills only the missing counts for the selected craft. The altar first checks the complete recipe,
stock and free pedestal space, then closes the screen so the player can watch the stacks rise from storage and
fly on trails of magical light to their pedestals. The recipe is still committed separately; preparation spends
no essence or experience. Stock stays in storage until each flight lands. If its destination disappears or
changes mid-flight, that stock remains in storage for another attempt.

The player can instead choose **From shelf** to transfer an exact stored library copy. That route spends the
copy, essence and experience, but no fresh reagents. It cannot move a library copy above vanilla's maximum;
the over-cap step is always a craft rite. The server rechecks the actual pedestal stacks, library and wallet
on commit, and a refusal takes nothing.

The current provisional price model uses the sum of squares of every level added. Directly inscribing level V
therefore costs the same base currency as raising I through V one level at a time, so splitting an upgrade
cannot avoid the expensive steps. The reagent counts also credit the tier already on the item: upgrading III
to IV asks only for the difference between those tiers, while creating IV on a blank item asks for the whole
recipe. Each sum is multiplied by the enchantment's rarity band, then by 3 essence points and 4 experience
points respectively; these exact figures remain open to balance tuning. A level past vanilla's maximum
currently has a provisional four-times ordinary-step price, consumes the Tome tier assigned by section 10's
progress formula, requires enough Brazier reach, and advances exactly one level. Its multiplier is also open
to tuning. Tomes come from the structure-loot, Tome-crystal refinement, and XP-based altar-ritual routes in
section 10; no shaped crafting-table recipe is specified. The altar, its five operation blocks, and the
Magician's Desk have survival recipes. The Desk's recipe is deliberately costly for a midgame supporting tool,
closer to expensive than cheap but short of late-game or endgame; final ingredients remain open.

Four Pedestals form a **convergence** for the curated exclusive combinations in section 7. Reagent slots use
the actual pedestal count; the diminishing power curve does not turn four distinct offerings into a demand
for sixteen pedestals. Hazardous glyphs require a Brazier as before. Ingredients, level, price and the
current refusal appear together in the altar's dark arcane screen before commit. The three modes sit on a
vertical icon rail outside the frame. The worked item remains in the altar when the screen closes, floats
above it in the world, and drops if the altar is broken. Search keeps keyboard focus, including the inventory
key, until the player presses Escape or chooses another control. Each altar remembers its last page and the
chosen inscription glyph, level and source, so reopening it returns to the same working view.

With JEI present, the altar is centred in the space before its right-hand item list so the tab rail stays clear.
The 340×264 panel puts the armour column, live player model and offhand together to the left of the main
inventory grid, all over the ordinary stone background. The hotbar sits two pixels below the grid and has a
twenty-pixel lower panel margin. The full panel and tab rail need at least a 480×270 GUI area. Page text and
controls sit ten pixels inside the altar chamber's sides, the item well is inset from its top and right edges,
and each page uses the chamber's lower space for its final line. Extraction selection uses
one row highlight and a rhombus-shaped checkbox with a tick. Dynamic labels are shortened with an ellipsis
before they can collide with a figure or panel edge. Inscription shows every enchantment for browsing when its item well
is empty; with an item present, it shows only enchantments supported by that item or explicitly widened onto
it. The Room page sits at the bottom of the rail, and the
decorative divider is a single enlarged rune rather than a dotted track across the work area.
