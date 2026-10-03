# Ritual presentation implementation

Current implementation: [native Minecraft particle rituals](PARTICLE-IMPLEMENTATION.md).

The initial GeckoLib experiment (`3a9ff63`, `8c4bf57`) was rejected by the user on 2026-10-03. Its runtime
renderer, dependency, generated rigs, previews and repository authoring tools have been removed. Git history
retains the experiment. Machine-installed Blockbench MCP/plugins remain separate optional authoring tools.

The replacement keeps eight task identities, adds eight power signatures, uses two custom particle families
and selected vanilla particles, and removes purple room tethers entirely. Transactions and timings are
unchanged. [Vanilla catalogue](VANILLA-PARTICLES.md), [animated motion study](art/particle-motion-study.gif).

Minecraft rendering and performance still require a client review; motion studies are approximations.
