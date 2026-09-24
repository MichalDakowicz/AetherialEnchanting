package aetherial.registry;

import java.util.Map;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;
import aetherial.AetherialEnchanting;
import aetherial.block.AltarBlock;
import aetherial.block.BookStorageBlock;
import aetherial.block.PedestalBlock;
import aetherial.block.ShelfBlock;
import aetherial.block.RitualStorageBlock;
import aetherial.structure.ComponentRole;

/**
 * Block registry — the altar, section 14's five operation components and the optional reagent store.
 *
 * <p><b>Three of the five components are plain {@code Block}s and stay that way.</b> Nothing scans them and they
 * scan nothing — such a component's whole job is to exist somewhere and be found by the altar's survey — so
 * giving them classes of their own would be empty subclasses and a migration when they turn out to want
 * different bases.
 *
 * <p>The altar caches its room survey, shelves store the library, pedestals hold reagent stacks and storage
 * keeps stock and visible flights. Those blocks preserve state; the others only need to be counted by the room scan.
 *
 * <p><b>The component blocks are found by tag, not by identity.</b> Each role's block is put into a tag named
 * for the role (see {@code AeBlockTags}), and the scan will read tags. It costs nothing here and buys the thing
 * section 14 already asks for in the cheap tier: a datapack can make another block count as a Brazier without
 * this mod knowing it exists.
 *
 * <p><b>The textures are placeholders and the models are {@code cube_all}.</b> One hue and one shape each, so
 * the roster can be told apart in a dev client while the structure scan is being tested — see
 * {@code assets/aetherial/textures/block/README.md}, which says what each shape means and that none of it is a
 * decision. <b>The shapes these blocks actually want are not full cubes</b>, and that is a design decision that
 * has not been made.
 */
public final class AeBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(AetherialEnchanting.MOD_ID);

    /**
     * The only block the player opens. Everything is measured from it, and it holds the worked item.
     *
     * <p>Tougher than the components and immune to nothing: it is the centre of a room a player has invested
     * in, but making it unbreakable would mean a misplaced altar is permanent.
     */
    public static final DeferredBlock<AltarBlock> ALTAR = registerWithItem(
            "aetherial_altar",
            AltarBlock::new,
            properties -> properties
                    .mapColor(MapColor.COLOR_PURPLE)
                    .strength(4.0F, 1200.0F)
                    .sound(SoundType.DEEPSLATE_BRICKS)
                    .requiresCorrectToolForDrops());

    /** Extraction. Section 14 — the item's glyphs unravel and stream away to the altar. */
    public static final DeferredBlock<Block> UNBINDING_STONE = component(
            ComponentRole.UNBINDING_STONE,
            properties -> properties
                    .mapColor(MapColor.DEEPSLATE)
                    .strength(3.0F)
                    .sound(SoundType.DEEPSLATE));

    /** Application. Holds a visible stack of ingredients for an inscription. */
    public static final DeferredBlock<Block> PEDESTAL = componentWith(
            ComponentRole.PEDESTAL,
            PedestalBlock::new,
            properties -> properties
                    .mapColor(MapColor.QUARTZ)
                    .strength(3.0F)
                    .sound(SoundType.CALCITE));

    /**
     * The library. The one component on the capacity curve rather than the power one, and <b>the block the
     * books are actually in</b> — see {@link aetherial.block.ShelfBlockEntity}.
     */
    public static final DeferredBlock<Block> SHELF = componentWith(
            ComponentRole.SHELF,
            ShelfBlock::new,
            properties -> properties
                    .mapColor(MapColor.WOOD)
                    .strength(1.5F)
                    .sound(SoundType.WOOD)
                    // No requiresCorrectToolForDrops, matching vanilla's own bookshelf: this is the block a
                    // player places a wall of, and demanding a tool for each one is friction with no gameplay
                    // behind it.
                    .ignitedByLava());

    /** Supplies the four inscription reagents to nearby pedestals when requested at the altar. */
    public static final DeferredBlock<RitualStorageBlock> RITUAL_STORAGE = registerWithItem(
            "ritual_storage", RitualStorageBlock::new,
            properties -> properties.mapColor(MapColor.COLOR_PURPLE).strength(2.5F)
                .sound(SoundType.AMETHYST).requiresCorrectToolForDrops());

    /** Over-cap depth and integrity refill. The room's power reads from the doorway by counting these. */
    public static final DeferredBlock<Block> BRAZIER = component(
            ComponentRole.BRAZIER,
            properties -> properties
                    .mapColor(MapColor.METAL)
                    .strength(3.5F)
                    .sound(SoundType.COPPER)
                    // Lit because it is a fire, and it is the block that tells a player from across the room
                    // how deep they can push. The level is vanilla's own torch value rather than a full block's
                    // -- a hall of these should glow, not read as daylight.
                    .lightLevel(state -> 14));

    /** Curse purging. Count cuts the chance of locking a curse on permanently. */
    public static final DeferredBlock<Block> WARDING_OBELISK = component(
            ComponentRole.WARDING_OBELISK,
            properties -> properties
                    .mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(3.5F)
                    .sound(SoundType.AMETHYST));

    /** Blank-book supply for extraction. It is auxiliary storage, not another power contribution. */
    public static final DeferredBlock<BookStorageBlock> BOOK_STORAGE = registerWithItem(
            "book_storage",
            BookStorageBlock::new,
            properties -> properties
                    .mapColor(MapColor.WOOD)
                    .strength(2.0F)
                    .sound(SoundType.WOOD)
                    .ignitedByLava());

    /**
     * Every component block, by the role it fills. <b>{@link ComponentRole#AMBIENCE} is absent</b> — the cheap
     * tier is a tag of vanilla's own blocks and this mod registers nothing for it.
     *
     * <p>Checked against the enum rather than merely written out, so a role added without a block is caught at
     * class-load rather than silently contributing nothing to every room in every world. The check is the
     * reason {@link ComponentRole#hasOwnBlock} exists: without it, "not built yet" and "never has a block" look
     * identical here.
     */
    public static final Map<ComponentRole, DeferredBlock<Block>> BY_ROLE = byRole();

    private AeBlocks() {}

    private static Map<ComponentRole, DeferredBlock<Block>> byRole() {
        Map<ComponentRole, DeferredBlock<Block>> blocks = Map.of(
                ComponentRole.UNBINDING_STONE, UNBINDING_STONE,
                ComponentRole.PEDESTAL, PEDESTAL,
                ComponentRole.SHELF, SHELF,
                ComponentRole.BRAZIER, BRAZIER,
                ComponentRole.WARDING_OBELISK, WARDING_OBELISK);

        for (ComponentRole role : ComponentRole.values()) {
            if (role.hasOwnBlock() != blocks.containsKey(role)) {
                throw new IllegalStateException(
                        "ComponentRole." + role + " says hasOwnBlock=" + role.hasOwnBlock()
                                + " but AeBlocks " + (blocks.containsKey(role) ? "has" : "has no")
                                + " block for it");
            }
        }
        return blocks;
    }

    /** A component block, named by its role so the block, its tag and the enum constant cannot drift apart. */
    private static DeferredBlock<Block> component(ComponentRole role,
                                                  UnaryOperator<BlockBehaviour.Properties> properties) {
        return componentWith(role, Block::new, properties);
    }

    /**
     * A component block with a class of its own. Shelves hold books and pedestals hold offerings.
     *
     * <p>Typed as {@code DeferredBlock<Block>} rather than to the subclass on purpose: {@link #BY_ROLE} is one
     * map over all five roles, and widening it to carry each block's own type would spread a wildcard through
     * every datagen provider that walks it for the sake of a cast nothing performs. The block entity is reached
     * from the {@code BlockEntityType} rather than from here, so the precise type buys nothing.
     */
    private static DeferredBlock<Block> componentWith(ComponentRole role,
                                                      Function<BlockBehaviour.Properties, Block> factory,
                                                      UnaryOperator<BlockBehaviour.Properties> properties) {
        return registerWithItem(role.componentName(), factory, properties);
    }

    /** Registers a block together with its {@code BlockItem}, so the two cannot drift apart in name. */
    private static <B extends Block> DeferredBlock<B> registerWithItem(
            String name,
            Function<BlockBehaviour.Properties, ? extends B> factory,
            UnaryOperator<BlockBehaviour.Properties> properties) {
        DeferredBlock<B> block = BLOCKS.registerBlock(name, factory, properties);
        AeItems.ITEMS.registerSimpleBlockItem(name, block);
        return block;
    }
}
