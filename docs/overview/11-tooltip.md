[← Overview](../OVERVIEW.md)

## 11. Tooltip

`Enchantment.getFullname(Holder<Enchantment>, int level)` is **static** and hardcodes its colour — red for
`EnchantmentTags.CURSE`, gray otherwise — and `ItemEnchantments.addToTooltip` calls it directly at both call
sites with no NeoForge hook between. So **the tier colour needs a Mixin on `getFullname`**: one method, both
call sites. Rewriting the component from a tooltip event afterwards would mean string-matching a translated
name, which breaks in every locale.

**Name and numeral are coloured separately** — this is what "separate tier and enchant color" asked for, given
that tier is the level:

- **Name** — vanilla gray for Standard enchantments, including this mod's Standard powers and extended
  vanilla enchantments; aetherial violet `#B27BFF` for the reviewed Aetherial category. Category is independent
  of origin and level. The [reviewed classification](../enchantment-review/README.md) supersedes the older
  namespace-based color rule; an enchantment does not become violet merely because its ID is `aetherial:*`.
- **Numeral** — coloured by depth past the cap, deepening the further it goes. VI pale, VIII vivid. The number
  carries the danger. It ramps from `#B27BFF` at one level past the cap to `#D44A4A` at three, and holds there.

**Curses keep vanilla's red, always** — even one of ours, even over cap. That red says the player cannot remove
this, which is a more urgent warning than ours, and painting over it hides the worse news behind the better
news.

Both values are settled (still-open 24) and live in `AeColours`, which the integrity bar reads too.

**The tooltip deliberately does not say whether an enchantment can backlash.** That was section 9's original
plan and it was overruled: the effects belong on the altar while you are applying them, and in a lookup screen
on a shortcut afterwards, because listing them here would cost too many lines. See section 9.

The numeral is `Component.translatable("enchantment.level." + level)`, and **vanilla ships those keys only
through `enchantment.level.10`**. That is not a constraint in practice: **ten levels is the ceiling for this
mod**, so no enchantment here reaches a key vanilla does not ship and no lang entries of our own are needed. A
third-party datapack declaring a ceiling above 10 would render a raw translation key.
