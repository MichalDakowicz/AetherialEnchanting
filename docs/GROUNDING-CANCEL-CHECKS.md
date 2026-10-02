# Grounding at its ceiling — client checks

The arithmetic is unit-tested and the chain is covered by five gametests, including that the config value can
be read at roll time. What still needs a client is everything a player actually sees: that the level is
reachable, that the surfaces describing it agree with what the roll does, and that the config switch is
findable and takes effect.

`/enchant` reaches declared ceilings, so Grounding 4 needs no altar to test.

| Check                                                                           | Expected                                                                                             |
| ------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------- |
| `/enchant` Grounding to 4 on a sword carrying Siphon                            | Accepted; tooltip shows Grounding IV coloured as an over-cap level                                   |
| Swing that sword many times with integrity remaining                            | **No backlash ever fires**; integrity does not drop                                                  |
| Same sword, Grounding 3 instead of 4                                            | Backlash still fires sometimes — the cancel is the last level, not level 3                           |
| Drain that sword's integrity to zero, then swing it many times                  | Backlash fires **rarely but does fire**; the pool still matters                                      |
| Hover the Grounding-4 sword and press K, select Siphon                          | Says it can turn on you, `0.00%`, **and the line explaining Grounding cancelled it** — no bare 0.00% |
| Same, on a sword with Grounding 3                                               | A non-zero percentage, and **no** cancelled line                                                     |
| Look up Grounding itself at IV                                                  | Still says it cannot backlash — the absent flavour row is now the only thing holding that            |
| Mods list → Aetherial Enchanting → Config                                       | A screen with one labelled toggle, not a raw translation key                                         |
| Turn `full_grounding_cancels_backlash` off, reload, swing the Grounding-4 sword | Backlash fires again, at about a tenth of the unstabilised rate                                      |
| Join a server with the key off while the client's own default is on             | Lookup odds match what the server actually rolls                                                     |
| `/reload` after editing the key in `serverconfig`                               | New value takes effect without restarting                                                            |

Examples:

```mcfunction
/enchant @s aetherial:siphon 1
/enchant @s aetherial:grounding 4
/give @s diamond_sword[enchantments={"aetherial:siphon":1,"aetherial:grounding":4},aetherial:integrity={current:0,max:40}]
```

The third line is the dry-pool case directly: a fully grounded sword with an empty pool, which should still
turn on you occasionally and is the one behaviour that keeps _the loan is always owed_ true.
