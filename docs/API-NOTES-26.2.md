# 26.2 API facts verified in this repo

**The workspace notebook is `../VanillaStorage/docs/API-NOTES-26.2.md`, and it stays the place to *read*.**
This file is the other half of the rule in the workspace `CLAUDE.md`: a session works in one repo, so a fact
verified while building this mod is written down *here* rather than committed into a sibling. Fold anything
below into the shared notebook when you are actually working in VanillaStorage — until then it lives where it
was found.

Everything here was read out of the decompiled sources or the NeoForge sources jar in the shared Gradle cache,
and then confirmed by compiling against it. None of it is remembered.

**Cite these by title, not by number.** They deliberately carry no section numbers: numbering here would
collide with the shared notebook's, which is the confusion that left the first of them cited but unwritten.

---

## `DataComponents.UNBREAKABLE` is a `Unit`, and nothing records who set it

Verified while building Aetherial Enchanting's Unbreaking seal. This section was cited by that mod's
`CLAUDE.md` before it was written — the citation was real, the section was not. It is written now.

```java
public static final DataComponentType<Unit> UNBREAKABLE =
    register("unbreakable", b -> b.persistent(Unit.CODEC).networkSynchronized(Unit.STREAM_CODEC));
```

**It is `Unit`, not the 1.21-era record.** There is no `showInTooltip` flag on it any more, so code ported from
1.21 that writes `new Unbreakable(true)` does not compile, and code that reads a field off it has nothing to
read.

**The consequence that matters is not the shape but the absence.** `Unit` carries no data at all, so an item
that is unbreakable gives no answer to *who made it unbreakable*. A mod that writes the component and later
wants to take it back therefore cannot tell its own work from a datapack's, another mod's, or a creative-mode
item's — and stripping somebody else's unbreakability is not recoverable.

The fix is a marker component of the mod's own beside it, whose **presence is the signature**. Aetherial
Enchanting uses `aetherial:sealed_damage`, which doubles as the store for the damage the seal is holding:
an item that is unbreakable *without* the marker was never sealed by the mod and is never stripped by it.

---

## `BlockEvent.BreakEvent` does not exist at 26.2 — and a batch of use-time entity signatures

Verified while wiring Aetherial Enchanting's backlash to the four uses it attaches to. Every 1.21-era guide
names `BlockEvent.BreakEvent`; at 26.2 `BlockEvent` still exists and still holds `EntityPlaceEvent`,
`NeighborNotifyEvent` and the rest, but **the break hook has moved out of it into its own package**:

```java
net.neoforged.neoforge.event.level.block.BreakBlockEvent   // cancellable; getPlayer(), getPos(), getState()
```

The sibling `net.neoforged.neoforge.event.level.block` package also holds `CreateFluidSourceEvent` and
`CropGrowEvent`, so the pattern is that per-block events are moving out of the `BlockEvent` umbrella. Search
for the class name, not for `BlockEvent.`.

The others confirmed in the same pass, all of which differ from what a 1.21-era memory supplies:

| What you want | 26.2 signature | Trap |
| --- | --- | --- |
| Set an entity alight | `Entity.igniteForTicks(int)` | **There is no `igniteForSeconds`.** |
| Hurt an entity, server side | `LivingEntity.hurtServer(ServerLevel, DamageSource, float)` | Not `hurt(DamageSource, float)`. |
| Knock an entity back | `LivingEntity.knockback(double power, double xd, double zd, DamageSource, float damage)` | The three-argument form is gone; a source and an amount are required. |
| Apply a mob effect | `LivingEntity.addEffect(MobEffectInstance, @Nullable Entity source)` | — |
| Put an item on cooldown | `Player.getCooldowns().addCooldown(ItemStack, int)` | There is also an `Identifier` overload for cooldown *groups*. |
| The level's RNG from a listener | `level.getRandom()` | **`Level.random` is `protected`**, so the field that every tutorial uses will not compile outside the class. |

### Cancelling a hit's *enchantment* reduction without cancelling the hit

`LivingIncomingDamageEvent` can rewrite vanilla's damage reduction in place rather than only setting a final
amount:

```java
event.addReductionModifier(DamageContainer.Reduction.ENCHANTMENTS, (container, reduction) -> 0.0F);
```

`DamageContainer.Reduction` splits the reduction into `INVULNERABILITY`, `ARMOR`, `ENCHANTMENTS`,
`MOB_EFFECTS`, `ABSORPTION` and `INNATE_RESISTANCE`, and `IReductionFunction` is
`float modify(DamageContainer, float reductionIn)`. Zeroing `ENCHANTMENTS` leaves the plate working and turns
off only what the enchantments on it were contributing — which is what you want if the thing being punished is
an enchantment rather than the armour.

### `getEnchantmentsForCrafting` is the wrong read for "what is in use"

`EnchantmentHelper.getEnchantmentsForCrafting(stack)` resolves its component type through
`getComponentType(stack)`, which returns `STORED_ENCHANTMENTS` **for an enchanted book** and `ENCHANTMENTS` for
everything else. That is right for an anvil and wrong for anything asking what the held item is doing, because
a book in a player's hand would answer with the enchantments it is carrying. Read
`stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY)` directly for that question.

`ItemEnchantments` iterates through `keySet()` plus `getLevel(holder)`, or through `entrySet()` — but the
latter is `Set<Object2IntMap.Entry<Holder<Enchantment>>>` and drags **fastutil** in, which the unit-test
classpath does not carry. `keySet()` keeps a class testable.

### Suppressing one enchantment's `post_attack` for one hit — `Enchantment.doPostAttack`

Thorns' damage to the attacker is not code: it is a `post_attack` entry in `thorns.json`, `"enchanted":
"victim"` and `"affected": "attacker"`, rolling 1–5 damage and 2 points of item damage. **There is no event
between a defender's `LivingIncomingDamageEvent` and the call that applies it**, so replacing it for one
specific hit needs a mixin plus per-hit state to carry the decision across the gap.

**An earlier version of this section named the wrong target**, and the correction is the useful part:

- `EnchantmentHelper.doPostAttackEffectsWithItemSource` **delegates immediately** to
  `doPostAttackEffectsWithItemSourceOnBreak(ServerLevel, Entity, DamageSource, @Nullable ItemStack,
  @Nullable Consumer<Item>)`, and it is the latter that iterates the victim's equipment. A mixin on the
  former never sees the victim-side loop it was aimed at.
- **Nineteen classes** call into these effects by their own route — `LivingEntity`, `Player`, `Mob`,
  `AbstractArrow`, `ThrownTrident`, `EvokerFangs`, the fireballs, the wind charges, `IronGolem`, `Bee` and
  the rest. Picking any one entry point suppresses the thorns of a sword and not those of an arrow.

The choke point beneath all of them is the enchantment itself:

```java
// net.minecraft.world.item.enchantment.Enchantment  -- a record, so the mixin is a plain class
public void doPostAttack(ServerLevel serverLevel, int enchantmentLevel, EnchantedItemInUse item,
                         EnchantmentTarget forTarget, Entity victim, DamageSource damageSource)
```

Cancelling it at HEAD suppresses exactly one enchantment, on one item, for one hit — `item.itemStack()`
identifies the piece and `forTarget` separates the victim's effects from the attacker's. Two traps:

- **`doPostAttack` is overloaded**, the other being a static helper taking a `TargetedConditionalEffect`, so
  `method = "doPostAttack"` matches both and refuses to apply. Give the full descriptor.
- A descriptor that matches nothing is a **FATAL `InvalidInjectionException` at class load** when the mixin
  config sets `defaultRequire` to 1 — loud, unlike the `compatibilityLevel` trap. Worth deliberately
  breaking once: it is the only way to know the injection you *think* applied is not silently absent.

---

## Writing a gametest at 26.2 — registered in code, but not with `@GameTest`

Verified while pinning Aetherial Enchanting's thorns suppression. Every 1.21-era guide says `@GameTest` on a
static method in a `@GameTestHolder` class. **That is gone.** 26.x made tests a registry, and a mod files its
own on the mod bus:

```java
net.neoforged.neoforge.event.RegisterGameTestsEvent   // mod bus; only fired when gametests are enabled
    .registerEnvironment(Identifier, TestEnvironmentDefinition<?>...)  -> Holder<...>
    .registerTest(Identifier, GameTestInstance)
```

A `GameTestInstance` is an abstract class with `run(GameTestHelper)`, a `codec()` and a `TestData` record
carrying `structure`, `maxTicks`, `padding` and the environment holder. Points that cost time:

- **The environment is what the runner batches by.** Registering one per test gives a batch of one each and a
  world reset between every test. Register one for the mod and share it.
- **`GameTestInstance::info` is `protected`**, so `TestData.CODEC.forGetter(GameTestInstance::info)` does not
  compile from a subclass — the method reference is not through a subclass-typed receiver. Use a lambda whose
  parameter is typed as your own class.
- **The codec must be filed in `Registries.TEST_INSTANCE_TYPE`** (a `BuiltInRegistries` registry, so an
  ordinary `DeferredRegister`), because `GameTestInstance.DIRECT_CODEC` dispatches through it.
- **A lambda cannot be a codec field**, which is why vanilla's `FunctionGameTestInstance` names its body by
  key. Mirror that with a name-to-`Consumer` map if you want tests written in Java.

### The structure a test needs, and the one vanilla already ships

`TestData.structure` is required and **a missing structure fails the test** — `TestInstanceBlockEntity
.placeStructure()` returns false and the runner reports `test.error.structure.failure`. Structures load from
`data/<ns>/structure/<name>.nbt`; `.snbt` only works from the dev-only `testStructuresSourceDir`.

**`minecraft:empty` already exists** — `data/minecraft/structure/empty.nbt`, 1x1x1 of air. Use it with
`padding` for room rather than authoring an NBT file for a test that only needs somewhere to stand.

### 26.2 entity renames that bite in a test

| 1.21 | 26.2 |
| --- | --- |
| `EntityType.ZOMBIE` | **`EntityTypes.ZOMBIE`** — the holder class is `EntityTypes`, plural; `EntityType` is now only the type itself |
| `net.minecraft.world.entity.monster.Zombie` | **`net.minecraft.world.entity.monster.zombie.Zombie`** |

### Making a mob attack a player, and the trap in asserting the result

`Mob.doHurtTarget(ServerLevel, Entity)` is the attack path, and it calls `EnchantmentHelper
.doPostAttackEffects` **only `if (wasHurt)`**. So:

- **`GameTestHelper.makeMockPlayer(GameType.CREATIVE)` is invulnerable**, the hit never lands, and any test
  asserting "the attacker took no retaliation" passes for the wrong reason. Use `SURVIVAL`.
- **Assert the return value of `doHurtTarget`.** It is the difference between "the effect was suppressed" and
  "no effect ever ran", and those look identical from the outside.
- **Worn armour is damaged by the hit**, between a test copying a stack and the suppression being checked. A
  test comparing a stack to a copy of it is therefore comparing two stacks that have drifted apart — set
  `DataComponents.UNBREAKABLE` on the test's armour if the comparison itself is the thing under test.

