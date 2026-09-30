package aetherial.enchant;

import java.util.Collections;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;

import aetherial.registry.AeBlockTags;

/**
 * What the hoe enchantments mean by a crop, a grown crop, and a planted one.
 *
 * <p>Shared by Replanter and Harvester so that "mature" has one definition: if the two disagreed, Harvester would
 * take a crop Replanter then declined to replant, and the field would thin out a plot at a time.
 *
 * <p><b>Maturity is the top of the {@code age} property, whatever the crop calls its range.</b> Wheat and
 * carrots run to 7, beetroots to 3, cocoa to 2, nether wart and sweet berries to 3, and a modded crop to whatever
 * it likes. Reading the range off the property rather than off a table means none of them is listed here, and a
 * crop only has to be in {@link AeBlockTags#FARM_CROPS} and have an {@code age} to be farmed. Vanilla's own
 * {@code CropBlock#isMaxAge} would be the obvious call and covers only the subclasses of {@code CropBlock},
 * which leaves out three of the seven.
 *
 * <p><b>A block in the tag without an {@code age} is not a crop.</b> A datapack that lists something else by
 * mistake gets no effect rather than an exception on the first swing.
 */
public final class FarmCrops {
    private FarmCrops() {}

    /** The state's {@code age} property, or null when it has none. */
    private static IntegerProperty ageOf(BlockState state) {
        for (Property<?> property : state.getProperties()) {
            if (property.getName().equals("age") && property instanceof IntegerProperty age) {
                return age;
            }
        }
        return null;
    }

    /** Whether this is a block the hoe enchantments treat as a crop at all, grown or not. */
    public static boolean isCrop(BlockState state) {
        return state.is(AeBlockTags.FARM_CROPS) && ageOf(state) != null;
    }

    /** Whether this is a crop at the top of its age, which is when it is worth harvesting. */
    public static boolean isMature(BlockState state) {
        if (!state.is(AeBlockTags.FARM_CROPS)) {
            return false;
        }
        IntegerProperty age = ageOf(state);
        return age != null && state.getValue(age) == Collections.max(age.getPossibleValues());
    }

    /**
     * The same crop at the bottom of its age.
     *
     * <p>Every other property is kept, and that is why this sets one value on the state that was broken instead of
     * asking the block for its default: cocoa is attached to a jungle log on one side, and a default state
     * would put it on the wrong face, where it can no longer survive and pops straight off.
     */
    public static BlockState seedling(BlockState state) {
        IntegerProperty age = ageOf(state);
        return age == null ? state : state.setValue(age, Collections.min(age.getPossibleValues()));
    }
}
