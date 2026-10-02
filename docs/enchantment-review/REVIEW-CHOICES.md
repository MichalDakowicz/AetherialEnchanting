# Later tuning review

[Reference](README.md) · [Implementation and checks](IMPLEMENTATION.md)

These are editable implementation choices, not blocked development questions. The reviewed roster,
carriers, backlash behavior and artifact routes are implemented. Leave a row unchanged to keep its current
value, or write a replacement in the last column. Future enchantment intake remains a separate design list.

## Power tuning, strongest first

| Subject | Shipped behavior | Optional replacement |
| --- | --- | --- |
| Stasis unsafe cooldown hit | Skip the roll and integrity drain when ×1.5 could be fatal after mitigation and absorption | |
| Aim Assist off-course volley | One shared uniform yaw offset ±30° and pitch offset ±15°; ordinary Multishot spread remains | |
| Soulbound integrity | Floor 10% of maximum, minimum 1 for a positive pool | |
| Soulbound durability | At least rounded 75% wear, capped below breakage; never repairs already more-worn gear | |
| Airborn marked hover | Half normal duration: 1 / 2 / 3 seconds at II / III / IV; an earlier user exit also drops without auto-glide | |
| Vision backlash | 1.5 seconds, as reviewed | |

## Rune and artifact tuning

| Subject | Shipped behavior | Optional replacement |
| --- | --- | --- |
| Rune block | Standalone Rune Inscriber; no multiblock qualification | |
| Blank rune recipe | 1 calcite + 1 amethyst shard → 1 blank rune | |
| Rune Inscriber recipe | Calcite/amethyst surrounding a diamond, with smooth basalt base; see the guide and recipe JSON | |
| Rune application payment | Existing physical-transfer essence/XP price; consumes one prepared rune; no second artifact | |
| Artifact consumption | One artifact when a new preparation enters its gate; physical extraction/transfer does not pay again | |
| Artifact Looting interaction | Listed absolute rare-drop chances, without a Looting multiplier | |
| World encounter frequency | Deterministic per-new-chunk selection values in [artifact implementation](implementation-artifacts.md) | |
| Prepared Rune finds | 0.5% per listed chest route, level I; found Phantom Mantle has fresh bonded wings | |

## Later scope decisions

| Subject | Current scope | Future detail needed |
| --- | --- | --- |
| Ordinary enchanting access | Lookup reads the live table tag. All 41 shipped custom enchantments remain altar-accessed; Rune application uses its own block | Exact custom enchantments to add to the ordinary table tag, if any |
| Minecraft Aetherial-tier artifacts | Optional reuse remains outside this implementation | Exact enchantment and upgrade level for each proposed artifact |
| Future enchantment intake | Names are preserved in the roster; undefined effects are not fabricated | Behavior, item support, levels and limits for each new entry |

## Client checks

Headless tests cover gameplay and payments. These rows need a rendered Minecraft client:

- [ ] Lookup's four independent filters fit the smallest supported GUI size and show Rune reference odds.
- [ ] All Rune powers share the approved tablet base; artifact sprites and Storm Plume match the reviewed art.
- [ ] Rune Inscriber displays both inputs, exact cost and refusal text; closing returns both items.
- [ ] Altar Artifacts tab displays all eight recipes and named materials; the output remains retrievable.
- [ ] Phantom Mantle wings appear beneath chestplate inventory models, including trims and exhausted wings.
- [ ] Aim Assist fires off course without wall detours; Vision blackout lasts 1.5 seconds.
- [ ] A marked Airborn hover starts, ends early or on user input, and drops without restarting flight.
- [ ] World relics remain visible after their shared claim and stay empty after reload.
- [ ] Drifting's pale trail is visible; Silent's opening chime is audible; Quiet's motes freeze nearby;
      Resonant plays two approach notes and does not spam them while the player stays nearby.
