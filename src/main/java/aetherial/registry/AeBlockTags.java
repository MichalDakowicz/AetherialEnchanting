package aetherial.registry;

import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import aetherial.AetherialEnchanting;
import aetherial.structure.ComponentRole;

/**
 * The tags the structure scan will read.
 *
 * <p><b>A component is identified by tag rather than by block identity</b>, and that is the decision this class
 * exists to hold. Section 14 already forces it for the cheap tier — amethyst, candles and lanterns are vanilla
 * blocks this mod cannot own — so the scan has to be able to ask "is this a component" of a block the mod never
 * registered. Having the mod's own blocks answer the same way costs nothing and means a datapack can make
 * another mod's brazier count as one without either mod knowing the other exists.
 *
 * <p>The alternative, a {@code Map<Block, ComponentRole>} built from {@link AeBlocks#BY_ROLE}, would be a
 * little faster per block and would close the door the paragraph above opens. Free placement is scanned rarely
 * — the aggregate is cached and invalidated by block updates, never recomputed per tick (section 2) — so the
 * speed was not worth the door.
 */
public final class AeBlockTags {
    /**
     * One tag per role, keyed by the role, at {@code aetherial:components/<role>}.
     *
     * <p>Derived from the enum rather than written out, so adding a role cannot produce a tag key that no
     * provider generates and no scan ever matches.
     */
    public static final Map<ComponentRole, TagKey<Block>> COMPONENTS = java.util.Arrays
            .stream(ComponentRole.values())
            .collect(Collectors.toUnmodifiableMap(
                    Function.identity(),
                    role -> BlockTags.create(AetherialEnchanting.id("components/" + role.componentName()))));

    /**
     * What vein mining and auto-smelt are allowed to work on.
     *
     * <p><b>Ores, and not every block.</b> Without this the two powers applied to anything: a vein-mining
     * shovel took a chunk out of a gravel bank, and auto-smelt quietly turned cobble into stone and sand into
     * glass on every swing. That is a different and much larger enchantment than section 9 describes, and it
     * is the kind of scope a player never asked for and cannot turn off.
     *
     * <p>Ships as {@code #c:ores}, which NeoForge already populates and which <b>modded ores join by
     * convention</b> — so another mod's ore vein-mines without either mod knowing the other exists, the same
     * argument the component tags above are built on. A pack that wants gravel back adds it here.
     *
     * <p>One tag for both powers rather than two, because they currently want the same answer. If they ever
     * diverge — auto-smelt on sand, say — this splits into two keys and one line in the provider.
     */
    public static final TagKey<Block> ORES = BlockTags.create(AetherialEnchanting.id("ores"));

    /**
     * The lush cave's plants whose breaking can scatter essence. A tag rather than a list so a datapack can add
     * another mod's cave flora. Glow berries are not in it: they pay when <i>picked</i>, which is a state change
     * on the vine rather than a block breaking, and {@code AeCaveEssence} handles them apart.
     */
    public static final TagKey<Block> LUSH_ESSENCE = BlockTags.create(AetherialEnchanting.id("lush_essence"));

    /**
     * The crops the hoe enchantments treat as a field: a block that grows through an {@code age} property, can be
     * harvested when the age is at its top, and is planted again from the item it is a block form of.
     *
     * <p><b>A list of its own rather than {@code #minecraft:crops}.</b> Vanilla's tag also holds the melon and
     * pumpkin stems, and breaking a stem destroys the plant that the fruit is grown from; it holds the
     * torchflower and pitcher crops, which turn into a different block when they mature rather than sitting at
     * a top age. Nether wart, cocoa and sweet berries are farmed with a hoe by every player and are in no vanilla
     * crop tag at all. A datapack adds another mod's crop here, and only needs it to have an {@code age}.
     */
    public static final TagKey<Block> FARM_CROPS = BlockTags.create(AetherialEnchanting.id("farm_crops"));

    private AeBlockTags() {}

    /** The tag naming every block that fills this role. */
    public static TagKey<Block> of(ComponentRole role) {
        return COMPONENTS.get(role);
    }
}
