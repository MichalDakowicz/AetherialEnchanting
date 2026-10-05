# Playtest fixes: Tamed Flame and stored item drops

Branch: `fix/enchantment-playtest-feedback`, based on `a451ae0`. The parent task coordinates the shared branch, build, GameTests and commit after concurrent edits settle.

## Tamed Flame

Goal: a tame flame uses native fire support, rain, aging, damage and neighbor burnout, but never places another fire block. The current tick hook cancels at the first `checkBurnOut`, so adjacent flammable blocks never burn. Keep the separate registered fire block and vanilla model states. Replace that broad cancellation with two narrow hooks in `FireBlockTamedFlameMixin`: turn a successful neighboring fire placement into the native removal branch, and prevent only empty-space ignition in the air-spread loop. Leave ordinary fire and flint-and-steel's TNT, portal, candle and campfire paths untouched.

Files: `FireBlockTamedFlameMixin.java`, `TamedFlameTests.java` and this plan. Validate with a seeded live-tick test in which adjacent wool is consumed, no fire appears at its position or elsewhere, and ordinary fire still spreads. Keep the existing support and damage assertions. Falsify by restoring the old cancellation or allowing either placement hook to run.

Intended commit: `Let Tamed Flame consume nearby fuel without spreading fire`.

## Stored item custody

Goal: every held item survives removal of the owning block, including creative break, explosion and `setBlock`, exactly once. Minecraft 26.2 `LevelChunk#setBlockState` calls `BlockEntity#preRemoveSideEffects` on the server before it removes a block entity; `BlockEntity` already drops any `Container` there. Book Storage, Ritual Storage and Shelf use that native path. Altar, Pedestal and Rune Inscriber are non-Container block entities, while their current `getDrops` appenders only run when a loot path is evaluated. Move their held-item drops to `preRemoveSideEffects` and remove those appenders so ordinary break and explosion cannot duplicate items. Keep the altar's ritual interruption in its removal hook and return reserved Ritual Storage stock with the container's native behavior. Native `Containers.dropContents` drops inventory even when block loot is suppressed, so use the same policy for these non-Container inventories; block-item drops continue to follow normal loot/gamerule/tool rules.

Files: `AltarBlock.java`, `AltarBlockEntity.java`, `PedestalBlock.java`, `PedestalBlockEntity.java`, `RuneInscriberBlock.java`, `RuneInscriberBlockEntity.java`, relevant GameTests, 26.2 API notes and this plan. Audit all six item-holding block entities; do not change Rune Inscriber gameplay. Test single custody through survival-style `destroyBlock`, creative-style removal, explosion and direct replacement, including suppression of block loot and one-at-a-time counting of every slot. Falsify by reintroducing an old `getDrops` appender or disabling a removal hook.

Intended commit: `Return stored items whenever their owning block is removed`.
