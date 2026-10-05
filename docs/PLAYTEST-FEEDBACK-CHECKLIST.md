# Playtest corrections — 2026-10-05

Use a fresh client session with the updated jar. Commands below need cheats/operator permissions.
Equip boots and leggings in their armor slots. Each command gives a separate item so effects stay easy to compare.

```mcfunction
/give @s minecraft:diamond_sword[minecraft:enchantments={"aetherial:frostbite":1}]
/give @s minecraft:diamond_sword[minecraft:enchantments={"aetherial:frostbite":3}]
/give @s minecraft:diamond_boots[minecraft:enchantments={"aetherial:emberwalk":1}]
/give @s minecraft:flint_and_steel[minecraft:enchantments={"aetherial:tamed_flame":1}]
/give @s minecraft:diamond_sword[minecraft:enchantments={"aetherial:lightning_strike":1}]
/give @s minecraft:diamond_pickaxe[minecraft:enchantments={"minecraft:efficiency":6}]
/give @s minecraft:shears[minecraft:enchantments={"aetherial:shepherd":3}]
/give @s minecraft:diamond_axe[minecraft:enchantments={"aetherial:quickstripper":1}]
/give @s minecraft:diamond_leggings[minecraft:enchantments={"aetherial:magnet":3}]
/give @s minecraft:diamond_pickaxe[minecraft:enchantments={"aetherial:prospector":3}]
/give @s minecraft:diamond_sword[minecraft:enchantments={"aetherial:stagger":3}]
/give @s aetherial:altar
/give @s aetherial:pedestal
/give @s aetherial:rune_inscriber
```

| Change | Client check |
|---|---|
| Frostbite | Hit zombies, skeletons, spiders, creepers, cows and pigs with I: green/brown/pink/dark textures visibly turn icy blue during slow, then clear. Check daylight and shade; texture detail and transparency remain. Hurt flashes combine with blue during repeated hits. III has a 10% freeze roll; frozen mobs turn more strongly blue. Hit again while frozen: target dies instantly, including high-health armored mobs; visible shards burst outward, arc under gravity, and damage enemies they physically hit. Near misses and walls block damage; caster, allies and shattered target are excluded. Bosses only slow. |
| Emberwalk | In Survival, walk across supported fire: no new ignition/contact damage. Wall flames and flames above feet hurt. Lava and existing burns still hurt. Magma/lit campfires remain protected. |
| Tamed Flame | Ignite wool/wood next to netherrack-supported tame fire: fuel burns away, but no additional fire appears. Rain/water still extinguish it. |
| Lightning Strike | Run `/weather thunder`, then hit an outdoor enemy. Own bolt deals 75% less raw caster damage and cannot ignite caster; other enemies/players retain normal damage/fire. Ordinary lightning still hurts and ignites normally. |
| Efficiency | Compare VI against the previous build while mining correct blocks: slips occur at one quarter of the old chance. Efficiency-only fatigue lasts 0.5 seconds. Other mining backlashes keep their own penalties. |
| Shepherd | Shear sheep until backlash: no knockback; four one-health pulses at 2.5, 5, 7.5 and 10 seconds. Total two hearts. |
| Quickstripper | In singleplayer (integrated server), hold right click on a log for one second while keeping aim and position: connected same-wood logs strip, up to 16. Repeat after releasing and on another wood family. Release or move away cancels. Initial click still strips one normally. |
| Magnet | Drop items and XP/essence orbs at various heights: quick straight pull toward wearer, no detour around walls. M toggle, pickup delay and owner restrictions still work. |
| Prospector | Mine stone/deepslate near several ore types, including ores behind you: colored outlines and a chime on reveal. III chance is 6%, so several dozen blocks may be needed. Reveals last three seconds and cannot recur within ten seconds. |
| Stagger | Repeatedly hit a durable mob: on proc, movement and attack cadence slow by 55% at III for three seconds, then recover. Frostbite slow can coexist. |
| Stored items | Put distinct counted items in altar, pedestal and Rune Inscriber, then break them: every owned stack drops once. Repeat with creative removal/replacement; check Book Storage, Ritual Storage and Shelf too. Survival pedestal explosion also preserves offering. |

For faster backlash checks, these depleted items increase the chance while retaining all normal rules:

```mcfunction
/give @s minecraft:shears[minecraft:enchantments={"aetherial:shepherd":3},aetherial:integrity={current:0,max:40}]
/give @s minecraft:diamond_pickaxe[minecraft:enchantments={"minecraft:efficiency":6},aetherial:integrity={current:0,max:40}]
```

These checks cover only the requested correction batch. Rendered appearance, sound and physical input still
need the client; headless regressions cover damage, cadence, collision, expiry, payload and storage custody.
