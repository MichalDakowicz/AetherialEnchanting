# Curator implementation plan

- Goal: implement approved Curator I–III for brushes. Brushing strokes occur every 8/6/5 ticks instead of vanilla 10, and each archaeology loot roll has a 25/50/75% chance to make one second draw from the same site's loot table. Keep the original result unless the second draw is tagged rare; keep an already rare original. Standard Book, altar-only, no self-backlash.
- Decision source: Cellar `cf6ec881`, including the answered speed/reroll/category choice, and `docs/enchantment-review/README.md`.
- Branch base: shared `feat/cellar-enchantments`; main owns current integration edits.
- Scoped files: this plan and new Java under `build/intake-wip/curator/src/` at final package-relative paths: game-free stroke/reroll rules, mixins for brush timing/cooldown and archaeology loot, unit tests, and gametests.
- Main-owned integration: `AeEnchantments.CURATOR`, Standard Book/altar brush definition, rare archaeology item tag and its membership, mixin JSON, gametest registration, localization, configuration if exposed, generated resources, and roster counts.
- Validation: verify each hook against pinned Minecraft 26.2 sources; main moves staged Java into `src`, runs `./gradlew build` and `./gradlew runGameTestServer`, then falsifies the real BrushItem early-stroke and archaeology reroll gametests by disabling the corresponding mixin. The reroll gametest forces a common original warm-ocean-ruins roll and a sniffer-egg second roll, completes actual suspicious sand brushing, and checks that exactly one item drops. Its fixture requires `minecraft:sniffer_egg` in `aetherial:curator_rare_archaeology`.
- Intended commit: one Curator feature commit after integration and passing checks, owned by main.

## Verified Minecraft 26.2 paths

The inspected `mergeWithSources_0141743bdb8450f444d29369a9ad05aeedc42952_output.jar` has `version.json` id `26.2`. `BrushItem.onUseTick(Level, LivingEntity, ItemStack, int)` schedules a stroke when elapsed use ticks satisfy `elapsed % 10 == 5`. `BrushableBlockEntity.brush(long, ServerLevel, LivingEntity, Direction, ItemStack)` separately blocks strokes until `gameTime + 10L` and finishes on its tenth accepted stroke. Both intervals must change together.

`BrushableBlockEntity.unpackLootTable(ServerLevel, LivingEntity, ItemInstance)` creates `LootContextParamSets.ARCHAEOLOGY` and calls `LootTable.getRandomItems(LootParams, long)` once, then stores the chosen stack. Curator wraps that call. A second call with the original saved seed would reproduce the same result; the reroll uses a fresh world random seed with the same loot table and context, and replaces the first result only when that second draw contains an item in `aetherial:curator_rare_archaeology`. This preserves each site's item pool and does not create a second drop.

The real-loot gametest uses the warm ocean ruins archaeology table because its pinned data includes both common items and a sniffer egg. Main should use this rare tag for selected archaeology outcomes such as sniffer eggs, pottery sherds, and armor trims, restricted to items actually present in vanilla archaeology loot tables. The sniffer egg is mandatory for the gametest; other tag members are a content choice for main's resource integration.
