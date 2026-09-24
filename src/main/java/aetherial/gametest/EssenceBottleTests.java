package aetherial.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import aetherial.essence.EssenceOrb;
import aetherial.essence.ThrownEssenceBottle;
import aetherial.registry.AeItems;

/** The bottle must break into essence motes, never vanilla experience. */
public final class EssenceBottleTests {
    private EssenceBottleTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "essence_bottle_scatters_essence", EssenceBottleTests::scattersEssence);
        AeGameTest.register(event, "essence_bottle_in_enchanted_book_chests", EssenceBottleTests::chestLoot);
    }

    private static void scattersEssence(GameTestHelper helper) {
        helper.setBlock(new BlockPos(0, 0, 0), Blocks.STONE);
        Vec3 above = Vec3.atCenterOf(helper.absolutePos(new BlockPos(0, 2, 0)));
        ThrownEssenceBottle bottle = new ThrownEssenceBottle(helper.getLevel(), above.x, above.y,
            above.z, new ItemStack(AeItems.ESSENCE_BOTTLE.get()));
        helper.getLevel().addFreshEntity(bottle);

        helper.runAfterDelay(30, () -> {
            AABB around = AABB.ofSize(above, 6, 6, 6);
            int essence = helper.getLevel().getEntitiesOfClass(EssenceOrb.class, around).stream()
                .mapToInt(EssenceOrb::value).sum();
            int experience = helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, around).stream()
                .mapToInt(ExperienceOrb::getValue).sum();
            if (bottle.isAlive() || essence < 3 || essence > 11 || experience != 0) {
                helper.fail(Component.literal("the bottle did not break into 3-11 essence points only: "
                    + essence + " essence, " + experience + " experience"));
            }
            helper.succeed();
        });
    }

    /** The data modifier must reach eligible chests while leaving unrelated village loot alone. */
    private static void chestLoot(GameTestHelper helper) {
        LootParams params = new LootParams.Builder(helper.getLevel())
            .withParameter(LootContextParams.ORIGIN,
                Vec3.atCenterOf(helper.absolutePos(new BlockPos(0, 1, 0))))
            .create(LootContextParamSets.CHEST);
        int found = bottlesIn(helper, params, "chests/stronghold_library");
        int unrelated = bottlesIn(helper, params, "chests/village/village_fisher");
        if (found == 0 || unrelated != 0) {
            helper.fail(Component.literal("essence bottles in 100 seeded chests: library=" + found
                + ", village fisher=" + unrelated));
        }
        helper.succeed();
    }

    private static int bottlesIn(GameTestHelper helper, LootParams params, String path) {
        ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE,
            Identifier.withDefaultNamespace(path));
        LootTable table = helper.getLevel().getServer().reloadableRegistries().getLootTable(key);
        int count = 0;
        for (int seed = 1; seed <= 100; seed++) {
            count += table.getRandomItems(params, RandomSource.create(seed)).stream()
                .filter(stack -> stack.is(AeItems.ESSENCE_BOTTLE.get()))
                .mapToInt(ItemStack::getCount).sum();
        }
        return count;
    }
}
