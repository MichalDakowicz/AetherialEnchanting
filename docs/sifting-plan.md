# Sifting implementation plan

- Goal: implement approved Sifting I–III on shovels. A direct player break of dirt, sand, or gravel has a 15/30/45% chance to add exactly one bonus item, leaving the ordinary block drops intact even with Silk Touch or Fortune. Level I chooses equally among clay ball, flint, bone, and bone meal; level II adds copper nugget; level III adds iron and gold nuggets. Standard Book, altar-only, no backlash.
- Decision source: Cellar `b595f09a` and answered question `ece17706` selecting higher 15/30/45% rates with every other proposed rule.
- Branch base: shared `feat/cellar-enchantments`; main owns current integration edits.
- Scoped files: this plan and new Java under `build/intake-wip/sifting/src/` at final source-relative paths: game-free chance/pool rules, block-break drop listener, unit tests, and live gametests.
- Main-owned integration: `AeEnchantments.SIFTING`, Standard Book/altar shovel definition, game bus and gametest registration, localization, generated resources, and roster counts.
- Validation: verify 26.2 NeoForge break/drop event ordering and signatures from pinned source/cache; main moves staged Java into `src`, runs `./gradlew build` and `./gradlew runGameTestServer`, and falsifies live drop tests by disabling the Sifting listener. Include qualifying substrate/tool/harvester cases, exact one bonus, original drop preservation, level chance boundaries, and Silk/Fortune behavior. No Gradle run or commit in staging.
- Intended commit: one Sifting feature commit after integration and passing checks, owned by main.

## Verified Minecraft 26.2 event path

Pinned NeoForge 26.2.0.63 `BlockDropsEvent` exposes the server level, original block state, breaker entity, mining tool, and mutable `List<ItemEntity>`. `CommonHooks.handleBlockDrops` posts the event and spawns that list afterward unless canceled. Pinned Minecraft `ServerPlayerGameMode.destroyBlock(BlockPos)` removes the block and calls `Block.playerDestroy` with a copy of the mining tool, which reaches `Block.dropResources` and the drop event. `ItemTags.SHOVELS`, `GameRules.BLOCK_DROPS`, and `Items.COPPER_NUGGET` are present in pinned sources.

Sifting checks for a player breaker, a shovel stack bearing the enchantment, one of exactly dirt/sand/gravel, and enabled block drops. It adds a single `ItemEntity` to the existing event list after a successful roll; it never rewrites the vanilla entries, so Silk Touch and Fortune still determine the ordinary drop. The live gametests drive `ServerPlayerGameMode.destroyBlock` for all three substrate types, each level's bonus, Silk Touch and Fortune gravel, a missed roll, wrong tool and substrate, and a no-player drop. The wrong-tool fixture asserts that its pickaxe still carries the injected enchantment, so that negative case cannot pass vacuously.

Verified: 610 unit tests and 486 required game tests passed. Disabling the Sifting listener failed both bonus-loot regressions; the restored full suite passed.
