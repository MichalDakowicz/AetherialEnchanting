# 26.2 API facts verified in this repo

## Playtest correction hooks (2026-10-05)

Frostbite tint follow-up: `SubmitNodeCollection.submitModel(Model, Object, PoseStack, RenderType, int,
int, int, TextureAtlasSprite, int, ModelFeatureRenderer.CrumblingOverlay)` receives native color as its
third int argument. Normal and ordered model submissions converge there. A client-only argument modifier
can tint original bodies and layers once without replacing textures/geometry. `EntityRenderer` render-state
modifiers cover special renderers including Ender Dragon; that renderer bypasses `LivingEntityRenderer`
but submits the same entity render state with its models. Native ARGB alpha and existing dye tint must be retained.

Visible-blue correction: pinned `entity.vsh` uses `texelFetch(Sampler1, UV1, 0)` for overlay integer
coordinates, so extra atlas rows require no shader override. `entity.fsh` performs
`color.rgb = mix(overlayColor.rgb, color.rgb, overlayColor.a)` after texture/vertex tint and before lightmap;
texture alpha is untouched. Vertex multiplication cannot turn green/brown/dark texels visibly blue.
`OverlayTexture` allocates `DynamicTexture(String, int width, int height, boolean)` with 16x16 pixels,
fills its original 16 rows and uploads once. `NativeImage.setPixel` accepts ARGB and converts to ABGR itself.
Native red rows use `0xB2FF0000`; white alpha is `(int)((1 - u/15f * .75f) * 255)`.
Frost extends height to 33 and initializes added rows before that upload: 16 normal, 17 hurt, 18–32 each
white-flash level. Compose both overlay blends into one RGBA texel; keep rows 0–15 intact. Model submission's
second int is overlay coordinates (argument ordinal 1), while native tinted color stays unchanged.

Quickstripper hold follow-up: `Entity.pick(range, 1, false)` reads `getViewVector(1)`, and the living
override of `getViewYRot(1)` reads `yHeadRot`. Movement packets update player `yRot`/`xRot` through
`absSnapTo`, not head yaw. `Entity.getLookAngle()` uses current `getXRot()`/`getYRot()` directly, so a
block ray built from that vector follows the actual camera rather than a stale server head orientation.

Quickstripper integrated-client follow-up: pinned `Entity.equals(Object)` compares `getId()` and
`hashCode()` returns that same numeric ID. Integrated server and client player instances share the ID
and JVM, so static equality-keyed player maps can merge their distinct stacks/state. Pinned Guava 33.6.0-jre
`MapMaker.weakKeys().makeMap()` is concurrent and uses `==` for keys, retaining weak lifetime with identity
isolation. A synchronized `WeakHashMap` only adds thread safety; it retains the incorrect equality relation.

Verified against the pinned 26.2.0.63 sources and live game tests:

- `BaseFireBlock.entityInside(BlockState, Level, BlockPos, Entity, InsideBlockEffectApplier, boolean)`
  queues CLEAR_FREEZE, FIRE_IGNITE and contact damage after ignition. `InsideBlockEffectApplier.StepBasedCollector`
  applies that real path headlessly. `BlockState.isFaceSturdy(..., Direction.UP)` distinguishes supported floor fire.
- `Entity.thunderHit(ServerLevel, LightningBolt)` increments fire ticks before lightning damage; that damage
  source carries no direct bolt entity. Caster protection therefore requires identifying the actual bolt at
  thunderHit. `LightningBolt.spawnFire(int)` tests `BlockState.canSurvive(LevelReader, BlockPos)` for both
  primary and random fire cells; excluding caster cells there preserves native fire counts and other cells.
- `ThrowableProjectile` supplies gravity, drag and swept block/entity collision. Native near-camera throwable
  rendering hides its first two ticks; a melee shatter projectile must override that distance check.
- `RenderTypes.entityCutout(Identifier)` is the uncullable entity type; `entityCutoutNoCull` does not exist.
  `RegisterRenderStateModifiersEvent` lives in `neoforge.client.renderstate`. The documented generic
  `TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>` supports all living renderers.
  `EntityRenderState.partialTick` is public; `EntityRenderersEvent.AddLayers` supplies registered entity renderers.
- `ProjectileUtil.getHitResultOnViewVector` samples previous rotation (partial tick zero); `Player.pick(range,
  1.0F, false)` samples current block aim. Real held-use ticks verified the Quickstripper fix.
- `DamageTypeTags.NO_KNOCKBACK` prevents the native hurt knockback path; Shepherd's custom damage type joins it.
- `LevelChunk.setBlockState` invokes `BlockEntity.preRemoveSideEffects` for server block-type replacement,
  including creative removal and explosions. Default removal drops Container custody. Non-Container owned
  stacks need their own removal override; loot appenders must not also drop those same stacks.
- Multiple ADD_MULTIPLIED_TOTAL attribute modifiers multiply independently: Stagger III and 25% Frostbite
  produce base speed × 0.45 × 0.75. Separate IDs allow independent expiry.

## Rune Inscriber state and render clocks

Verified against pinned sources and the compiled headless fixtures:

- A `ShapedComponentBlock` can implement `EntityBlock` without changing its collision/model assets.
  `new BlockEntityType<>(factory, validBlock)` and a type-checked `getTicker` register the new workstation entity.
- `SimpleContainer.setChanged()` can notify the owning block entity; physical input stacks serialize with
  `ValueOutput.store(key, ItemStack.CODEC, stack)` and load through `ValueInput.read`.
- Rich stack snapshots require `ItemStack.CODEC.encodeStart(registries.createSerializationContext(NbtOps.INSTANCE),
  stack)` in update tags, because enchantment holders need registry-aware ops. Disk saves need only real inputs.
- `Slot.mayPickup(Player)` and `mayPlace(ItemStack)` plus the menu's `quickMoveStack` guard block input changes;
  closing every `RuneMenu` at the chosen position after setting its busy state preserves workstation custody.
- `AbstractContainerMenu.clearContainer` removes each input and refunds through `dropOrPlaceInInventory`.
  For a living plain mock `Player`, that helper does not return the stack; its refund branch requires
  `ServerPlayer`. Use `makeMockServerPlayerInLevel()` and remove it from the player list in `finally` when
  testing inventory refunds. A menu whose original entity was removed/replaced must not refund dropped inputs.
- `Block.getDrops` delegates to the overridden `getDrops(BlockState, LootParams.Builder)`; append the two actual
  stacks from `LootContextParams.BLOCK_ENTITY`, never the presentation-only Rune copy.
- The 26.2 renderer uses separate `extractRenderState` and `submit` calls. Two `ItemStackRenderState` objects
  can display the target and physical carrier with independent transforms; both sample the same server clock.

## Phantom Mantle inventory underlay geometry

Verified against pinned NeoForge 26.2.0.63 sources for the inventory alignment change:

- `ItemStackRenderState` owns private `activeLayerCount` and `LayerRenderState[] layers`; a client-only
  accessor can select precisely the layers appended by the Elytra resolver before the chestplate resolves.
- `LayerRenderState.prepareQuadList()` returns its mutable per-render list; `setExtents(Supplier<Vector3fc[]>)`
  updates bounds. Baked quad records and their vertex vectors are shared model data and must be copied.
- `BakedQuad` stores four `Vector3fc` positions, four packed UVs, direction, material, baked normals and
  baked colors. `UVPair.pack`, `unpackU` and `unpackV` use two packed float bit patterns.
- `ItemModelGenerator` extrudes sprites between model Z 7.5/16 and 8.5/16 with axis-aligned faces. Front
  faces span Y 0..1 and full sprite UVs; source texture rows increase while model Y decreases.
- `SpriteContents.getUniqueFrames()` and `isTransparent(frame, x, y)` expose alpha occupancy; find the first
  visible row over all frames. Both pinned Elytra sprites are 16x16 and start at row 2.
- GUI generated items have no GUI transform override in the pinned parent. Subtracting 1/16 from copied
  model Y moves the wing art down one native inventory pixel without moving the foreground chestplate.

**The workspace notebook is `../VanillaStorage/docs/API-NOTES-26.2.md`, and it stays the place to _read_.**
This file is the other half of the rule in the workspace `CLAUDE.md`: a session works in one repo, so a fact
verified while building this mod is written down _here_ rather than committed into a sibling. Fold anything
below into the shared notebook when you are actually working in VanillaStorage — until then it lives where it
was found.

Everything here was read out of the decompiled sources, NeoForge sources jar or cited third-party source,
and then confirmed by compiling against it. None of it is remembered.

## Static custom block models and shapes

Verified against `minecraft-patched-26.2.0.63-sources.jar` while adding provisional component art:

- `BlockModelGenerators.createNonTemplateModelBlock(Block)` emits a simple blockstate reference to
  `ModelLocationUtils.getModelLocation(block)` without generating the referenced model. This lets committed
  main-resource JSON models survive datagen. `ModelProvider.ItemInfoCollector.finalizeAndValidate()` supplies
  missing block-item definitions using that block model; standalone items still need explicit generation.
- `BlockBehaviour.getShape(BlockState, BlockGetter, BlockPos, CollisionContext)` is a protected `VoxelShape`
  method. Its default `getCollisionShape` uses `state.getShape(level, pos)` when collision is enabled, so one
  static shape can define both selection and collision. `Block.box` takes coordinates in 0–16 and scales them
  to world units. `Shapes.or(VoxelShape, VoxelShape...)` joins and optimizes these boxes. Static shapes can use
  vanilla's state cache without `dynamicShape()`.
- `BlockBehaviour.Properties.noOcclusion()` sets `canOcclude = false`. It prevents non-cube components from
  hiding adjacent cube faces; it does not disable collision. Alpha in the flame sprite chooses cutout rendering
  as documented under the shared notebook's **There is no `render_type` in a 26.2 block model**.
- When migrating generated cube models to main resources, remove the obsolete generated JSON copies before
  the first datagen run: `processResources` runs before datagen and rejects duplicate resource paths.

## Adaptive block-entity drawer rendering and facing

Verified against the pinned patched sources and vanilla item model JSONs while redesigning Ritual Storage:

- `BlockEntityRendererProvider.Context.font()` supplies the `Font`, used by vanilla's `AbstractSignRenderer`.
  `OrderedSubmitNodeCollector.submitText(PoseStack, float x, float y, FormattedCharSequence, boolean dropShadow,
Font.DisplayMode, int lightCoords, int color, int backgroundColor, int outlineColor)` submits world text.
  A negative Y pose scale converts the font's downward pixel coordinates to upward block coordinates.
- `submitCustomGeometry(PoseStack, RenderType, SubmitNodeCollector.CustomGeometryRenderer)` captures the pose
  for a later callback receiving `PoseStack.Pose` and `VertexConsumer`. `RenderTypes.entityCutout(Identifier)`
  accepts a standalone texture PNG. Its quad vertices need position, color, UV, overlay, packed light and normal;
  `addVertex(PoseStack.Pose, float, float, float)` and `setNormal(PoseStack.Pose, float, float, float)` transform
  through the captured pose. This is a render submission, not a write into the block texture atlas.
- `ItemModelResolver.updateForTopItem(ItemStackRenderState, ItemStack, ItemDisplayContext, Level, LivingEntity,
int)` resolves a live item model; `ItemStackRenderState.submit(PoseStack, SubmitNodeCollector, int light,
int overlay, int outlineColor)` draws it later. Vanilla `item/generated` has `fixed` rotation `[0,180,0]`
  and scale `[1,1,1]`; vanilla item frames use `ItemDisplayContext.FIXED` and an outer scale to size the sprite.
- `BlockStateProperties.HORIZONTAL_FACING` is `EnumProperty<Direction>`. Override protected
  `createBlockStateDefinition(StateDefinition.Builder<Block, BlockState>)`, public
  `getStateForPlacement(BlockPlaceContext)`, and protected `rotate(BlockState, Rotation)` /
  `mirror(BlockState, Mirror)`. `BlockPlaceContext.getHorizontalDirection().getOpposite()` faces the player.
- `MultiVariantGenerator.dispatch(Block, Variant)` with
  `BlockModelGenerators.plainVariant(ModelLocationUtils.getModelLocation(block))` and
  `.with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING)` emits the four rotated blockstate variants while
  retaining the committed custom model. `BlockState.canOcclude()` reads the registered occlusion property.

Ritual Storage's NeoForge container wrapper marks `setChanged()` on committed automation transfers. Its
display update therefore belongs in the block entity's override, not only in private insertion helpers.
Snapshot gametests verify the stored totals and reservations; they do not prove client packet delivery or pixels.

## Client lookup screens and key bindings

For grouped lookup rows, verified against Minecraft 26.2 patched sources and FancyModLoader
11.0.16 sources: `EnchantmentTags.TREASURE` and `EnchantmentTags.CURSE` are enchantment tags;
`Font.plainSubstrByWidth(String, int)` clips names to a measured pixel width;
`ModList.get().getModContainerById(String)` returns an optional mod container, whose
`getModInfo().getDisplayName()` supplies the mod's display name. A registry namespace may have no
loaded mod container, so the lookup falls back to the namespace.
`Font.substrByWidth(FormattedText, int)` clips styled text to a pixel width and returns
`FormattedText`; `Language.getInstance().getVisualOrder(FormattedText)` converts it to the
`FormattedCharSequence` accepted by `GuiGraphicsExtractor.text(Font, FormattedCharSequence, int, int, int)`.
`ComponentUtils.mergeStyles(MutableComponent, Style)` applies the tooltip name's root style to a
description copy without appending the level numeral.

Verified against NeoForge 26.2.0.63's merged sources while building the enchantment lookup:

- The current screen is `Minecraft.getInstance().gui.screen()`. The screen methods live on `gui`,
  including `pushScreenLayer(Screen)`, `popScreenLayer()` and `setScreen(Screen)`.
- Use a **screen layer** for an inventory lookup. `setScreen` calls the previous screen's `removed`,
  and `AbstractContainerScreen.removed` calls `menu.removed(player)`. Pushing a layer preserves the
  container underneath; the default `Screen.onClose()` pops it again.
- `AbstractContainerScreen.getHoveredSlot()` is public. Copy its item before opening a lookup.
- `KeyMapping` takes a `KeyMapping.Category`, such as `Category.INVENTORY`. Register via
  `RegisterKeyMappingsEvent`; consume world clicks on `ClientTickEvent.Post`.
- GUI key input arrives through `ScreenEvent.KeyPressed.Pre.getKeyEvent()`. Convert with
  `InputConstants.getKey(KeyEvent)` and use `isActiveAndMatches` to respect modifiers and rebinding.
  Mouse bindings use `ScreenEvent.MouseButtonPressed.Pre` and `InputConstants.Type.MOUSE.getOrCreate`.
- `ScrollableLayout(Minecraft, Layout, int, ReserveStrategy)` handles clipping, scroll input and
  keyboard navigation. Arrange its content, position it, and add its widgets with `visitWidgets`.
- Override `Screen.extractRenderState(GuiGraphicsExtractor, int, int, float)`, not the old `render`.
  `EditBox` and `MultiLineTextWidget` retain their font/component constructors.
- **`pushScreenLayer` is not `setScreen` minus the teardown.** `setScreen` also calls
  `mouseHandler.releaseMouse()` and `KeyMapping.releaseAll()`; `pushScreenLayer` calls neither, it only
  pushes and `init`s. Pushed over a container that is harmless, because the container released the mouse
  already. Pushed from **no screen at all** it leaves the game in a state that is neither: the cursor is
  still captured so nothing is clickable and `screen.mouseMoved` is fed a locked centre, while
  `KeyboardHandler`'s `handlesGameInput = gui.screen() == null` is already false so `KeyMapping` never
  goes down and walking is dead. Only `MouseHandler.handleAccumulatedMovement`'s `isMouseGrabbed()` branch
  survives, so the camera turns under an unreachable panel. Use a layer only where there is a screen
  underneath worth preserving.
- **`Screen.init(int, int)` calls `setInitialFocus()` itself**, and so does `rebuildWidgets()`, so deleting
  a `setInitialFocus(widget)` call does not stop a page auto-focusing. The no-arg default tab-focuses the
  first widget whenever `minecraft.getLastInputType().isKeyboard()` — which is exactly true of a page opened
  by a key binding, so the binding's own character lands in a focused `EditBox`. Override the no-arg method
  to suppress it. (`Gui.setScreen` sets `InputType.NONE` when no screen was open, so only the layer path
  actually hits this.)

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
that is unbreakable gives no answer to _who made it unbreakable_. A mod that writes the component and later
wants to take it back therefore cannot tell its own work from a datapack's, another mod's, or a creative-mode
item's — and stripping somebody else's unbreakability is not recoverable.

The fix is a marker component of the mod's own beside it, whose **presence is the signature**. Aetherial
Enchanting uses `aetherial:sealed_damage`, which doubles as the store for the damage the seal is holding:
an item that is unbreakable _without_ the marker was never sealed by the mod and is never stripped by it.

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

| What you want                   | 26.2 signature                                                                           | Trap                                                                                                         |
| ------------------------------- | ---------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------ |
| Set an entity alight            | `Entity.igniteForTicks(int)`                                                             | **There is no `igniteForSeconds`.**                                                                          |
| Hurt an entity, server side     | `LivingEntity.hurtServer(ServerLevel, DamageSource, float)`                              | Not `hurt(DamageSource, float)`.                                                                             |
| Knock an entity back            | `LivingEntity.knockback(double power, double xd, double zd, DamageSource, float damage)` | The three-argument form is gone; a source and an amount are required.                                        |
| Apply a mob effect              | `LivingEntity.addEffect(MobEffectInstance, @Nullable Entity source)`                     | —                                                                                                            |
| Put an item on cooldown         | `Player.getCooldowns().addCooldown(ItemStack, int)`                                      | There is also an `Identifier` overload for cooldown _groups_.                                                |
| The level's RNG from a listener | `level.getRandom()`                                                                      | **`Level.random` is `protected`**, so the field that every tutorial uses will not compile outside the class. |

### Cancelling a hit's _enchantment_ reduction without cancelling the hit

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
  breaking once: it is the only way to know the injection you _think_ applied is not silently absent.

**Thorns is the only vanilla enchantment whose `post_attack` declares `"enchanted": "victim"`.** Checked by
reading every `data/minecraft/enchantment/*.json`: five carry a `post_attack` at all — `thorns`, `wind_burst`,
`fire_aspect`, `channeling`, `bane_of_arthropods` — and the other four are attacker-side. So an
`EnchantmentTarget.VICTIM` check is a cheap first guard that today rules out everything else in the game. It is
**not** a licence to skip matching the enchantment itself, because a datapack can add a second one, and
cancelling `doPostAttack` cancels that enchantment's whole `post_attack`.

**The two identities that make per-hit state possible at all**, both load-bearing and neither obvious:

| Claim                                                                                                | Why it holds                                                                                                                                                                                                                                                                           |
| ---------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `EnchantedItemInUse.itemStack()` **is the same `ItemStack` instance** as `owner.getItemBySlot(slot)` | `runIterationOnEquipment` is literally `for (slot : EquipmentSlot.VALUES) runIterationOnItem(owner.getItemBySlot(slot), slot, owner, method)`. This is what lets a suppression compare stacks by `==`, which is the only comparison that tells two identically-enchanted pieces apart. |
| `holder.value() == this` inside the mixin                                                            | One `Enchantment` instance per registry entry, so a `Holder` captured at roll time and the `this` the mixin sees are the same object.                                                                                                                                                  |

Note `EquipmentSlot.VALUES` — the cached array is public at 26.2, and it is what vanilla iterates.

**No `post_attack` effect is handed the damage amount, and that is a design constraint rather than a detail.**
The signature above is the whole of what a dispatched effect gets: the victim and the `DamageSource`. That is
enough to set something alight, apply an effect or deal a flat figure, and **not** enough to take a fraction of
the blow that just landed. An enchantment that needs to know _how hard_ the hit was cannot be data-driven at
this version; it has to live on the game bus instead, against the damage events below. This is the fact that
decided the architecture of this mod's own enchantments.

---

## Where in the damage pipeline each NeoForge event sits, and what is knowable at each

Verified against the patched `LivingEntity.actuallyHurt` and `LivingEntity.hurtServer`. Three events, and
picking the wrong one produces code that is subtly wrong rather than broken:

| Event                       | Where                                                                                                   | What it can do                                                                                                                                                                                            |
| --------------------------- | ------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `LivingIncomingDamageEvent` | before _any_ reduction is computed                                                                      | cancellable; `setAmount`, `setInvulnerabilityTicks`, `addReductionModifier(...)`. The amount here is **what was aimed**, not what will land.                                                              |
| `LivingDamageEvent.Pre`     | **after** armour and magic absorption are computed, **before** absorption hearts and before `setHealth` | `getNewDamage()` / `setNewDamage(float)`. The first point at which _"this hit would be fatal"_ is a statement rather than a guess, and the last at which a hit can still be nullified.                    |
| `LivingDamageEvent.Post`    | after health has moved                                                                                  | **read-only — there is no setter on it.** `getHealthDamage()` is the damage actually taken off health; also `getInflictedDamage()`, `getBlockedDamage()`, `getShieldDamage()`, `getReduction(Reduction)`. |

The ordering inside `actuallyHurt`, in vanilla's own comments: set the `ARMOR` reduction, compute magic
absorption, **fire `Pre`**, capture the inflicted damage, split off absorption hearts, `setHealth`. `Post` is
fired later, back up in `hurtServer`.

`Post` also runs **after `die(source)`**, not merely after `setHealth`. A lethal hit's normal drops have
already run by then. `Mob.dropFromLootTable(ServerLevel, DamageSource, boolean)` clears the mob's custom
loot-table override after calling its superclass, so a second loot roll on `Post` must capture the table and
seed on `Pre` if it is meant to preserve the custom table used for the lethal hit.

For an extra mob-table roll, `Mob.getLootTable()` returns an `Optional<ResourceKey<LootTable>>`, and
`Mob.getLootTableSeed()` returns its `long` seed. `LootTable.getRandomItems(LootParams, long)` accepts that
seed and runs NeoForge's loot modifier hook. Vanilla's `LivingEntity.dropFromLootTable` builds the `ENTITY`
parameter set with the victim, origin, damage source, attacker, direct attacker and, for a player kill,
`LAST_DAMAGE_PLAYER` plus the player's luck. `Entity.spawnAtLocation(ServerLevel, ItemStack)` creates the
ground item and respects NeoForge's active drop capture. These signatures were checked in the patched
Minecraft sources while implementing Pilfer.

`Player.doSweepAttack(Entity, float, DamageSource, float, AABB)` owns the sweep-target loop and calls
`LivingEntity.hurtServer(ServerLevel, DamageSource, float)` for each target. It reuses the primary hit's
damage source, so a damage event alone cannot distinguish a sweep target from a direct hit.

Two traps worth stating outright:

- **Killing the entity during `Pre` throws.** Vanilla asserts `!this.dead` immediately after the hook with a
  `Preconditions.checkArgument`, and the message names the alternatives: use `LivingIncomingDamageEvent` or
  `LivingDamageEvent.Post`.
- **Judging "would this be fatal" on `LivingIncomingDamageEvent` is wrong**, and wrong in the direction that
  looks like it works: the figure there has not met armour yet, so a save triggered on it fires for hits the
  player's own plate was going to absorb.

---

## A mod's own enchantments are datapack files — and the "where does it come from" field already exists

Enchantments are a datapack registry at 26.2, so there is **no `DeferredRegister` for them**. A mod's own ship
as JSON under `data/<modid>/enchantment/`, and generating them beats hand-writing because the item tags and
slot groups are then resolved against the real registries at generation time — a typo becomes a build failure
instead of an enchantment that silently applies to nothing.

```java
// the provider, for the SERVER datagen run
RegistrySetBuilder builder = new RegistrySetBuilder().add(Registries.ENCHANTMENT, AeEnchantments::bootstrap);
new DatapackBuiltinEntriesProvider(output, RegistryPatchGenerator.createLookup(registries, builder), Set.of(MOD_ID));

// the bootstrap, per entry -- note build() takes the Identifier, not the ResourceKey
context.register(SIPHON, Enchantment.enchantment(
    Enchantment.definition(items.getOrThrow(ItemTags.SWORD_ENCHANTABLE), weight, maxLevel,
        minCost, maxCost, anvilCost, EquipmentSlotGroup.MAINHAND)).build(SIPHON.identifier()));
```

`DatapackBuiltinEntriesProvider` is NeoForge's (`net.neoforged.neoforge.common.data`);
`RegistryPatchGenerator` and `RegistrySetBuilder` are vanilla's.

**`#minecraft:in_enchanting_table` is the per-enchantment source field**, and it already exists — at
`data/minecraft/tags/enchantment/in_enchanting_table.json`. A design that wants "where each enchantment can be
obtained, declared per enchantment" does **not** need a registry of its own for it: absence from that tag means
the enchanting table will never roll it, so an enchantment obtainable only by a mod's own machine simply stays
out, and making one table-rollable later is one line of a datapack. The sibling tags in the same folder answer
the neighbouring questions — `treasure`, `non_treasure`, `tradeable`, `on_random_loot`, `on_mob_spawn_equipment`,
`tooltip_order`, `curse` and the `exclusive_set/*` group.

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

| 1.21                                        | 26.2                                                                                                           |
| ------------------------------------------- | -------------------------------------------------------------------------------------------------------------- |
| `EntityType.ZOMBIE`                         | **`EntityTypes.ZOMBIE`** — the holder class is `EntityTypes`, plural; `EntityType` is now only the type itself |
| `net.minecraft.world.entity.monster.Zombie` | **`net.minecraft.world.entity.monster.zombie.Zombie`**                                                         |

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

---

## `AbstractContainerScreen.imageWidth` and `imageHeight` are `final` at 26.2

Verified while building the altar's structure panel, and it is a compile error rather than a subtle one — which
is the only reason it is worth a section: every 1.21-era guide and answer sets them in the constructor body.

```java
protected final int imageWidth;   // net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
protected final int imageHeight;

public AbstractContainerScreen(T menu, Inventory inventory, Component title)                       // 176 x 166
public AbstractContainerScreen(T menu, Inventory inventory, Component title, int width, int height)
```

Pass the size to the five-argument constructor. There are also `getImageWidth()` / `getImageHeight()`, and
NeoForge's older `getXSize()` / `getYSize()` are deprecated in favour of them.

`inventoryLabelY` is still a mutable field, but a screen that overrides `extractLabels` **without calling
`super`** never draws vanilla's title or inventory labels at all — so hiding the "Inventory" label by moving it
off-screen is dead code in that case.

### How much room a screen actually has: 320×240, and not one pixel more

`Window` picks the largest integer GUI scale for which the window is still at least **320×240** in GUI pixels,
so a player on Auto always has that much and may have far more — and a player who forces a high scale on a small
window has exactly that much. **A screen larger than 320×240 is one some players cannot see all of, and nothing
tells the mod so**: there is no callback, no clipping, no warning. The bottom is simply missing.

For scale, vanilla's own containers: the double chest is **222** tall, the creative inventory 195, the anvil 166.
222 is the practical ceiling, because it is the tallest thing players have ever had to make room for.

The player's inventory block is **fixed at 84** — `3 * 18 + 4 + 18` of slots plus a gap — which is most of the
budget before a mod has drawn anything. In AetherialEnchanting that arithmetic is what forced the altar onto
tabbed pages: a structure panel, one ritual and the inventory come to 368 stacked, and any two of the three fit.

**Compute the height in a game-free class and unit-test the bound.** `imageHeight` is final (below), so the size
is decided before the screen object exists, which is exactly the kind of arithmetic that is easy to get wrong
and invisible until someone opens it. `AltarLayoutTest` is the shape: assert against 320×240, against vanilla's
222, and that no block overruns the one below it.

### Slots, and the button click that can carry a whole selection

`addStandardInventorySlots(Container, int left, int top)` lays out the player's 3x9 grid and hotbar at vanilla's
own spacing, so a menu only places its own slots. The grid is `9 * 18 = 162` wide, which is what fixes the panel
width a custom screen has to centre it in.

**`ServerboundContainerButtonClickPacket.buttonId` is a `VarInt` at 26.2**, not a byte:

```java
public record ServerboundContainerButtonClickPacket(int containerId, int buttonId) ... {
    public static final StreamCodec<FriendlyByteBuf, ServerboundContainerButtonClickPacket> STREAM_CODEC =
        StreamCodec.composite(ByteBufCodecs.CONTAINER_ID, ..., ByteBufCodecs.VAR_INT, ...);
}
```

So `clickMenuButton(Player, int)` can receive **any int**, and a whole multi-select can ride in it as a bitmask
rather than needing a payload or a synced data slot. The client sends one with
`minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id)`. The server must still rebuild whatever
the bits index into from its own state and ignore bits outside that range — the id is player input.

`DataSlot`/`ContainerData` remain the tool for state the _server_ changes while the screen is open; they are the
wrong tool for a transient selection, which the client owns and only has to send once.

### `mouseClicked` is `(MouseButtonEvent, boolean)` at 26.2

Renamed from 1.21's `(double mouseX, double mouseY, int button)`. The old signature **still compiles** as a new
method of its own and simply never runs, which is the worst failure mode a rename can have. `@Override` is what
turns it into a build error. `MouseButtonEvent` is a record carrying `x()`, `y()`, `button()` and `modifiers()`;
the second parameter is whether this was a double click.

---

## `Player.totalExperience` is not the player's experience

It looks like the spendable balance and is not, because **`giveExperienceLevels` never touches it**:

```java
public void giveExperienceLevels(int amount) {
    ...
    this.experienceLevel = IntMath.saturatedAdd(this.experienceLevel, amount);   // totalExperience untouched
```

The enchanting table, the anvil and `/xp levels` all go through that, so the field drifts from the truth the
moment a player touches a vanilla surface. `giveExperiencePoints` _does_ keep it in step, and takes a negative
argument to charge — clamping `totalExperience` at zero as it goes.

The trustworthy reading is derived from `experienceLevel` and `experienceProgress`, and that needs the size of
every bar below the current one. **`getXpNeededForNextLevel()` cannot give it** — it only ever answers for the
level the player is standing on:

```java
public int getXpNeededForNextLevel() {
    if (this.experienceLevel >= 30) return 112 + (this.experienceLevel - 30) * 9;
    return this.experienceLevel >= 15 ? 37 + (this.experienceLevel - 15) * 5 : 7 + this.experienceLevel * 2;
}
```

So a mod that wants to charge in **points** has to mirror that curve and sum it. `ExperiencePoints` in
AetherialEnchanting does, pinned by a test asserting the three totals every player knows: 0 at level 0, 315 at
15, 1395 at 30.

**Why it matters beyond correctness:** a price in _levels_ is not a fixed quantity. The bar from 29 to 30 is 109
points and the bar from 0 to 1 is 7, so "five levels" costs a late-game player roughly eight times what it costs
a new one for the same service. Vanilla accepts that; a mod pricing its own rituals need not.

---

### A menu with no slots is fine, and needs two answers anyway

`quickMoveStack(Player, int)` and `stillValid(Player)` are abstract on `AbstractContainerMenu` whatever the slot
count. Returning `ItemStack.EMPTY` is correct for the first; the second has a protected static helper,
`stillValid(ContainerLevelAccess, Player, Block)`, which checks the block is still there and the player still
near it.

### Menus backed by `BaseContainerBlockEntity`

At 26.2, `BaseContainerBlockEntity` implements `Container` and `MenuProvider`; subclasses implement its protected
`createMenu(int, Inventory)` hook. The inherited public `createMenu(int, Inventory, Player)` checks whether the
provider may open before calling that hook. A menu can therefore use the block entity as its server-side
container, while `writeClientSideData(AbstractContainerMenu, RegistryFriendlyByteBuf)` sends the block position
that the `IMenuTypeExtension` factory reads in its client constructor.

### Sending state to a screen without building a networking subsystem

`ServerPlayer.openMenu(MenuProvider, Consumer<RegistryFriendlyByteBuf>)` writes extra data that the client
constructor reads, matched by registering the type with `IMenuTypeExtension.create(IContainerFactory)`. That is
enough for a **snapshot at open** — no payload, no handler, no registration. It buys nothing for state that has
to change while the screen is open, which still needs a real payload.

The buffer is strictly ordered: the client constructor must read exactly what the opener wrote, in order. A
field written but not read leaves the reader pointing at the wrong bytes rather than throwing, so the failure is
wrong values on a screen rather than an exception — worth a round-trip test.

**`createMenu` runs before the extra-data writer**, verified in `ServerPlayer.openMenu`:

```java
AbstractContainerMenu menu = provider.createMenu(this.containerCounter, this.getInventory(), this);
...
var extraData = FriendlyByteBufUtil.writeCustomData(buffer -> {
    provider.writeClientSideData(menu, buffer);      // Neo's hook, handed the menu just built
    if (extraDataWriter != null) extraDataWriter.accept(buffer);
}, registryAccess());
```

That ordering matters whenever the state being sent is _derived_ rather than stored. A writer that recomputes it
takes a **second, later reading** than the one the server menu is holding — an extra computation per open, and
two answers whose agreement depends on callback order. **Prefer `IMenuProviderExtension.writeClientSideData`**,
which is handed the menu, so there is exactly one value and the client is sent the same one the server has. The
`Consumer<RegistryFriendlyByteBuf>` overload is for data that does not come from the menu at all.

---

## Per-player state: `AttachmentType` at 26.2, and the sync overload that leaks it

Verified while building the essence bank in `AeAttachments`. Three things differ from every 1.21-era example,
and two of them fail in ways that are not compile errors.

**`serialize` takes a `MapCodec`, not a `Codec`.** This one at least fails loudly:

```java
public Builder<T> serialize(MapCodec<T> codec) { ... }        // 26.2
```

So `RecordCodecBuilder.mapCodec(...)` rather than `.create(...)`. A plain `Codec` no longer compiles.

**`copyOnDeath()` throws unless a serializer is already set**, so the builder chain only works in one order —
`serialize(...)` first, then `copyOnDeath()`. Reversed, it is an `IllegalStateException` at registration:

```java
public Builder<T> copyOnDeath() {
    if (this.serializer == null)
        throw new IllegalStateException("copyOnDeath requires a serializer");
    ...
}
```

**`sync(StreamCodec)` sends to everyone who receives the holder, which for a player attachment is every other
player watching them.** The one-argument overload is `sync((holder, to) -> true, streamCodec)`, and
`AttachmentSync.syncEntityUpdate` builds the recipient list from `chunkMap.getPlayersWatching(entity)` — plus
the player themselves, since "players do not track themselves". So the convenient overload broadcasts private
per-player state across the server, and nothing warns about it. For state that belongs to one person, use the
predicate overload and narrow it to the holder:

```java
.sync((holder, to) -> holder == to, ESSENCE_STREAM_CODEC)
```

**What syncing buys is worth knowing:** `AttachmentHolder.setData` calls `syncData(type)` itself, so a synced
attachment needs **no payload, no handler and no resend cadence of the mod's own** — the client copy is correct
the instant the server writes. That is a materially better deal than riding a menu's extra-data buffer (see the
section above), which is a snapshot taken once when a screen opens.

**But `getData` is not a pure read, and this note used to say it was.** Verified against
`AttachmentHolder.getData` at 26.2: on a _miss_ it materialises the default and syncs it.

```java
public final <T> T getData(AttachmentType<T> type) {
    T ret = (T) getAttachmentMap().get(type);
    if (ret == null) {
        ret = type.defaultValueSupplier.apply(getExposedHolder());
        attachments.put(type, ret);
        syncData(type);                                   // the FIRST read writes and syncs
    }
    return ret;
}
```

So the **first** read of a synced attachment on a holder that has never had one behaves exactly like a write.
Every read after it is a map hit and syncs nothing. `getExistingDataOrNull` is the read that never
materialises, and it is the only one that is genuinely free of side effects.

### The trap this leaves in gametests

**`GameTestHelper.makeMockServerPlayer` returns a `ServerPlayer` with a null `connection`**, and
`AttachmentSync.syncUpdate` dereferences it with no null check:

```java
for (var player : players) {
    if (type.syncHandler.sendToPlayer(holder.getExposedHolder(), player)) {
        if (player.connection.hasChannel(SyncAttachmentsPayload.TYPE)) {   // NPE on a mock
```

So **writing a synced attachment on a mock server player throws**, and any API typed on `ServerPlayer` to keep
client-side writes from compiling is therefore unreachable from a gametest. `makeMockPlayer` is safe — it
returns a plain anonymous `Player`, which is not a `ServerPlayer` and is not tracked by anyone, so the sync path
short-circuits on an empty recipient list before it touches a connection.

`makeMockServerPlayerInLevel()` does build a real `Connection`, but it is `@Deprecated(forRemoval = true)` and
calls `playerList.placeNewPlayer(...)` — it puts a fake player into the server's player list and never takes it
out, which leaks into every test that runs after it. Not worth it. Keep the `ServerPlayer` signature for the
compile-time guard, write the arithmetic as a game-free class, and let the gametest cover the read path against
an attachment set directly on a mock `Player`.

**The trap is wider than it looks, and it cost a gametest to find out.** Because the first `getData` on a
holder without the attachment materialises the default _and syncs it_ (see above), **merely reading a synced
attachment on a mock `ServerPlayer` throws the same NPE as writing one** — the read is only safe once
something has already put a value in the map, which on a freshly made mock nothing has. `RenewalTests` was
written assuming a refusal path that only reads a balance would be reachable on a mock; it is not, and the
case was dropped rather than worked around. **A code path that so much as asks a synced attachment a question
is unreachable from a gametest on a mock server player.**

## Gametest geometry is random per run, and an entity query only sees force-loaded chunks

Three separate 26.2 facts. Harmless apart; together they produce an intermittent, never-reproducible test
failure. The write-up of the one they caused is in `aetherial/gametest/EssenceOrbTests.java`.

### 1. The whole test universe is placed at random, every run

`GameTestServer.startTests`:

```java
RandomSource random = level.getRandom();
BlockPos startPos = new BlockPos(random.nextIntBetweenInclusive(-14999992, 14999992), -59,
                                 random.nextIntBetweenInclusive(-14999992, 14999992));
```

So **nothing about a test's absolute geometry is stable between runs** — including where its corner sits inside
its chunk. `StructureGridSpawner` then marches structures `getXsize() + 5` apart in x (14 for a 1x1x1 with
padding 4) and `getZsize() + 6` in z, `DEFAULT_TESTS_PER_ROW = 8` per row. Neither stride is a multiple of 16,
so `corner % 16` differs per test _and_ per run. **Adding a test anywhere shifts every later test's chunk
alignment**, which is how an unrelated commit can make a distant test start failing.

### 2. Only the _structure's_ chunks are force-loaded, not the padded test box

`TestInstanceBlockEntity.forceLoadChunks()` forces `getStructureBoundingBox().intersectingChunks()` — the
template's own footprint. For `minecraft:empty` that is **one block, one chunk**. The padding is cleared
(`clearSpaceForStructure` takes the _padded_ box) but never forced. `GameTestInfo.tick` then gates the test on
`getStructureBoundingBox().intersectingChunks().allMatch(level::areEntitiesActuallyLoadedAndTicking)` — the same
structure-only set. **Nothing waits for the chunks the padding reaches into.**

`TicketType.FORCED` is a single-chunk ticket at `ChunkMap.FORCED_TICKET_LEVEL`; propagation gives the neighbour
level 32 and the one beyond it 33, both `FULL` or better and therefore accessible — _once they get there_. In
freshly generated terrain with dozens of structures loading at once, that is a race.

### 3. An entity query silently skips chunks that are not accessible

`Level.getEntitiesOfClass` → `EntitySectionStorage.forEachAccessibleNonEmptySection`, which tests
`entitySection.getStatus().isAccessible()`. A section is stamped with its chunk's `Visibility` **when the
section is created** (`getOrCreateSection` → `chunkVisibility`, defaulting to `Visibility.HIDDEN`), and
`HIDDEN.isAccessible()` is false.

`ServerLevel.addFreshEntity` does **not** care. It adds the entity, returns `true`, and the entity really is
there — it is simply invisible to every box query until the chunk is promoted. So

```java
EssenceOrb.award(level, where, 100);                                    // five orbs, added, true
level.getEntitiesOfClass(EssenceOrb.class, AABB.ofSize(where, 6, 6, 6)) // []
```

is a legal same-tick sequence that returns nothing, and it is **position-dependent, not seed-dependent** — which
is why it never reproduces on a rerun.

### The rule

**In a gametest, put anything you will look for with an entity query on the structure's own column — relative
`(0, y, 0)`.** A chunk is addressed by x and z alone, so relative x = z = 0 is in the forced chunk whatever the
universe origin is. Anything offset into the padding is a coin flip on that run's random position.
Block-state assertions (`helper.getBlockState`) are unaffected — they do not go through entity sections.

Verified by probe under `runGameTestServer`: scattering at relative `(1, 2, 1)` reported
`sameChunk=true forced=true entitiesTicking=true motes=5`, and the same call at `(60, 2, 60)` reported
`sameChunk=false forced=false entitiesTicking=false motes=0`.

### 4. The forced column comes boxed in barriers

On `minecraft:empty` with padding, the runner leaves **barriers** in the 3×2×3 ring round the structure's own
column — relative x and z in `[-1, 1]`, y in `[0, 1]`, everything but (0, y, 0) itself. Verified by probe
2026-09-24. A barrier is a full solid cube, so to this mod's structure scan it is **a wall**: an altar stood on the
forced column sees every component through one, at half weight, and an Unbinding Stone two blocks away is dimmed
below the one step extraction needs. A case that must look for an entity _and_ read a room has to put its altar on
the column and clear the ring at the altar's height. Cases that stand their altar at (1, 1, 1) never noticed,
because that position _is_ a barrier and placing the altar replaced it.

### Experience-orb value is per pickup, not per entity

`ExperienceOrb.award` can merge into an existing orb before the next tick: `tryMergeToExisting` draws an
id in `[0, 40)` and, on a matching orb, increments its private `count`. `getValue()` still reports only one
pickup's value. Thus two points can be either two value-one entities or one value-one entity with Count 2.
Summing `getValue()` alone made `auto_smelt_pays_the_smelting_experience` intermittently report one point.
The test now reads `Count` through `saveWithoutId(TagValueOutput)` and sums value times count; no production
randomness is replaced. Disabling the handler's XP award is the corresponding falsification.

## A `SERVER` config is readable from a gametest server, and where `ConfigurationScreen` lives

Verified against NeoForge 26.2.0.63 while giving the mod its first config. Both of these are the kind of thing
that compiles and then throws, so they were confirmed by running rather than by reading.

**`ModConfigSpec.BooleanValue#get()` works during `runGameTestServer`.** The worry was real: a `ConfigValue`
read before its spec is loaded throws `IllegalStateException`, and a gametest server is not a world a player
opened. It is a full `MinecraftServer` all the same, so `ModConfig.Type.SERVER` is loaded before any test
batch runs. `grounding_at_its_ceiling_cancels` reads the value through `AeBacklashRoll.chanceFor` and passes,
which is what makes a config-gated branch testable in-world at all. A `CLIENT` config would _not_ be loaded
there, so gating game logic on one would pass every gametest and fail on a dedicated server.

**`ConfigurationScreen` and `IConfigScreenFactory` are in `net.neoforged.neoforge.client.gui`** — not
`...client.ConfigScreenHandler`, which is where older guides put the factory. The registration is unchanged
from the shared notebook's §9:

```java
container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
```

It has to be registered from the **client** `@Mod` class. Naming `ConfigurationScreen` from the common one is
enough to crash a dedicated server at load, for the same reason every other client class is kept out of it.

With no explicit `.translation(...)`, the screen derives its label key as `<modid>.configuration.<leafKey>`
and the tooltip as that key plus `.tooltip` — so `full_grounding_cancels_backlash` needs
`aetherial.configuration.full_grounding_cancels_backlash` and `.tooltip` in the lang file, or the screen shows
raw keys.

## Enchanting-table facts worth having before rebuilding one (verified 2026-09-24)

- **`CriteriaTriggers` is `net.minecraft.advancements.triggers.CriteriaTriggers`** at 26.2, not
  `net.minecraft.advancements`.
- **`EnchantmentMenu.EMPTY_SLOT_LAPIS_LAZULI` is private.** The sprite id is
  `Identifier.withDefaultNamespace("container/slot/lapis_lazuli")`; name it rather than borrow it.
- **A data slot is a `short` on the wire** — `ClientboundContainerSetDataPacket` reads and writes shorts — so an
  `int` such as the enchantment seed has to travel in two halves and be masked with `0xFFFF` on the way back.
  Vanilla gets away with one slot only because its client uses the seed for the galactic text alone.
- **`Player.onEnchantmentPerformed(stack, levels)` is the only way to move the enchantment seed** from outside
  `Player` (the field is protected). With `levels = 0` it is a pure reseed, which is what a reroll wants.
- **`onEnchantmentPerformed` always calls `giveExperienceLevels(-levels)`, including Creative** (verified
  2026-10-03 against pinned `Player.java`). It does not test `hasInfiniteMaterials()`. Altar offers must
  pass zero for Creative while still calling it to reseed; skipping the lapis/level preflight alone is insufficient.
- **`Player.hasInfiniteMaterials()` is `abilities.instabuild`.** `makeMockServerPlayerInLevel` overrides
  `gameMode()` to creative but its abilities come from the server's default mode, so a test that needs a paying
  player sets `getAbilities().instabuild = false` to be sure.
- **The enchanting offers are deterministic in the seed**: costs from one `RandomSource` seeded with the seed, each
  slot's list from one re-seeded with `seed + slot`. Replaying `EnchantmentHelper.getEnchantmentCost` and
  `selectEnchantment` in that order reproduces the table exactly, on either side.

## `stack.remove(ENCHANTMENTS)` does not un-enchant an item — it breaks it (verified 2026-09-24)

Every item's **prototype** carries `DataComponents.ENCHANTMENTS` as `ItemEnchantments.EMPTY`. So `remove` on an
item that has none of its own does not return it to normal: it writes a **removal marker** into the patch — the
save shows `"!minecraft:enchantments": {}` — and from then on `stack.has(ENCHANTMENTS)` is false.
`EnchantmentHelper.canStoreEnchantments` is exactly that `has`, so anything that asks it (this mod's Inscription,
other mods, anvils that use it) treats the item as unable to carry enchantments at all.

`PatchedDataComponentMap.set(type, value)` drops the patch entry when `value` equals the prototype's, so the fix
is to write the empty set back — `EnchantmentHelper.setEnchantments(stack, remaining)`, which is how vanilla's
grindstone empties an item. Glint (`isEnchanted`) and the tooltip read the enchantments' emptiness, not the
component's presence, so nothing visible depended on removing it.

To recognise a marked item: `stack.getPrototype().has(type)` is still true while `stack.has(type)` is false.

## Vision rendering without status effects (verified 2026-09-24)

The Vision enchantment uses client rendering state, not potion effects, for both dark vision and its blackout.
These APIs and data fields were checked against `build/moddev/artifacts/minecraft-patched-26.2.0.63-sources.jar`
and the locally resolved NeoForge 26.2.0.63 source jar:

- `ViewportEvent.RenderFog` and `ViewportEvent.ComputeFogColor` are client-only events on the main game event
  bus. RenderFog's `setNearPlaneDistance` and `setFarPlaneDistance` update the environmental fog planes in its
  mutable `FogData`; the data also has separate `renderDistanceStart` and `renderDistanceEnd` fields.
- The vanilla `WaterFogEnvironment.setupFog` sets the environmental planes, leaving the render-distance planes
  available. Vision extends only `environmentalEnd` by 35% of its vanilla value, capped at `renderDistanceEnd`;
  copying the render end directly erases the underwater depth cue. This leaves the near plane, water color,
  `skyEnd`, `cloudEnd` and separate render-distance planes to vanilla. The calculation and cap are game-free in
  `VisionSight.underwaterFarPlane`.
- `LightmapRenderStateExtractor.extract(LightmapRenderState, float)` builds a client-only render state with
  public `nightVisionEffectIntensity` and `brightness` fields. The client-only mixin injects at the method tail:
  level II raises `nightVisionEffectIntensity` to at least 0.4 while preserving a stronger vanilla night-vision or
  conduit blend, and blackout overrides the lighting inputs after vanilla has populated them. The mixin belongs in
  the config's `client` array; none of these types may load on a dedicated server.
- The lightmap shader's `brightness` input is a gamma blend, not a darkness multiplier, so setting it to zero
  does not black out the world. The shader also divides by the maximum color component in its gamma helper;
  blackout therefore zeroes sky and block contributions and substitutes a tiny positive ambient color (below
  8-bit output precision) rather than submitting literal zero, which would make that division undefined.
- `ByteBufCodecs.VAR_LONG` is available for a persistent world-game-time expiry component that also has to be
  synchronized to the client. It carries the visual consequence with the helmet without a custom packet. The
  reader bounds a future expiry to the same 60-tick window, so a value from a world with a later game clock does
  not revive after moving the helmet to an earlier-clock world.

## ModDevGradle 2.0.144 `gameDirectory` is the run's working directory

Verified against the resolved `moddev-gradle-2.0.144.jar` bytecode. `net.neoforged.moddevgradle.dsl.RunModel`
exposes `getGameDirectory(): DirectoryProperty`, conventionally set to the project directory's `run` folder.
`net.neoforged.moddevgradle.internal.RunGameTask.exec()` creates that directory and passes it to
`JavaExec.setWorkingDir`. A run that must not discover optional jars in `run/mods` therefore needs its own
`gameDirectory`; Aetherial Enchanting gives `gameTestServer` `run/gameTestServer` so its mock-player tests do
not depend on the client/server compatibility set.

## NeoForge 26.2 container item capabilities and reserved slots

`VanillaContainerWrapper.of(Container)` returns `ResourceHandler<ItemResource>`. Its indexed
`extract(int, ItemResource, int, TransactionContext)` uses a transaction-aware stack handler, then writes the
result back through `Container.setItem(slot, stack, true)` when the root transaction commits. That write has no
accepted-count result, so a container that refuses the resulting stack can leave the handler's returned amount
larger than the amount actually removed. A container with reserved stock must clamp extraction before delegating.

`DelegatingResourceHandler<T>` takes a `ResourceHandler<T>` and its aggregate
`extract(T, int, TransactionContext)` delegates directly to that handler; overriding only the indexed form does
not protect aggregate pulls. The guarded wrapper must iterate its indexed extraction with the same transaction
so previews still roll back and committed transfers still preserve transaction behavior.

## Minecraft 26.2 enchantment step-height attribute effect

Checked against `minecraft-patched-26.2.0.63-sources.jar`. `ItemTags.FOOT_ARMOR_ENCHANTABLE` and
`EquipmentSlotGroup.FEET` restrict a boots enchantment's supported items and active equipment slot.
`Enchantment.Builder.withEffect(EnchantmentEffectComponents.ATTRIBUTES, EnchantmentAttributeEffect)`
adds a worn attribute modifier; its constructor takes an identifier, attribute holder, level-based amount,
and modifier operation. `Attributes.STEP_HEIGHT` defaults to 0.6, and `LivingEntity.maxUpStep()` reads that
attribute for the player's collision step logic. Highstep adds 0.6 with `ADD_VALUE`, reaching 1.2.

## Minecraft 26.2 helmet block-interaction range

Checked against the shared `mergeWithSources_*_output.jar` while adding Longreach. `Player` includes
`Attributes.BLOCK_INTERACTION_RANGE`, with a default of 4.5, and `blockInteractionRange()` reads its current
attribute value. `isWithinBlockInteractionRange(BlockPos, double)` compares the eye-to-block distance against
that value plus the supplied buffer. `LevelBasedValue.perLevel(float)` gives a linear value equal to its level
times the argument. An `EnchantmentAttributeEffect` with `ADD_VALUE` and `EquipmentSlotGroup.HEAD` can therefore
add one block per level while a helmet is worn. `LivingEntity.collectEquipmentChanges` removes old modifiers
and applies those from newly equipped stacks when equipment changes are detected.

## Minecraft 26.2 climbing movement

Verified against `build/moddev/artifacts/minecraft-patched-26.2.0.63-sources.jar` and the patched class bytecode
while adding Climber. `LivingEntity.travel(Vec3)` selects `travelInAir` for ordinary climbing.
`handleRelativeFrictionAndCalculateMovement(Vec3, float)` applies `moveRelative`, then
`handleOnClimbable(Vec3)`, then calls `move(MoverType.SELF, getDeltaMovement())`. The latter call uses the
`LivingEntity` owner in the bytecode. `handleOnClimbable` caps descent at -0.15 and cancels it while a player
suppresses sliding on a non-scaffolding climbable block; the later horizontal-collision or jump branch sets
the next vertical movement to 0.2. `LivingEntity.onClimbable()` delegates through NeoForge's
`CommonHooks.isLivingOnLadder`. `Entity.getInBlockState()` exposes the block occupying the entity's position.
Replacing only the vertical argument of the `move` call preserves horizontal travel and leaves the stored
velocity for the next tick untouched. For gaze-driven Climber, that argument can be set to vanilla's 0.2
ascent or -0.15 descent even when movement input and existing vertical velocity are zero. `Entity.getXRot()`
is public and returns pitch in degrees; `setXRot` clamps it to [-90, 90], and `calculateViewVector` uses
`-sin(xRot)` for the vertical look component, so negative pitch looks up. `LivingEntity` exposes public
`isSuppressingSlidingDownLadder()` and `BlockState.isScaffolding(LivingEntity)`, which keep the vanilla sneak
hold on non-scaffolding surfaces while allowing scaffolding descent.
The patched jar's `data/minecraft/tags/block/climbable.json` includes regular vines, both weeping vine blocks,
both twisting vine blocks and both cave vine blocks, along with ladders and scaffolding. Cave vines also have
their own `#minecraft:cave_vines` block tag. Climber checks those vanilla blocks explicitly so an unrelated
modded addition to the broader climbable tag does not silently gain the enchantment's boost.

## Phantom Mantle: 26.2 gliding, Mending, workstations and wings

Verified from the shared `mergeWithSources_*_output.jar` and NeoForge 26.2.0.63 source jar while implementing
Phantom Mantle:

- `LivingEntity.canGlideUsing(ItemStack, EquipmentSlot)` accepts `DataComponents.GLIDER` only when the stack's
  `Equippable.slot()` matches and `!stack.nextDamageWillBreak()`. The server's `canGlide(boolean)` reads NeoForge's
  `GLIDING_FLIGHT` attribute; NeoForge derives that attribute from `GLIDER` with the same _main item damage_
  check. A bound chestplate therefore needs a separate eligibility override for wing wear, especially when
  chestplate durability is nearly exhausted.
- `LivingEntity.updateFallFlying()` invokes `ItemStack.onGlideDamage(LivingEntity, EquipmentSlot)` every 20
  fall-flying ticks, choosing one eligible glider slot. That extension delegates to `Item.onGlideDamage` by
  default. `EnchantmentHelper.processDurabilityChange(ServerLevel, ItemStack, int)` applies the stack's
  Unbreaking effect before the separate wing wear is advanced.
- `ExperienceOrb.repairPlayerItems(ServerPlayer, int)` selects an equipped item with
  `EnchantmentHelper.getRandomItemWith(REPAIR_WITH_XP, player, ItemStack::isDamaged)`, converts XP using
  `modifyDurabilityToRepairFromXp`, and recurses with leftover XP. The predicate excludes a chestplate whose
  armour is sound while its separate glider is damaged. A mixin must select once with both damage pools in
  view, then spend the computed repair budget on the selected item.
- `AnvilUpdateEvent` runs on client and server after vanilla result computation. It exposes `getLeft`,
  `getRight`, `getOutput`, `setOutput`, `setXpCost`, `setMaterialCost`, and cancellation. A material cost of
  zero consumes the whole right stack, so one or more membranes must be an explicit positive count.
  `GrindstoneEvent.OnPlaceItem` cancellation makes the output empty; `OnTakeItem` cancellation keeps both inputs.
- `WingsLayer.submit` reads `HumanoidRenderState.chestEquipment`, then looks up WINGS layers through that
  stack's `Equippable.assetId()`. A chestplate's normal equipment asset lacks wings. Substituting an elytra
  stack for _that layer's read_ renders vanilla wings while other layers still render the original armour.

## Altar repair: 26.2 repair component and item wear

Verified against `build/moddev/artifacts/minecraft-patched-26.2.0.63-sources.jar`:

- `ItemStack.isValidRepairItem(ItemStack)` reads `DataComponents.REPAIRABLE` and delegates to
  `net.minecraft.world.item.enchantment.Repairable.isValidRepairItem(ItemStack)`. The component is a
  `record Repairable(HolderSet<Item> items)`, so the vanilla repair ingredient is data on the target stack.
- `ItemStack.isDamageableItem()`, `isDamaged()`, `getDamageValue()`, `setDamageValue(int)` and `getMaxDamage()`
  are the direct durability API. `AnvilMenu` restores up to `maxDamage / 4` per ordinary repair item and uses
  a matching item's remaining durability plus `maxDamage * 12 / 100` for a sacrificial repair.

## Pullback: 26.2 bow release and arrow speed

Verified against the shared `mergeWithSources_*_output.jar` while adding Pullback. `BowItem.releaseUsing`
computes held ticks as `getUseDuration(stack, user) - remainingTime`, passes them through NeoForge's
`EventHooks.onArrowLoose`, then clamps `getPowerForTime` at 1.0 after 20 ticks. The server calls
`shoot(ServerLevel, LivingEntity, InteractionHand, ItemStack, List<ItemStack>, float speed, float uncertainty,
boolean critical, LivingEntity)` with speed `power * 3.0F` and critical when `power == 1.0F`.
Changing only the speed argument preserves the normal full-draw critical arrow and the event's cancellation.
`ItemTags.BOW_ENCHANTABLE` is the vanilla bow support tag; `AbstractArrow.isCritArrow()` exposes the flag
for gametests.

`BowItem.releaseUsing` passes uncertainty `1.0F` to `shoot`. `Projectile.getMovementToShoot` adds an
independent `RandomSource.triangle(0.0, 0.0172275 * uncertainty)` term to each normalized direction axis before
scaling by launch speed; `triangle` is bounded to plus or minus its spread. `shootFromRotation` then adds the
shooter's known movement. A stationary, zero-rotation bow shot therefore has a measured speed within 1.8% of
the nominal `3.0 * speed multiplier`, but dividing two independently fired arrows can compound their spread.

`ProjectileWeaponItem.shoot` creates each arrow, then `Projectile.spawnProjectile` calls the bow's
`shootProjectile` callback before spawning it. `AbstractArrow.onHitEntity` reads movement length, applies
`EnchantmentHelper.modifyDamage` to base damage, then multiplies those values and rounds up before adding
critical damage. A Pullback arrow can therefore carry a saved damage-only movement scale: applying it to the
length read in `onHitEntity` preserves the earlier hit damage curve, including Power, without slowing flight.
`ValueOutput.putFloat` and `ValueInput.getFloatOr` persist that scale on arrows crossing a save/load boundary.

For the client charge cue, `LivingEntity.getTicksUsingItem(float partialTicks)` reports fractional held time.
NeoForge's `RegisterGuiLayersEvent.registerAbove(VanillaGuiLayers.CROSSHAIR, id, layer)` places a `GuiLayer`
after the crosshair. Such a custom layer does not inherit vanilla's HUD-visible predicate, so it checks
`Minecraft.gui.hud.isHidden()` itself; `Minecraft.gui.screen()` gives the active screen.

## Fishing hook: cast state, lava, and loot

Verified against `build/moddev/artifacts/minecraft-patched-26.2.0.63-sources.jar` while adding Cinderline.
`FishingRodItem.use` creates `FishingHook(player, level, luck, lureSpeed)` and calls
`Projectile.spawnProjectile(hook, serverLevel, rod)`; the hook does not keep the casting stack. The mixin
must copy any cast-time enchantment state onto the hook before that spawn call.

`FishingHook.tick` tests `FluidState.is(FluidTags.WATER)` to enter `BOBBING` and again to advance its bite
timer. The lava case must cover both checks. `FishingHook.retrieve(ItemStack)` uses
`BuiltInLootTables.FISHING` with `LootContextParamSets.FISHING`, posts `ItemFishedEvent`, then spawns the
items and experience. Replacing only that loot-table key preserves the event and vanilla reel behavior.
`Entity.fireImmune()` normally delegates to the entity type; a bobber can override it for its own cast.
NeoForge rejects `SynchedEntityData.defineId(FishingHook.class, ...)` from a mixin with
`Identified an attempt to add synced data to a foreign entity`. Use a syncable `AttachmentType<Boolean>` on
the hook instead; `Entity.setData` syncs changes and `getData` reads the value on both sides.

`FishingHook.retrieve` calls protected `pullEntity(Entity)` for any hooked entity. That method adds
`(owner.position - hook.position) * 0.1` to the target's movement. The same method also runs on the
hooked local player when the client receives entity event `31`, so a synced cast-time level lets client
prediction use Wrangler's stronger impulse too.

`FishingHook.retrieve` constructs each `ItemEntity` at the hook's coordinates and calls
`Level.addFreshEntity(Entity)` after setting its reel velocity. If the hook is submerged in lava, that
spawn point burns the catch on its first tick; intercepting that add call can raise only item entities
above `FluidState.getHeight(level, blockPos)` while retaining the velocity and XP path. The bite cue in
`FishingHook.catchingFish` reads `ParticleTypes.BUBBLE`, `FISHING`, and `SPLASH` and
`SoundEvents.FISHING_BOBBER_SPLASH` directly. Its approaching-fish block check is `BlockState.is(Blocks.WATER)`.

`FishingHook(Player, Level, int, int)` sets `player.fishing` in its constructor, and every removal clears
that field. A second working bobber must spawn before the primary one, restore `player.fishing` to the
primary on the server, and avoid clearing that pointer if the companion disappears first. Each hook's
`retrieve(ItemStack)` runs its own bite check, loot context, `ItemFishedEvent`, drops and XP. Reel only a
biting hook, then transfer `player.fishing` to the survivor; client removal needs the same transfer because
that field is not synced. Vanilla's `FishingHookRenderer` renders every owned hook, including its line,
without checking `player.fishing`.

## Aim Assist: arrow spawn, attachment sync, and shooter-only outlines

Verified against the shared 26.2 sources while adding Aim Assist. `Projectile.spawnProjectile` runs
the weapon's shoot callback, adds the entity, then calls `applyOnProjectileSpawned(ServerLevel,
ItemStack)`. `AbstractArrow.getWeaponItem()` still holds the copied bow or crossbow there, and the
arrow's owner is set. A mixin at the tail of `applyOnProjectileSpawned` therefore runs once for a
fresh shot and not when an arrow loads from disk. `CrossbowItem.createProjectile` returns
`FireworkRocketEntity` for fireworks and an `AbstractArrow` for arrows.

`AbstractArrow.tick` reads velocity before its collision and movement step, so an injection at its
head can turn that velocity before the hit test. `onHitEntity(EntityHitResult)` and
`onHitBlock(BlockHitResult)` distinguish reaching the locked target from landing on terrain.
`ServerLevel.getEntity(UUID)` resolves a saved target after reload.

NeoForge rejects adding a `SynchedEntityData` accessor to vanilla `AbstractArrow` from a mixin with
`Identified an attempt to add synced data to a foreign entity`. A syncable arrow attachment with a
serializer keeps the UUID and level through saves and sends the current target id to the shooter.
`getExistingDataOrNull` avoids creating and syncing a default on every ordinary arrow; `setData`
syncs a changed lock or its cleared value automatically. The attachment sync predicate can compare
the arrow's owner with the recipient `ServerPlayer` to send only to its shooter.

`Minecraft.shouldEntityAppearGlowing(Entity)` drives the `EntityRenderer` outline state. A client
mixin can return true for a locally selected target without setting the entity's shared glowing flag;
`EntityRenderer.extractRenderState` then uses the entity's team color for its outline. The client
can inspect `ClientLevel.entitiesForRendering()` and the arrow's synced attachment to keep the
outline until impact.

`CollisionGetter.noBlockCollision(@Nullable Entity, AABB)` checks block collision shapes without
rejecting other entities, while `noBorderCollision(@Nullable Entity, AABB)` checks the world border.
`Level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity))`
returns a `HitResult` for a center-line block ray. Aim Assist uses the box check for route cells and
the ray for visible path segments, before `AbstractArrow.tick` runs vanilla collision on its next
movement.

`BowItem.releaseUsing` posts NeoForge's `ArrowLooseEvent` before drawing and spawning arrows.
`CrossbowItem.performShooting` posts the same event before clearing its `CHARGED_PROJECTILES` component
and spawning the volley. `AbstractArrow` copies the firing weapon, so integrity must be spent on
`ArrowLooseEvent.getBow()`, not `AbstractArrow.getWeaponItem()`. `ChargedProjectiles.itemCopies()` exposes
the still-charged projectile list at that event. `AABB.distanceToSqr(Vec3)` measures from a point to
the nearest point of a hitbox, used for the six-block ballistic handoff.

# Arrow water drag and launch state (Bubblestream)

Verified against Minecraft 26.2 sources in the shared NeoForm cache: `AbstractArrow.tick()` calls
`applyInertia(getWaterInertia())` while in water and `applyInertia(getAirDrag())` otherwise. The
protected `getWaterInertia()` returns `0.6F`; the protected `getAirDrag()` returns `0.99F`.
`AbstractArrow.tick()` already calls `addBubbleParticles` in water. `Projectile.spawnProjectile`
adds the entity before calling `applyOnProjectileSpawned(ServerLevel, ItemStack)`; an attachment set
in that hook can be saved and synced to clients even though `AbstractArrow.getWeaponItem()` itself is
server-only.

# Crossbow automatic loading (Autoloader)

Verified against Minecraft 26.2 sources: `CrossbowItem.performShooting` clears
`DataComponents.CHARGED_PROJECTILES` after `ArrowLooseEvent` and shoots its stored projectiles.
`CrossbowItem.getChargeDuration(ItemStack, LivingEntity)` includes Quick Charge. Its private static
`tryLoadProjectiles(LivingEntity, ItemStack)` handles manual loading. Protected static
`ProjectileWeaponItem.draw(ItemStack, ItemStack, LivingEntity)` performs vanilla ammo draw and
Multishot expansion; a mixin invoker exposes it for automatic loading. `PlayerTickEvent.Post` runs
on the server for real players; headless `makeMockPlayer` gametest players need direct tick calls.

**Manual charging.** At 26.2 the load happens in `CrossbowItem.onUseTick`, server side only, once
`(getUseDuration - ticksRemaining) / getChargeDuration >= 1` and only while `!isCharged(stack)`;
`releaseUsing` merely reports whether the crossbow is charged. A crossbow charged by other means under a
held use is therefore never loaded a second time. `LivingEntity.updatingUsingItem` is private; its
protected half `updateUsingItem(ItemStack)` posts `LivingEntityUseItemEvent.Tick` through
`EventHooks.onItemUseTick` and then calls `onUseTick`, so a gametest `Player` subclass can step a held use.
`releaseUsingItem` runs one more `updatingUsingItem` for a `useOnRelease` item, which a crossbow is, before
stopping the use.

**Persistent-only components are synced, and the held-item swap.** Verified against the Minecraft and
NeoForge 26.2.0.63 sources. `DataComponentType.Builder.build()` falls back to
`ByteBufCodecs.fromCodecWithRegistries(codec)` when `networkSynchronized` was not called, and
`DataComponentPatch.STREAM_CODEC` writes each patched component with `type.streamCodec()`. So a component
registered with only `persistent(codec)` still reaches the client, and a server write to a held stack
arrives as a changed stack. `ItemInHandRenderer.tick` swaps the visible item in at once when
`shouldInstantlyReplaceVisibleItem` holds: `ItemStack.matchesIgnoringComponents(current, next,
DataComponentType::ignoreSwapAnimation)`, or an item model that plays no swap animation. Otherwise it asks
`ClientHooks.shouldCauseReequipAnimation(from, to, slot)`, which ends in
`IItemExtension.shouldCauseReequipAnimation(old, new, slotChanged)`, default `oldStack != newStack`;
`CrossbowItem` does not override it. A swap sets the hand's target height to 0 and moves it at most 0.4 a
tick, so a stack that changes every tick keeps the item lowered. `matchesIgnoringComponents` still requires
the same component keys on both stacks, so adding or removing a flagged component is a swap; only a changed
value is ignored. `Builder.ignoreSwapAnimation()` sets the flag; vanilla sets it only on `damage`. The use
itself survives the new stack: `LivingEntity.updatingUsingItem` adopts it when
`CommonHooks.canContinueUsing(from, to)` is true, and the `IItemExtension` default is identity or
`ItemStack.isSameItem`.

# Arrow pickup and removal (Recall)

Verified against Minecraft 26.2 sources: `AbstractArrow.pickup` is public and distinguishes normal
consumed arrows (`ALLOWED`) from Infinity or extra Multishot arrows (`CREATIVE_ONLY`).
`getPickupItemStackOrigin()` exposes the original ammo stack, including tipped-arrow data.
`AbstractArrow.onHitEntity` can call `discard()` before returning, so a living hit must be recorded
at method head. `AbstractArrow.onHitBlock` sets its in-ground flag before returning. Vanilla
`Entity.remove(RemovalReason)` receives `DISCARDED` for ordinary arrow lifetime despawn and is the
shared hook for an unreturned arrow's final miss roll.

# Bow and crossbow projectile replacement (Pearlshot)

Verified against Minecraft 26.2 sources: `BowItem.releaseUsing` checks `Player.getProjectile`, then
calls `ProjectileWeaponItem.draw` before its `shoot` call. Wrapping draw can preserve a required
arrow while returning a nonempty shot list. `ProjectileWeaponItem.shoot` invokes `createProjectile`,
`Projectile.spawnProjectile`, `shootProjectile`, and durability wear in that order; replacing only
`createProjectile` keeps bow draw speed and the normal shot lifecycle. `CrossbowItem.performShooting`
calls inherited `shoot` only after a successful arrow-loose event and nonempty charged projectiles,
making that call the safe place to append a matching-speed pearl.

# Item-use hand order, creative ammo and the mock player's abilities (Pearlshot)

Verified against Minecraft 26.2 sources, then by the Pearlshot gametests.

**The client's hand loop.** `Minecraft.startUseItem` iterates `InteractionHand.values()`, main hand first.
For each hand, after any entity or block interaction, it calls `MultiPlayerGameMode.useItem(player, hand)`,
which runs `ItemStack.use` locally and sends a `ServerboundUseItemPacket` for that hand. It stops at the first
`InteractionResult.Success`; **`FAIL` and `PASS` from `useItem` both fall through to the other hand**, so a
main-hand item that refuses a click hands it to whatever is in the offhand (a refused bow draw throws an
offhand ender pearl). Short of a `Success`, the loop ends early only on a block interaction's `Fail`, a
cancelled `ClientHooks.onClickInput` event, a feature-disabled held item or a targeted entity outside the world
border. The server hears about exactly the hands the client tried.

Every `Success` from `useItem` calls `gameRenderer.itemInHandRenderer.itemUsed(hand)`, which sets that hand's
height to 0 — the re-equip dip — whatever the swing source. The client swings only for `SwingSource.CLIENT`;
`ServerGamePacketListenerImpl.handleUseItem` swings only for `SwingSource.SERVER`; `InteractionResult.CONSUME`
is `Success(NONE, DEFAULT)` and swings on neither. A held use key reruns `startUseItem` whenever
`rightClickDelay` (set to 4 by each run) reaches 0 and the player is not using an item.
`ServerPlayerGameMode.useItem` returns a `Fail` straight back when the item has a use duration and the player
is not using it; for such an item any other result with no use started ends in
`inventoryMenu.sendAllDataToRemote()`.

**Creative ammo.** `BowItem.use` returns `FAIL` only when `!player.hasInfiniteMaterials() && !foundProjectile`,
then calls `startUsingItem` and returns `CONSUME`. `Player.getProjectile` checks held projectiles (offhand first,
through `getSupportedHeldProjectiles`; `ARROW_ONLY` for a bow), then the inventory through
`getAllSupportedProjectiles`, then returns `getDefaultCreativeAmmo` (a plain arrow) when `abilities.instabuild`,
each result passed through `CommonHooks.getProjectile` (`LivingGetProjectileEvent`). `hasInfiniteMaterials()` is
`abilities.instabuild`.

**Mock players do not get their game mode's abilities.** `GameTestHelper.makeMockPlayer(GameType)` returns an
anonymous `Player` that overrides `gameMode()` only; `makeMockServerPlayer` also calls
`gameType.updatePlayerAbilities(player.getAbilities())`, and the plain mock does not. So a `CREATIVE` mock answers
`isCreative()` but has `instabuild` false: `hasInfiniteMaterials()` is false, `getProjectile` gives it no creative
ammo, and it spends items. Call `GameType.updatePlayerAbilities(player.getAbilities())` (public) on the mock when a
case needs creative's infinite materials. `LivingEntity.startUsingItem` sets the using flag that `isUsingItem()`
reads only on the server side, which a gametest level is.

# Arrow impact replacement (Ricochet)

Verified against Minecraft 26.2 sources: `AbstractArrow.onHitBlock` zeroes movement and marks the
arrow in ground before returning; `onHitEntity` may discard the arrow before returning. Capture
pre-impact speed at method head. `ArrowItem.createArrow(Level, ItemStack, LivingEntity, ItemStack)`
recreates the right ammo subtype with the original firing weapon. `AbstractArrow.pickup` is public,
while `baseDamage` is private and needs an accessor to preserve full damage. A newly spawned arrow
gets its usual launch hooks; the saved remaining-bounce and Recall attachments must be transferred
after that hook runs.

# Shot impact preview (Landmark)

Verified against the Minecraft 26.2 sources and the NeoForge 26.2.0.63 sources jar, then compiled and
checked by gametests that compare a prediction against real projectiles.

**Level rendering.** `ExtractLevelRenderStateEvent` (client, game bus) fires after vanilla's extraction and
exposes `getLevel()` (`ClientLevel`), `getRenderState()`, `getCamera()`, `getFrustum()` and
`getDeltaTracker()`. `LevelRenderState` extends NeoForge's `BaseRenderState`: `setRenderData(ContextKey<T>, T)`
(null removes) and `getRenderData(ContextKey<T>)`, keyed by `new ContextKey<>(Identifier)`.
`LevelExtractor` calls `LevelRenderState.reset()`, which ends in `resetRenderData()`, at the start of every
frame's extraction and posts the event near its end, so data not extracted again that frame is gone.
`SubmitCustomGeometryEvent` is posted from `LevelRenderer.submitFeatures` after the block outline, with
`getLevelRenderState()`, `getSubmitNodeCollector()` and `getPoseStack()`; the pose stack is a fresh identity,
so geometry is translated by position minus `levelRenderState.cameraRenderState.pos` exactly as vanilla's
block outline is. `OrderedSubmitNodeCollector.submitShapeOutline(PoseStack, VoxelShape, RenderType, int argb,
float width, boolean afterTerrain)` is the outline call; vanilla passes `RenderTypes.lines()`, the width
`Minecraft.gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth`, and `afterTerrain` true only
for translucent blocks. `Shapes.box` accepts negative coordinates for a shape centred on the pose origin.

**Tick orders.** `AbstractArrow.tick` captures `movement` first; in water it applies the water inertia
(`getWaterInertia()`, `0.6F`) to the stored movement, but clips and steps along the captured movement; after
the step it applies `0.99F` air drag only if not in water, then gravity `0.05` if not in ground.
`ThrowableProjectile.tick` applies gravity `0.03`, then inertia (`0.8F` in water, `0.99F` in air), then moves.
Both read `isInWater()`, which returns `wasTouchingWater`, refreshed by `baseTick` → `updateFluidInteraction`
at the end of the tick, so a projectile that has never ticked reads false on its first tick even underwater.
That update tests the bounding box deflated by 0.001 for a fluid whose `getFluidType().getIsWaterLike()` is
true and whose top, `y + FluidState.getHeight`, reaches the box's bottom. Arrows and throwables are pushed
by currents (`AbstractArrow.isPushedByFluid()` is true until in ground).

**Launch.** `AbstractArrow(type, LivingEntity, …)` and `ThrowableItemProjectile(type, LivingEntity, …)` spawn at
`(x, getEyeY() - 0.1F, z)`. `BowItem.shootProjectile` calls `shootFromRotation(shooter, getXRot(), getYRot() +
angle, 0, power, uncertainty)`, which uses `Mth` table trigonometry and then adds `getKnownMovement()` with its
y zeroed on the ground. `CrossbowItem.shootProjectile` calls `shoot` along `getViewVector(1.0F)` converted to
a JOML `Vector3f`, with no known movement. `LivingEntity.getViewYRot` returns `yHeadRot`, not `getYRot()`;
`Player.aiStep` copies `yRot` into it each tick, but a gametest mock player is never ticked and starts with a
random head yaw, so a test pose needs `setYHeadRot`. `ServerGamePacketListenerImpl.handleUseItem` snaps
`yRot`/`xRot` from the packet but not `yHeadRot`.

**Hits.** `ServerLevel.tickNonPassenger` raises `tickCount` before `tick()`, and `ProjectileUtil.computeMargin`
is `clamp((tickCount - 2) / 20F, 0, 0.3)`, so the first two ticks use no margin. Arrows search with
`getManyEntityHitResult(Level, Entity source, from, to, AABB, Predicate, float margin, ClipContext.Block,
boolean includeFromEntity)` and `stepMoveAndHit` takes the hit whose _entity position_ is nearest the start;
throwables use `getEntityHitResult(Level, Entity source, from, to, AABB, Predicate, float margin)`, nearest by
hit point. The search box is the projectile's box `.expandTowards(getDeltaMovement()).inflate(1.0)`, and an
arrow in water has already been dragged at that point. `Projectile.canHitEntity` requires
`canBeHitByProjectile()` (alive and pickable; `Player.isPickable` refuses spectators) and skips the owner's
vehicle stack until the projectile has left it; `AbstractArrow.canHitEntity` also skips players the owner
`!canHarmPlayer`. `ClipContext` has a `(from, to, Block, Fluid, CollisionContext)` constructor, and
`CollisionContext.positionContext(double y)` is a non-entity context whose `isAbove` compares that height,
which matches a projectile's own context for scaffolding and powder snow.

**Landing.** `AbstractArrow.onHitBlock` zeroes movement and backs the arrow off `0.05F * signum(movement)` on
each axis. `stepMoveAndHit` moves an arrow to an entity hit before the hit can discard it, and
`ThrowableProjectile.tick` moves to the hit before `onHit`. A thrown pearl whose owner is not a
`ServerPlayer` teleports that owner through `Entity.teleport`; `EntityReference` caches the entity, so a mock
owner not in the level still resolves. `Projectile.setOwner((Entity) null)` leaves a plain discard.

**Chunks and deprecations.** `LevelReader.hasChunkAt` is `@Deprecated`, and the level's `hasChunk(chunkX,
chunkZ)` it delegates to is a trap on the client: `LevelAccessor.hasChunk` defaults to
`getChunkSource().hasChunk`, but `ClientLevel` overrides it to return `true` unconditionally. Ask
`level.getChunkSource().hasChunk(chunkX, chunkZ)` instead: `ChunkSource.hasChunk` is
`getChunk(x, z, FULL, false) != null`, which `ClientChunkCache` answers only for chunks it has received, and
`ServerChunkCache` overrides to "a holder at FULL level exists". `ItemStack.getEnchantments()` is
NeoForge-deprecated in favour of `getTagEnchantments()` or `getAllEnchantments()`; the ranged enchantments
still read it for their own levels.

**Custom line geometry (the path line, verified 2026-09-30).** `OrderedSubmitNodeCollector.submitCustomGeometry(
PoseStack, RenderType, SubmitNodeCollector.CustomGeometryRenderer)` takes a `render(PoseStack.Pose, VertexConsumer)`
callback. `SubmitNodeCollection` stores `poseStack.last().copy()` with the callback and runs it later in the frame
from `CustomFeatureRenderer.buildGroup`, batched by render type, so transform the pose stack before the call, not
inside the callback. It files the submit under the outline phase if `renderType.isOutline()`, else
`translucentCustomGeometry` if `hasBlending()`, else `solid` — and `RenderTypes.lines()` blends
(`BlendFunction.TRANSLUCENT`), so custom lines land in the translucent phase, not `shapeOutlines` where
`submitShapeOutline(..., afterTerrain false)` goes. `RenderTypes.lines()` is `RenderPipelines.LINES`:
vertex format `DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH` (Position, Color, Normal, LineWidth),
`PrimitiveTopology.LINES`, no culling, default depth test, `VIEW_OFFSET_Z_LAYERING`, `ITEM_ENTITY_TARGET`.
`BufferBuilder.endLastVertex` throws `IllegalStateException("Missing elements in vertex: …")` when any format
element was not set, and for `LINES` copies each vertex once more, so a line is exactly two vertices —
separate segments, not a strip. The copies are what `core/rendertype_lines.vsh` (in the game jar, not the
sources jar) widens: it projects `Position` and `Position + Normal`, takes that screen direction, and pushes the
two copies (by `gl_VertexID` parity) to either side of it by `LineWidth / ScreenSize` — so the normal is the
line's direction, a zero normal is a NaN direction, and the width is in pixels. `setNormal` packs each component
into a signed byte clamped to ±1, so the normal must be a unit vector; `ShapeOutlineFeatureRenderer.buildGroup` writes
each edge as `addVertex(pose, x, y, z).setColor(argb).setNormal(pose, direction).setLineWidth(width)` for both
ends, with the edge's normalised direction as the normal. `VertexConsumer.addVertex(PoseStack.Pose, float, float,
float)` and `setNormal(PoseStack.Pose, float, float, float)` are defaults that transform through `pose.pose()` and
`pose.transformNormal`; `setLineWidth(float)` is abstract. `VoxelShape.clip(from, to, pos)` returns null for a ray
whose squared length is under `1.0E-7`, and when `from + 0.001 * (to - from)` lies in a full voxel it returns a hit
_there_, not at `from`.

**Phase order of custom lines against shape outlines (verified 2026-09-30, for the dashed marker).**
`FeatureRenderDispatcher.renderAllFeatures` runs `executeSolid`, `executeTranslucent`,
`executeTranslucentAfterTerrain`, `executeAlwaysOnTop`. `executeTranslucent` walks every order's
`SubmitNodeCollection` running `shadows`, `translucentModels`, `seeThroughNameTags`, `nameTags`, `texts` and then
`translucentCustomGeometry`; then walks them all again for `shapeOutlines` and `gizmos`; then again for
`translucentBlocksAndItems`, `breakingOverlay` and `waterMask`. So lines moved from `submitShapeOutline(...,
afterTerrain false)` to `submitCustomGeometry(..., RenderTypes.lines(), ...)` still draw in the same pass, just before
the shape outlines rather than among them. `ShapeOutlineFeatureRenderer` has no dash or gap support: it writes every
edge `VoxelShape.forAllEdges` yields, whole.

**Multishot volleys, verified 2026-09-30.**

- _Angles._ `ProjectileWeaponItem.shoot` sets `maxAngle = processProjectileSpread(...)`,
  `angleStep = n == 1 ? 0 : 2 * maxAngle / (n - 1)` and `angleOffset = (n - 1) % 2 * angleStep / 2`. Projectile i
  gets `angleOffset + direction * ((i + 1) / 2) * angleStep`, with `direction` starting at +1 and flipped after
  every fired projectile. For vanilla Multishot the volley is 0°, −10°, +10°, in spawn order.
- _Crossbow._ `CrossbowItem.shootProjectile` with no target turns `getViewVector(1)` about `getUpVector(1)`, the
  shooter's own up vector, which tilts with the pitch, using a JOML `Quaternionf.setAngleAxis`, then calls `shoot`.
  Aimed up or down, that is not a world-yaw turn: at 25° up and 3.5 blocks, a yaw turn misses by 0.07 blocks.
- _Bow._ `BowItem.shootProjectile` adds the angle to the yaw in `shootFromRotation`.
- _Client access._ `processProjectileCount` and `processProjectileSpread` take a `ServerLevel` only to build each
  effect's requirements context. The enchantment registry is synchronised to clients as
  `RegistryDataLoader.RegistryData(ENCHANTMENT, Enchantment.DIRECT_CODEC)`, whose codec includes `effects`, so the
  client can run an unconditioned `EnchantmentValueEffect.process(level, random, value)` itself.
- _Gametests._ `BowItem.releaseUsing` hard-codes an uncertainty of 1.0. A zero-spread bow volley needs the protected
  `shoot` through an `@Invoker` (`ProjectileWeaponShootInvoker`). `CrossbowItem.performShooting` is public and takes
  the uncertainty.

# Bow slow fall (Suspend)

Verified against the Minecraft 26.2 sources and the NeoForge 26.2.0.63 sources jar, then exercised by
`SuspendTests` on a mock player ticked whole.

**The travel path.** `Player.travel(Vec3)` overrides `LivingEntity.travel`, and every branch (passenger,
swimming, creative flight, ordinary) ends in `super.travel`. That dispatches to `travelInFluid` when
`shouldTravelInFluid` (water, lava or a NeoForge fluid type), `travelFallFlying` when gliding, and otherwise
the private `travelInAir`. `travelInAir` calls `handleRelativeFrictionAndCalculateMovement` —
`moveRelative(getFrictionInfluencedSpeed(friction), input)`, `handleOnClimbable`, then
`move(MoverType.SELF, getDeltaMovement())` — and only afterwards subtracts `getEffectiveGravity()` (0.08 for a
player) or applies levitation, then drags by 0.91 horizontally and 0.98 vertically. So the velocity stored after
an air tick is (moved - gravity) x 0.98: a cap applied only to the move leaves the stored velocity growing
underneath, and a cap applied only afterwards lets the first capped tick move at the old speed. Suspend caps the
velocity at `Player.travel` head and again at its returns.

**Air speed.** `getFrictionInfluencedSpeed` returns `getFlyingSpeed()` whenever `!onGround()`, and nothing else
calls it. `Player.getFlyingSpeed()` is `0.02F` (`0.025999999F` sprinting), or the abilities' flying speed while
creative-flying and not a passenger. `moveRelative` adds that speed times the input (normalised only when its
length exceeds 1), so one airborne tick from a standstill moves exactly `speed x input`.

**The bow's movement cut is client-side input scaling.** `LocalPlayer.modifyInput` scales the move vector by
0.98, then by `DataComponents.USE_EFFECTS` `speedMultiplier` while `isUsingItem()` and not a passenger.
`UseEffects.DEFAULT` is `(canSprint false, interactVibrations true, speedMultiplier 0.2F)` and the bow item sets
no explicit component. It never reaches `getFlyingSpeed`, so a multiplier there stacks with it; a server-side mock
player's input goes to `travel` unscaled.

**Tick order and sides.** `LivingEntity.tick` runs `updatingUsingItem()` (the use counter decrements) before
`aiStep()`, and `aiStep` calls `travel` only when `canSimulateMovement() && isEffectiveAi()`: for a `Player`, on
the server always, and on the client for the local player only. `ServerPlayer.doTick` runs that simulation and the
connection then `absSnapTo`s the player back to the last accepted packet position, so a real player's position is
the client's. `LocalPlayer.isUsingItem()` returns its own `startedUsingItem`; `getTicksUsingItem()` works on both
sides. `aiStep` resets fall distance before `travel` while Slow Falling or Levitation is active, and
`Player.aiStep` while creative-flying. `GameTestHelper.makeMockPlayer` is never added to the level; calling its
`tick()` runs the whole of this, `baseTick`'s fluid refresh included, and NeoForge's player tick events.

**Fall distance.** `Entity.move` calls `checkFallDamage(movement.y, onGround, …)` only when
`isLocalInstanceAuthoritative()`; `Entity.checkFallDamage` adds `-ya` when not in water and on landing calls
`Block.fallOn`, which calls `causeFallDamage`. On a real server the distance comes from
`ServerGamePacketListenerImpl.handleMovePlayer` → `doCheckFallDamage(clientDelta…)`, reset only when the packet
moved upward. `checkFallDistanceAccumulation` (distance cut to 1 while vertical velocity is above -0.5) runs only
from `updateFallFlying`. A slow descent therefore accumulates its full height unless something resets it.

**Floating kick.** `handleMovePlayer` sets `clientIsFloating = oyDist >= -0.03125 && !playerStandsOnSomething &&
!spectator && !server.allowFlight() && !mayFly() && !LEVITATION && !isFallFlying && !autoSpinAttack &&
noBlocksAround(player)`, where `noBlocksAround` tests the box inflated by 0.0625 and extended 0.55 down.
The private `tickPlayer` kicks after more than `getMaximumFlyingTicks` consecutive floating ticks. A descent of 0.125 per
packet is four times the threshold and never counts as floating.

**Attachments with neither serializer nor sync.** `AttachmentType.builder(Supplier).build()` with no `serialize`
and no `sync` is transient: never saved, and `AttachmentSync.syncEntityUpdate` returns at `type.syncHandler ==
null` before any connection, so `setData` is safe even on a mock `ServerPlayer`. `IAttachmentHolder.removeData`
drops it again. `CommonHooks.canContinueUsing(from, to)` is false when either stack is empty, so emptying the used
hand ends the use on the next `updatingUsingItem`. `CrossbowItem.getUseDuration` is 72000 at 26.2; its charge
length is `getChargeDuration`.

## Grindstone payout hook

Verified against `neoforge-26.2.0.63-sources.jar` (`GrindstoneEvent`, `CommonHooks`) and
`minecraft-patched-26.2.0.63-sources.jar` (`GrindstoneMenu`):

- `GrindstoneMenu`'s result slot `onTake` calls `CommonHooks.onGrindstoneTake` and **returns whenever it is
  called**, so the menu's own award code below it never runs. The hook computes vanilla's amount first
  (`xpFunction.apply(level)`: the `xp` field if it is above -1, else `ceil(cost / 2) + nextInt(ceil(cost / 2))` over
  both inputs' non-curse `getMinCost`), posts `GrindstoneEvent.OnTakeItem` carrying it, and awards `e.getXp()` with
  `ExperienceOrb.award` after the listeners. `GrindstoneEvent`'s javadoc says the amount is -1 unless set; that is
  true for `OnPlaceItem` and **not** for `OnTakeItem`, whose `getXp()` is vanilla's roll. `setXp` there changes the
  award; cancelling keeps both inputs and awards nothing.
- `OnPlaceItem` runs on every input change (`createResult`) and stores its return in the menu's `xp` field;
  `Integer.MIN_VALUE` means "no handler output, use vanilla".
- `ExperienceOrb.award` merges orbs by incrementing a **private `count`** with no getter, so summing `getValue()`
  over the orbs in a room under-reads a merged award. A test that wants the payout should read it from the event
  (a `HIGHEST` probe for the roll, a `LOWEST` probe for the award) rather than count orbs.
- `NeoForge.EVENT_BUS.addListener(EventPriority, Consumer)` and `unregister(consumer)` work for a test probe; a
  probe must be removed in a `finally` because it is a static registration.
- `EnchantmentHelper.getEnchantmentsForCrafting` is the vanilla-consistent read: `getComponentType` picks
  `STORED_ENCHANTMENTS` for `Items.ENCHANTED_BOOK` and `ENCHANTMENTS` otherwise. `ItemStack.enchant` writes through
  the same choice, and `updateEnchantments` returns empty and writes nothing if the item lacks the component.

# Hoe use and the item-use event (Furrow)

Verified against Minecraft 26.2 and the NeoForge 26.2.0.63 sources. `UseItemOnBlockEvent` has three phases,
`ITEM_BEFORE_BLOCK`, `BLOCK` and `ITEM_AFTER_BLOCK`, and no post phase. It is posted from inside
`ItemStack.useOn` and `onItemUseFirst` before the item's own code runs, so cancelling with
`cancelWithResult(result)` replaces the item's use and the result is what the caller sees. On the server
`ItemStack.useOn` then calls `CommonHooks.onPlaceItemIntoWorld`, which captures block snapshots and posts the
placement events protection mods cancel, so `Item.useOn` called directly skips them. Calling `ItemStack.useOn`
from a listener posts the event again and needs a re-entry guard.

`HoeItem.useOn` returns `PASS` with no side effect when `getToolModifiedState(ctx, HOE_TILL, false)` is null; on
a success it plays the sound and, server side, changes the block and calls `hurtAndBreak(1, player, hand)`.
`InteractionResult` is sealed (`Success`, `Fail`, `Pass`, `TryEmptyHandInteraction`) and only `Success`
`consumesAction()`. `ItemStack.hurtAndBreak(int, LivingEntity, InteractionHand)` empties the stack when the
last point goes. `Entity.mayInteract(ServerLevel, BlockPos)` is overridden by `ServerPlayer` to add spawn
protection and the world border through `ServerLevel.mayInteract`. `ItemTags.HOES` exists. A plain
`makeMockPlayer` has `mayBuild` true, so `ItemStack.useOn` on it takes the ordinary path.

# Crop drops and replanting (Replanter)

Verified against Minecraft 26.2 and the NeoForge 26.2.0.63 sources. `BlockDropsEvent` documents no promise about
the block: it "will either have already been removed from the world, or will be removed after the event
terminates". `ServerPlayerGameMode.destroyBlock` calls `removeBlock` (through `onDestroyedByPlayer`) before
`Block.playerDestroy`, which is what fires the event, so a player breaking a block sees it already gone.
`getDrops()` is a mutable `List<ItemEntity>`; an entity's stack can be replaced with `ItemEntity.setItem`.
`Block.asItem()` is the item that places a crop (wheat seeds, carrot, potato, beetroot seeds, nether wart, cocoa
beans, sweet berries). Crops keep an `age` property: 0-7 for wheat, carrots and potatoes, 0-3 for beetroots,
nether wart and sweet berries, 0-2 for cocoa; `CropBlock.isMaxAge` covers only `CropBlock` subclasses. Cocoa's
`canSurvive` reads the block at `pos.relative(FACING)` and needs a jungle log there. `Inventory.INVENTORY_SIZE`
is the 36 main slots and `Inventory.SLOT_OFFHAND` the offhand index.

# Right-click order and swing source (Harvester)

Verified against Minecraft 26.2 and the NeoForge 26.2.0.63 sources. `ServerPlayerGameMode.useItemOn` runs the
item's `onItemUseFirst` (event phase `ITEM_BEFORE_BLOCK`), then the block's `useItemOn` and, on
`TryEmptyHandInteraction`, its `useWithoutItem`, then the item's `useOn` (event phase `ITEM_AFTER_BLOCK`). Any
result that `consumesAction()` from an earlier step ends the interaction, so a block that handles the click in
`useWithoutItem` (a sweet berry bush picking berries) is never seen by the last phase. `InteractionResult.SUCCESS`
swings from the client's prediction; `SUCCESS_SERVER` has `SwingSource.SERVER` and makes
`ServerGamePacketListenerImpl` call `player.swing(hand, true)`; `CONSUME` does not swing.
`ServerPlayerGameMode.destroyBlock` is `playerWillDestroy`, then `removeBlock` (which calls `onDestroyedByPlayer`
and `Block.destroy`), then `playerDestroy`; `Player.preventsBlockDrops()` (creative's `instabuild`) skips the
drops. `Player.blockActionRestricted(Level, BlockPos, GameType)` and the nullable abstract `Player.gameMode()`
carry adventure and spectator rules. `ItemStack.onItemUseFirst(UseOnContext)` is public.

# Cancelling a player's block break (Replanter shield)

Verified against the NeoForge 26.2.0.63 sources. `BreakBlockEvent(Level, BlockPos, BlockState, Player)` fires on
**both** the client and the server, and is cancellable. A cancel made only on the server leaves the client's
prediction standing unless `event.setNotifyClient(true)` is set, which makes the server send a
`ClientboundBlockUpdatePacket`; NeoForge's own advice is to run the handler on both sides instead, which is
impossible for a rule the client cannot know. `event.getLevel()` is a `LevelAccessor`, so `instanceof ServerLevel`
is the server check and gives `dimension()`. `ServerStoppedEvent` (in `event.server`) is the hook for clearing
static state. Two `makeMockPlayer` players have different UUIDs. `GameTestHelper.runAfterDelay(ticks, Runnable)`
runs the body that many ticks later inside the same test's time limit.

# Tree felling, leaf decay and sapling lookup (Timber)

Verified against the cached Minecraft 26.2 / NeoForge-patched sources while completing Cellar `26f83fce`.
`ServerPlayerGameMode.destroyBlock(BlockPos)` posts the break event before reading the held stack again,
copying it for drops and calling `ItemStack.mineBlock(Level, BlockState, BlockPos, Player)`. Extra cuts inside
that event must reserve the final durability point for the original cut; otherwise vanilla rereads an empty
hand. Creative's `Player.preventsBlockDrops()` branch skips both mining wear and `playerDestroy`.
`BlockState.onDestroyedByPlayer(...)` returns whether removal succeeded, after which vanilla calls
`Block.destroy(LevelAccessor, BlockPos, BlockState)` even when the tool cannot harvest drops.

`LeavesBlock` exposes `PERSISTENT` and `DISTANCE` properties. A leaf randomly ticks only when nonpersistent
and distance seven, and its random tick drops ordinary resources with no tool before removing it. Calling
`BlockState.randomTick(ServerLevel, BlockPos, RandomSource)` after scheduled distance updates accelerates
decay while preserving neighbouring log support and ignoring Silk Touch on the axe.

`LootTable.getRandomItems(LootParams, RandomSource)` permits an explicit random source, and block loot
accepts `ORIGIN`, `BLOCK_STATE` and `TOOL`. `LegacyRandomSource.next(int bits)` feeds its integer, boolean,
float and double draws; overriding it with zero reveals vanilla's sapling chance branch without retrying
random drops. Its Gaussian sampler needs a separate override to avoid looping on a constant source.
The loot origin should be the actual leaf position for custom location conditions. This samples one branch,
not every possible branch of an arbitrary custom table. Mangrove leaves have no propagule drop branch.

`GameTestHelper.makeMockPlayer(GameType)` overrides `gameMode()` but does not update abilities;
`makeMockServerPlayer(GameType)` does both. Use the latter for creative tests. Equipping a main-hand axe
replaces the selected inventory slot, so test saplings must be placed in other slots first.

## Curse repair hooks

Verified from the 26.2 merged sources while implementing Fragility:
`ItemStack.setDamageValue(int)` delegates to the item's setter. `RepairItemRecipe.canCombine(ItemStack,
ItemStack)` is private static and gates both matches and assembly; assembly repairs a fresh stack before
copying curses. `GrindstoneMenu.mergeItems(ItemStack, ItemStack)` also repairs before copying the second
input's curses. Both need input guards. `AnvilUpdateEvent` receives the vanilla output after computation;
cancel repair inputs rather than charging for an unchanged result. `ExperienceOrb.repairPlayerItems`
is private and returns unused XP; the existing Phantom Mantle Mending mixin owns this selection.

## Actual death and weapon attribution

`LivingEntity.die(DamageSource)` fires cancellable `LivingDeathEvent` before `handleKillingBlow()` sets
protected `dead`. A RETURN mixin checks that flag and guards repeated calls before spawning Risen bodies.
`DamageSource.getWeaponItem()` delegates to its direct entity: living entities return their main hand,
while arrows return their fired weapon. `Mob.convertTo(EntityType, ConversionParams, EntitySpawnReason,
ConversionParams.AfterConversion)` returns the new mob; copy the saved Risen marker there to preserve it
across drowning and curing. `EntityType.create(Level, EntitySpawnReason.CONVERSION)` creates fresh equipment.

## Durability break and explosion

`ItemStack.hurtAndBreak(int, ServerLevel, LivingEntity, Consumer<Item>)` applies item hooks and Unbreaking
before `applyDamage(int, LivingEntity, Consumer<Item>)`. The latter sets damage, checks `isBroken()`, then
calls `shrink(1)` and the break callback. Volatility wraps that shrink to read the curse before an empty
stack loses its components, but consumes the item before dealing explosion damage. `Level.explode(Entity,
double, double, double, float, boolean, ExplosionInteraction)` accepts a null source; `NONE` keeps blocks,
and null source includes the holder in `ServerExplosion`'s entity query.

## Successful block removal and click direction

`PlayerInteractEvent.LeftClickBlock` exposes `getFace()` and START/STOP/ABORT action; retain START's face
through delayed mining. `ServerPlayerGameMode.destroyBlock(BlockPos)` returns true even when its private
`removeBlock(BlockPos, BlockState, boolean, ItemStack)` returns false. Hook the latter's RETURN for successful
removal. It runs after original tool wear and before `playerDestroy` uses a saved tool copy. Extra cuts through
`destroyBlock` post `BreakBlockEvent`, including third-party protection. `setNotifyClient(false)` on
a test's denied break avoids trying to send through a mock player's absent connection.

## Day/night clocks and exact clock wear

26.2 uses `Level.getDefaultClockTime()` and `DimensionType.defaultClock()` rather than day-time setters.
`ServerClockManager.setTotalTicks(Holder<WorldClock>, long)` changes a clock; tests restore it alongside
`ServerLevelData.setGameTime(long)`. `hasFixedTime()` and `hasSkyLight()` gate normal day/night dimensions.
`Level.isBrightOutside()` depends on sky darkening and weather, so Dusk uses clock time for its day/night rule.
An invoker for `ItemStack.applyDamage(int, LivingEntity, Consumer<Item>)` applies exactly one clock wear while
preserving normal break callbacks and Volatility, without rolling Unbreaking again.

## Burden jump height and shared prediction

`LivingEntity.getJumpPower(float)` is protected and returns `JUMP_STRENGTH * multiplier * blockJumpFactor`
plus `getJumpBoostPower()`. `jumpFromGround()` is public and calls it through the no-argument overload.
Its return can be modified on both logical sides after potion/block factors. `getEffectiveGravity()` is
protected double and `getAirDrag()` protected float; the latter derives vertical drag from the air-drag
attribute. Air travel moves using the current velocity, then subtracts effective gravity and multiplies
vertical velocity by drag. Burden inverts that discrete ascent to target height instead of velocity.
Its transient `MOVEMENT_SPEED` modifier syncs with the ordinary player attributes, so the common jump hook
can read the same buildup on the server and controlling client without syncing the held-time attachment.

## Airborn movement and airborne mining

Verified against Minecraft 26.2 and NeoForge 26.2.0.63 sources.
`Player.getDestroySpeed(BlockState, @Nullable BlockPos)` divides speed by five when `!onGround()`,
after the independent submerged-mining multiplier and before `EventHooks.getBreakSpeed`. Modifying
that one gate preserves water penalties and other mods? final speed decisions.
`LivingEntity.getEffectiveGravity()` is a protected double; `Player.travel(Vec3)` and
`Player.getFlyingSpeed()` are common-side movement hooks, as recorded under Suspend.
`LocalPlayer.isShiftKeyDown()` reads current input; the server receives secondary-action state.
`ServerGamePacketListenerImpl.handleMovePlayer(ServerboundMovePlayerPacket)` sets private
`clientIsFloating` for nearly stationary unsupported movement. Clearing it after ordinary packet
validation only during an authorized timed hover prevents the 80-tick floating kick at level IV.
`AttachmentType.Builder.sync(predicate, StreamCodec)` sends only to matching recipients; predicate
can exclude mock players with a null `connection`. A transient owner-only timestamp attachment
lets clients predict movement while the server publishes a failed activation without per-tick packets.

## Windbreaker glide and rocket speed

Verified against Minecraft 26.2 and NeoForge 26.2.0.63 sources.
`LivingEntity.updateFallFlyingMovement(Vec3)` is a private velocity map; it uses effective gravity,
lift, pitch-driven momentum exchange and steering, then multiplies by `(0.99F, 0.98F, 0.99F)`.
There is no hard flight-speed cap. Evaluating `s * F(v / s)` preserves that map in scaled units and
raises terminal speeds without compounding a multiplier each tick.
`FireworkRocketEntity.tick()` applies `v + look * 0.1 + (look * 1.5 - v) * 0.5` on each axis
while its private nullable `attachedToEntity` is fall-flying. Scaling both thrust constants by the
same `s` makes the rocket and glide maps agree; unattached fireworks retain their original constants.
`LivingEntity.canGlideUsing(ItemStack, EquipmentSlot)` is public static and checks usable glider gear;
Phantom Mantle?s existing override checks its separate wing pool.

## Rocketeer input, inventory fireworks and takeoff

Verified against Minecraft 26.2 and NeoForge 26.2.0.63 sources.
`LocalPlayer.aiStep()` updates `ClientInput.keyPresses` with `input.tick()`, then invokes
`ClientHooks.onMovementInputUpdate(Player, ClientInput)`. Reading the jump edge after that hook
respects remaps and mod input changes. `LocalPlayer.tick()` sends changed
`ServerboundPlayerInputPacket(Input)` before position packets.
`ServerGamePacketListenerImpl.handlePlayerInput(ServerboundPlayerInputPacket)` checks its thread,
then calls `ServerPlayer.setLastClientInput(Input)`. Injecting before that call retains the previous
jump bit; `getLastClientInput().jump()` exposes it. Public `hasClientLoaded()` gates active play.
`LivingEntity.jumpFromGround()` is public, with normal motion, `needsSync = true` and
`CommonHooks.onLivingJump(this)`; `ServerPlayer` adds jump statistics and exhaustion afterwards.
Protected `getAirDrag()` and public final `getGravity()` provide ascent physics. Effective gravity
uses Slow Falling's 0.01 while stationary, so it must not set a takeoff impulse meant for normal ascent.
`Player.startFallFlying()` sets the shared gliding flag; beginning at the apex preserves a fixed
two-block ascent through normal `Player.travel(Vec3)` collision handling.
`FireworkRocketEntity(Level, ItemStack, LivingEntity)` copies the source rocket's components and
attaches to its wearer. `getItem()` exposes that copy. Reserving it until the apex preserves full
flight duration and vanilla explosion behavior. `ItemStack.consume(int, LivingEntity)` honors
infinite materials; inventory `getContainerSize()`/`getItem(int)` includes the offhand slot.

## Rocket jumps during hover

`LocalPlayer.aiStep()` invokes `Player.tryToStartFallFlying()` on a fresh airborne jump before
sending changed input. Suppressing that common method while hovering leaves the jump available
to the existing server input handler and lets the client predict vertical lift instead.
`FireworkRocketEntity.tick()` supplies thrust only while its holder is fall-flying, so an attached
rocket alone cannot lift a hovering player. A bounded vertical velocity through Player.travel
retains collision handling; public `Entity.verticalCollision` identifies a ceiling-stopped pulse.

## Rocketeer two-press takeoff prediction

Verified against the pinned 26.2 sources: `LocalPlayer.aiStep()` calls `tryToStartFallFlying()` for a fresh
jump before completing that tick's ordinary movement, and before `LocalPlayer.tick()` sends its changed
input packet. The glide command is sent only when that method returns true. Count fresh input edges after
the movement-input hook, so a second grounded press can predict takeoff before vanilla tries gliding.
For airborne activation, allow the ordinary glide attempt only on the confirmed second press; the server
input hook supplies its one rocket, without invoking `jumpFromGround()` again. `LocalPlayer.aiStep()` sets
`jumpTriggerTime = 7` for the existing creative-flight double-tap timer; Rocketeer uses a seven-tick input
window. `LivingEntity.jumpFromGround()` has no internal grounded precondition, so Rocketeer's common hook
must explicitly restrict its takeoff impulse to prepared grounded launches. `Player.startFallFlying()` at
the ascent apex bypasses the pending-takeoff guard on `tryToStartFallFlying()`.

## Hover landing and recharge deadlines

`Player.travel(Vec3)` updates `onGround()` from collision before returning. Ground launch can clear
that flag before the next travel call, so a HEAD-only landing reset misses a real landing. Observe
travel's RETURN and accepted `ServerGamePacketListenerImpl.handleMovePlayer` results instead.
`ServerLevelData.setGameTime(long)` permits deterministic duration/cooldown boundaries in synchronous
gametests; restore the original game time in `finally` so other cases retain their own clock.

## Returning from hover to gliding

`Player.tryToStartFallFlying()` is public boolean; it calls `startFallFlying()` only when not already
gliding, `canGlide()` succeeds and the player is not in water. NeoForge's `LivingEntity.canGlide(boolean)`
uses the entity's `GLIDING_FLIGHT` attribute on NeoForge connections and rejects grounded, mounted or
levitating players. Equipment updates refresh during `LivingEntity.tick()`; checking the current stack
with public static `LivingEntity.canGlideUsing(ItemStack, EquipmentSlot)` also rejects removed or spent
wings before an equipment-attribute refresh. Phantom Mantle's existing eligibility mixin uses its
separate wing-wear pool. Normal player ticking in gametests refreshes elytra attributes before testing
the same glide-start method used for common client/server hover exit.

## Reviewed runes, artifacts and live workstation hooks

Verified against Minecraft 26.2 and NeoForge 26.2.0.63 sources while integrating the reviewed reference:

- `Item.appendHoverText(ItemStack, Item.TooltipContext, TooltipDisplay, Consumer<Component>, TooltipFlag)`
  supplies the custom rune hint. `DataComponents.MAX_STACK_SIZE` can make a prepared rune unstackable while
  leaving blank tablets stackable. Enchantment cargo uses `ENCHANTMENTS`; books use `STORED_ENCHANTMENTS`.
- `SimpleMenuProvider` accepts a menu factory and title; NeoForge's
  `ServerPlayer.openMenu(MenuProvider, Consumer<RegistryFriendlyByteBuf>)` supplies the extra-data writer.
  The Rune Inscriber sends its `BlockPos` and returns both physical inputs through
  `AbstractContainerMenu.clearContainer` on close.
- `AnvilUpdateEvent(ItemStack left, ItemStack right, @Nullable String name, ItemStack result, int xpCost,
  int materialCost, Player player)` fires after vanilla result computation. Input getters return copies;
  canceling suppresses output. This permits ordinary repairs while blocking unpaid gated merges and Rune application.
- `MagmaCube` is in `net.minecraft.world.entity.monster.cubemob`; `getSize()` distinguishes eligible large
  death rewards from split descendants. `ChunkPos` uses record accessors `x()` and `z()`.
- `Entity.interact(Player, InteractionHand, Vec3)` is the custom relic interaction hook;
  `hurtServer(ServerLevel, DamageSource, float)` can refuse damage. `ValueInput`/`ValueOutput` preserve
  claimed state and relic kind.
- `TextureMapping.layer0` accepts `net.minecraft.client.resources.model.sprite.Material`, not an Identifier;
  generated flat models can point all Rune variants at the single approved `item/rune_base` texture.
- `LivingDamageEvent.Pre` receives damage after armor/enchantment mitigation, before absorption hearts.
  Stasis safety uses health plus absorption. `AbstractArrow` snapshots the firing weapon; retaining its
  live identity is necessary when a later Ricochet impact must spend the actual bow's integrity.
- `UUIDUtil.CODEC` supports persistent UUID item data and `optionalFieldOf("weapon_id")` preserves decoding
  of older Ricochet attachments lacking the field. The loaded arrow can resolve the exact source stack in
  its owner's inventory instead of charging another bow of the same type.
- `ArrowLooseEvent.getBow()` supplies the actual firing stack before bow or crossbow arrow construction.
  Assigning its identity here precedes the `AbstractArrow` snapshot and distinguishes identical main-hand
  and offhand bows without guessing from component equality.
- `ServerLevel.sendParticles` supplies the relic's vanilla End Rod trail.
  `Entity.playSound(SoundEvent, float, float)` broadcasts its amethyst chimes;
  `Entity.gameEvent(Holder<GameEvent>, Entity)` supplies the opening game event. Quiet Monolith motes reuse
  the vanilla amethyst-shard item model and freeze their client animation phase near a player.

## Rune Inscriber GUI bounds and tooltip regression checks

Verified against `minecraft-patched-26.2.0.63-sources.jar` while fixing the workstation:

- `GuiGraphicsExtractor.outline(int x, int y, int width, int height, int color)` takes dimensions;
  `fill(int x0, int y0, int x1, int y1, int color)` takes opposite corners. Supplying the bottom-right
  coordinates to `outline` enlarges a centered panel by its screen offset.
- `AbstractContainerMenu.addStandardInventorySlots(Container, int left, int top)` adds three inventory
  rows at 18px spacing and the hotbar at `top + 58`. Menu and screen must share the same origin.
- `AbstractContainerScreen.extractContents` translates the extractor pose by `leftPos/topPos` before
  labels and slots; backgrounds use absolute screen coordinates. `Font.split` with centered text allows
  refusals to wrap inside a bounded area above the apply button.
- `ItemStack.getTooltipLines(Item.TooltipContext, Player, TooltipFlag)` accepts a null player.
  `Item.TooltipContext.of(Level)` provides registry access for real stored-book tooltip checks on the
  headless test server. Both enchantment components emit their lines through `Enchantment.getFullname`.

## Rune-only carrier factories and migration

Verified against the pinned 26.2 sources and the running headless server:

- `CreativeModeTabs.generateEnchantmentBookTypesOnlyMaxLevel` and `generateEnchantmentBookTypesAllLevels`
  enumerate every enchantment and call `EnchantmentHelper.createBook(EnchantmentInstance)` without acquisition
  tag filtering. A common factory injection can return a physical rune for exactly the reviewed Rune powers.
- `CreativeModeTabs.tryRebuildTabContents(FeatureFlagSet, boolean hasPermissions, HolderLookup.Provider)`
  builds category tabs before search. `allTabs()`, `CreativeModeTab.getDisplayItems()` and
  `getSearchTabDisplayItems()` allow real headless assertions that no parent/search entry is a Rune book.
- `Inventory.placeItemBackInInventory(ItemStack, boolean shouldSendSetSlotPacket)` splits by item stack limits
  and drops overflow when no slot remains. Passing `false` skips immediate connection packets while retaining
  normal inventory behavior, so legacy mixed-book migration can preserve every physical carrier copy.
- `PlayerEvent.PlayerLoggedInEvent` and `PlayerTickEvent.Post` run migration on login and once per second for
  `ServerPlayer`; ordinary books and already migrated runes are unchanged on repeat runs.

## Optional JEI Rune subtype identity

Verified against the [official JEI 26.2 source](https://github.com/mezz/JustEnoughItems/tree/26.2) and the
installed `jei-26.2-neoforge-30.25.0.177.jar` public signatures with `javap`:

- Maven `https://maven.blamejared.com/` publishes `mezz.jei:jei-26.2-neoforge-api:30.25.0.177`.
  Compile-only API linkage and an unreferenced `@JeiPlugin` class keep JEI optional at runtime.
- [`ISubtypeRegistration.registerFromDataComponentTypes(Item, DataComponentType<?>...)`](https://github.com/mezz/JustEnoughItems/blob/26.2/Common/src/api/java/mezz/jei/api/registration/ISubtypeRegistration.java)
  with one component registers its value as subtype data in both `UidContext.Ingredient` and `Recipe`.
  `DataComponents.ENCHANTMENTS` supplies Rune power/level equality and distinguishes the blank tablet.
  Custom names, count, and Phantom wing wear do not split otherwise equivalent Rune variants.
- `IModPlugin.registerItemSubtypes(ISubtypeRegistration)` is the registration callback; `getPluginUid()`
  returns `Identifier`. `@JeiPlugin` has CLASS retention, so `Class.isAnnotationPresent` cannot detect it.
  [`ForgePluginFinder`](https://github.com/mezz/JustEnoughItems/blob/26.2/NeoForge/src/main/java/mezz/jei/neoforge/startup/ForgePluginFinder.java)
  uses `ModList.get().getAllScanData()` and ASM annotation data to discover plugins.
- JEI's creative ingredient collection deduplicates by `IStackHelper.getUidForStack(ItemStack, UidContext)`.
  The isolated regression fixture constructs the shipped `SubtypeRegistration`, `SubtypeManager`, and
  `StackHelper`, calls the actual plugin, and checks the real creative catalogue. Reflection keeps private
  JEI library classes out of the main compile dependency. The normal gameplay suite contains no JEI jar.

## Artifact acquisition regression fixtures

Verified against the cached Minecraft 26.2 sources, NeoForge 26.2.0.63 sources and bus 8.0.5 sources:

- Vanilla entity constants live on `EntityTypes`; `EntityType<T>.create(Level, EntitySpawnReason)`
  constructs the typed fixture. `MagmaCube.setSize(int, boolean)` configures its large/split phases.
- `LivingEntity.die(DamageSource)` captures death loot and fires `LivingDropsEvent` even when vanilla
  drops are empty. `LivingDropsEvent(LivingEntity, DamageSource, Collection<ItemEntity>, boolean)`
  supplies the mutable drops. `setLastHurtByMob(LivingEntity)` establishes remembered kill credit;
  `getKillCredit()` returns the remembered player/mob separately from the killing damage source.
- `IEventBus.addListener(EventPriority, Consumer<T>)` and `unregister(Object)` permit scoped fixture
  listeners. A HIGHEST listener can seed only the active victim's final artifact draw; LOWEST observes
  the actual reward and cancels fixture item spawning. Both listeners are removed in `finally`.
- `LivingEntity.captureDrops(Collection<ItemEntity>)` captures ordinary pre-death
  `dropFromLootTable(ServerLevel, DamageSource, boolean, ResourceKey<LootTable>)` rolls. This is the same
  vanilla table path used by Pilfer and does not fire the actual-death reward event.
- `RandomizableContainer.setLootTable(ResourceKey<LootTable>, long)` sets pending chest loot.
  `RandomizableContainerBlockEntity.createMenu(int, Inventory, Player)` unpacks it, and
  `RandomizableContainer.unpackLootTable(Player)` clears the table before filling the inventory.
  `BlockEntity.saveWithoutMetadata(HolderLookup.Provider)` and `loadWithComponents(ValueInput)`
  round-trip an emptied chest without restoring that pending table. `ChestBlockEntity(BlockPos,
  BlockState)` plus `setLevel(Level)` supplies the live server fixture without placing a world block.

## GeckoLib 5 ritual trace objects

Historical experiment, removed from runtime by the user's 2026-10-03 particle replacement request.

Verified against [official GeckoLib 26.2 sources](https://github.com/bernie-g/geckolib/tree/26.2),
compilation with the NeoForge 5.5.6 jar and the running headless server:

- The namespace is `com.geckolib`. Modrinth release `IEGPh4CJ` contains
  `geckolib-neoforge-26.2-5.5.6.jar`; the Maven version label `5.5.6` alone selected a Forge artifact.
- `GeckoLibResources` loads `geckolib/models` and `geckolib/animations`, strips those prefixes and the
  supported file suffixes for cache identifiers. `GeoModel.getModelResource(GeoRenderState)` and
  `getAnimationResource(T)` therefore return truncated identifiers such as `aetherial:ritual/glyph_loom`.
  `getTextureResource(GeoRenderState)` still returns the full `textures/...png` identifier.
- `GeoObjectRenderer<T, O, R>` accepts a `GeoModel<T>` and supports ordinary render-only `GeoAnimatable`
  instances. `GeoAnimatable` requires `registerControllers(AnimatableManager.ControllerRegistrar)` and
  `getAnimatableInstanceCache()`. `GeckoLibUtil.createInstanceCache(animatable, false)` creates an
  `InstancedAnimatableInstanceCache`; independent objects can each use instance ID zero without mixing work.
- `fillRenderState(T, O, R, float)` calls `addRenderData` before extracting animation controller state.
  Override `addRenderData` for custom `DataTicket` values and `DataTickets.TICK`. Call
  `performRenderPass(R, PoseStack, SubmitNodeCollector, CameraRenderState)` with the captured state during
  block-entity submission. `GeoObjectRenderer.adjustRenderPose(RenderPassInfo<R>)` normally adds
  `(0.5, 0.51, 0.5)`; the altar already supplies its working origin and overrides that translation.
- `AnimationController(String, int, AnimationStateHandler<T>)` accepts zero transition ticks.
  `RawAnimation.begin().thenPlayAndHold(String)` selects a named holding clip. The protected
  `initializeNewAnimation(T, GeoRenderState, GeoModel<T>, double, int)` creates `timeline`, `timelineTime`
  and `animationPoint`. The initial ritual seek sets timeline time from the server-derived normalized clock
  and recreates the point with `timeline.createAnimationPoint(...)`. Later controller progression uses
  differences in render-state age divided by twenty. `GeoRenderState.getAnimatableAge()` returns
  `DataTickets.TICK` directly; `AnimationProcessor.extractControllerStates(...)` does not rewrite that age.
  This initialization hook is internal API and must be rechecked before upgrading GeckoLib.
- `BlockPos.CODEC.listOf()` encodes and decodes a capped source-position snapshot through `NbtOps.INSTANCE`
  and `ValueInput.read`. `getUpdateTag(HolderLookup.Provider)` can include those render-only fields while
  `saveAdditional(ValueOutput)` omits them. The staging gametest verifies both paths separately.

Compilation verifies renderer signatures; the headless server verifies snapshot behavior and dependency
loading. Native Blockbench checks verify the authored rigs. None of these verifies Minecraft rendering.

## Native colored ritual particles

Verified against the pinned Minecraft 26.2 source jar, NeoForge 26.2.0.63 source jar, compilation and live
headless registry/codec fixture:

- `DeferredRegister<ParticleType<?>>` attaches to `Registries.PARTICLE_TYPE`. A `ParticleType<T>(false)`
  implements `codec(): MapCodec<T>` and `streamCodec(): StreamCodec<? super RegistryFriendlyByteBuf, T>`.
  `ColorParticleOption.codec(type)` and `streamCodec(type)` provide vanilla color serialization.
  `ColorParticleOption.create(type, int)` accepts packed ARGB; getters expose RGBA as floats.
  `ParticleTypes.CODEC` dispatches by registered type; the live fixture round-trips both custom types.
- `RegisterParticleProvidersEvent.registerSpriteSet(ParticleType<T>, ParticleResources.SpriteParticleRegistration<T>)`
  is a client mod-bus hook. The corresponding `assets/<namespace>/particles/<id>.json` must exist.
  Texture identifiers such as `aetherial:ritual_spark` resolve under `textures/particle/`; they do not
  include the old `particle/` prefix inside the JSON identifier.
- `ParticleProvider<T>.createParticle(T, ClientLevel, double, double, double, double, double, double,
  RandomSource)` has the new explicit random-source argument. `SingleQuadParticle` takes a
  `TextureAtlasSprite`; `SpriteSet.get(RandomSource)` selects one. Override `getLayer()` with
  `SingleQuadParticle.Layer.TRANSLUCENT`, not the older `getRenderType()` path.
- `SingleQuadParticle` exposes `quadSize`, `alpha`, `roll`, `oRoll`, color setters and normal `Particle`
  age/lifetime/velocity/friction fields. Its superclass tick moves and interpolates through `xo/yo/zo`.
  A full-bright particle returns packed light `0xF000F0` from `getLightCoords(float)`.
- `Level.addParticle(ParticleOptions, x, y, z, vx, vy, vz)` uses the normal local engine. For
  `ServerLevel.sendParticles(options, x, y, z, 0, vx, vy, vz, 1)`, count zero preserves the supplied
  velocity; a positive count instead samples a cloud. This lets server outcomes keep planned directions.

The fixture was falsified by changing the custom type's limiter override from false to true; the exact
new test failed at tick zero before source restore. These checks do not verify Minecraft rendering.

Additional enchantment-signature accents, checked against the pinned 26.2 source and compiled bridge:
`ParticleTypes.CRIT`, `HEART`, `COMPOSTER`, `SPLASH`, `NAUTILUS` and `ASH` are simple particle types.
`ParticleResources` registers Crit, Heart, SuspendedTown/ComposterFill, Splash, FlyTowardsPosition/Nautilus
and Ash providers respectively. Nautilus auxiliary values are target offsets, not ordinary velocities;
water splash uses its own falling motion. These are sparse material accents; custom sparks own precise
paths and inward infusion. The preview approximates native lifetimes and motion.

`HolderLookup.RegistryLookup.listElements()` exposes registered enchantment holders and
`Holder.Reference.key().identifier()` supplies the ID; the live coverage fixture finds 43 vanilla and
41 mod powers. `Codec.STRING.listOf()` carries committed motif names through update tags using the same
`NbtOps`/`ValueInput.read` path as source positions. Disk saves omit the list, and legacy single-motif
updates remain readable. Headless fixtures verify reconstruction, not actual client packet delivery.

## Raised altar item visibility and finale snapshots

Verified against the pinned Minecraft 26.2 and NeoForge 26.2.0.63 sources while adding the infusion finale:

- `BlockEntityRenderer<T, S>` extends NeoForge's `IBlockEntityRendererExtension<T>`.
  `getRenderBoundingBox(T)` defaults to the unit cube at the block position. The patched
  `BlockEntityRenderDispatcher.tryExtractRenderState(..., Frustum)` checks that box before extracting
  render state. Override it to include the raised item; `shouldRenderOffScreen()` is not necessary.
- `AABB(BlockPos)`, `expandTowards(double, double, double)` and `inflate(double, double, double)` supply
  the finite expanded bound. Particles retain their own engine bounds.
- `CompoundTag.putDouble(String, double)` plus `ValueInput.read(String, Codec.DOUBLE)` carries the
  runtime lift/rotation through an update tag. Finale fields are deliberately excluded from
  `saveAdditional`; the live staged fixture checks late-viewer reconstruction and disk omission separately.

## Mounted Frost Walker location effects

Verified from pinned 26.2 sources: LivingEntity.onChangedBlock(ServerLevel, BlockPos) dispatches location effects on changed block positions and ground impact. Enchantment.runLocationChangedEffects(ServerLevel, int, EnchantedItemInUse, LivingEntity) preserves the enchantment's predicates and slot matching. EnchantedItemInUse(ItemStack, EquipmentSlot, LivingEntity) retains rider ownership while the mount supplies effect position. Horse classes live under net.minecraft.world.entity.animal.equine; entity constants live in EntityTypes. AbstractHorse.getControllingPassenger() requires a saddle for player control. Frost Walker's vanilla location predicate requires grounded state and no vehicle, so dispatching against the mount rather than its passenger keeps those checks meaningful.

## Tamed fire lifecycle and native visuals

Verified from pinned 26.2 sources: FireBlock.tick performs support, rain and age checks before its first checkBurnOut(Level, BlockPos, int, RandomSource, int, Direction) call. Cancelling there prevents both neighbor burnout and air spread without removing normal extinguishing. Its private getStateWithAge(LevelReader, BlockPos, int) reconstructs vanilla fire through BaseFireBlock.getState(BlockGetter, BlockPos); a separate fire block must preserve identity at that return. Block.withPropertiesOf(BlockState) copies shared state properties.

ServerLevel.canSpreadFireAround reads GameRules.FIRE_SPREAD_RADIUS_AROUND_PLAYER; -1 enables lifecycle away from tracked players, which headless fixtures require. Restore the prior rule after each fixture. BlockModelGenerators.variants(Variant...) and MultiPartGenerator reference existing vanilla models without generating or overriding Minecraft assets. MultiVariant lives in net.minecraft.client.data.models. Colored block collections use accessors such as Blocks.WOOL.white(). Run datagen separately from build and gametests: processResources in a combined invocation can run before newly generated files exist.

## Frostbite combat intake (2026-10-04)

LivingDamageEvent.Post exposes final health loss and the direct damage source. EntityTickEvent.Pre permits server expiry before movement. AttributeInstance.addOrUpdateTransientModifier, removeModifier and hasModifier use Identifier; movement modifiers sync to clients. LivingEntity.getJumpPower(float) includes Jump Boost, so the freeze return hook suppresses it too. NeoForge Tags.EntityTypes.BOSSES extends the explicit WitherBoss/EnderDragon check. Enchantment.Builder.exclusiveWith accepts the enchantment holder set from BootstrapContext lookup; Enchantment.areCompatible checks either side's exclusion.

Lethal shatter follow-up (2026-10-05): `LivingEntity.kill(ServerLevel)` uses generic-kill damage at
`Float.MAX_VALUE`. `DamageSource(Holder<DamageType>, Entity)` retains the player as direct and causing entity
when reproducing that native death/loot path. `LivingDamageEvent.Post.getInflictedDamage()` is captured after
armor/magic/pre-event changes but before absorption; `getHealthDamage()` excludes absorbed damage. A frozen
target can therefore shatter on an absorbed hit without accepting zero-damage or fully blocked attacks.

## Lightning Strike intake (2026-10-04)

Level.isThundering multiplies thunder by rain, matching Channeling weather eligibility. canSeeSky uses skylight state: roof fixtures must await lighting propagation. ThreadedLevelLightEngine.runLightUpdates throws because server light updates run asynchronously. EntityTypes.LIGHTNING_BOLT.create with TRIGGERED, snapTo(Vec3), setCause(ServerPlayer), and ServerLevel.addFreshEntity retain vanilla bolt behavior.

## Cellar intake integration — 2026-10-04

Player.attack identifies its primary target through hurtOrSimulate; secondary damage sources cannot safely stand in for the attack frame. LivingEntity.die wraps dropAllDeathLoot, and LivingExperienceDropEvent is the experience adjustment point before the existing essence listener. Entity.thunderHit ignites lightning victims for eight seconds, so Frostbite's fire exclusion includes Lightning Strike.

ProjectileUtil.getHitResultOnViewVector samples getViewVector(0). LivingEntity view yaw reads yHeadRot and yHeadRotO; synchronous test aim must initialize current and previous head yaw and pitch. Native AttackRange supplies effectiveMaxRange, hitboxMargin and isInRange; Clearstrike reuses those checks.

BrushItem.onUseTick uses a ten-tick stroke interval, paired with BrushableBlockEntity's ten-tick cooldown. LootTable.getRandomItems(LootParams, long) supports a second draw with a fresh seed from the same table. ShearsItem.interactLivingEntity handles NeoForge IShearable, its captured drops and native per-sheep wear; Sheep's old direct shearing branch is disabled.

AttachmentType.Builder.serialize takes a MapCodec; Codec.BOOL.fieldOf supplies it, and copyOnDeath must follow serialization. Entity.saveWithoutId(ValueOutput) and load(ValueInput) preserve attachments; AttachmentInternals.copyEntityAttachments applies the death-copy rule. RegisterPayloadHandlersEvent.registrar(String).playToServer binds a typed CustomPacketPayload.Type, StreamCodec and handler; IPayloadContext.enqueueWork uses the server task thread. ClientPacketDistributor.sendToServer is client-only. RegisterKeyMappingsEvent and ClientTickEvent.Post register and consume the rebindable shortcut. ServerPlayer.sendSystemMessage(Component, boolean) sends overlay feedback. Entity.getGravity is public and honors no-gravity state; velocity steering retains Entity.move collision.

### Prospector mining snapshots and depth-free lines

Pinned ServerPlayerGameMode.destroyBlock copies the main-hand stack before mineBlock and passes that snapshot to Block.playerDestroy and BlockDropsEvent; mutations of event.getTool therefore do not debit the surviving held tool. Prospector reads eligibility from the snapshot and charges the surviving same-item pickaxe. RegisterRenderPipelinesEvent.registerPipeline(RenderPipeline) registers custom client pipelines. RenderPipeline.builder(RenderPipelines.LINES_SNIPPET).withDepthStencilState(Optional.empty()) produces the depth-free outline pipeline. PayloadRegistrar.playToClient(Type, StreamCodec) pairs with RegisterClientPayloadHandlersEvent.register(Type, IPayloadHandler) on the client mod bus; default handlers run on the main thread. Identifier and BlockPos expose STREAM_CODEC, and snapshots are immutable and size-bounded.

### Sifting block-drop ownership

Minecraft 26.2 gamerules live in net.minecraft.world.level.gamerules.GameRules; BLOCK_DROPS is a GameRule<Boolean> read through ServerLevel.getGameRules().get. Items.COPPER_NUGGET exists. NeoForge BlockDropsEvent.getDrops returns the mutable ItemEntity list spawned after event dispatch unless cancelled, so adding one bonus there preserves vanilla Silk Touch/Fortune results and cancellation semantics.

### Fire Aspect native ignition anchor

Enchantment.doPostAttack(ServerLevel, int, EnchantedItemInUse, EnchantmentTarget, Entity, DamageSource) dispatches native Fire Aspect's direct-source Ignite effect. A TAIL hook observes the actual burning primary after that effect. Echo/Arcing raw hurtServer calls do not dispatch this path. Vanilla Fire Aspect's native supported_items still excludes axes; AeWidenings.canPlace admits the existing altar-only axe widening. Tests must assert that application route rather than Enchantment.isSupportedItem.

### Stagger attack clocks and goal rates

MemoryAccessor<F extends K1, Value> has two generic parameters and setWithExpiry(Value,long). Brain MeleeAttack's lambda$create$3 writes ATTACK_COOLING_DOWN through that method. LivingEntity.updateUsingItem(ItemStack) advances actual bow/crossbow charge; pausing only ranged goal timers leaves draw progression unslowed. Goal.requiresUpdateEveryTick defaults false; PhantomAttackStrategyGoal and SpellcasterUseSpellGoal retain that half-rate default, while ordinary melee/ranged/bow and the tested special projectile goals update every world tick. Their slowdown must sample the goal's own clock. AbstractCubeMob lives in world.entity.monster.cubemob and deals contact damage through dealDamage(LivingEntity). Real special-mob construction and representative attack goals were verified on the dedicated game-test server.
