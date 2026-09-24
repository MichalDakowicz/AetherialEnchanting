package aetherial.gametest;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.block.AltarBlockEntity;
import aetherial.enchant.AeInscription;
import aetherial.enchant.AeSealStrip;
import aetherial.enchant.AeUnbreakable;
import aetherial.extract.AeExtraction;
import aetherial.library.AeLibrary;
import aetherial.library.LibraryEntry;
import aetherial.menu.AltarMenu;
import aetherial.registry.AeBlocks;

/**
 * Still-open 27 in a running world: the seal takes Mending off and files it, or leaves it owed for a free removal.
 *
 * <p><b>These drive {@code AeInscription.complete}, not {@code perform}.</b> Reaching Unbreaking X through the
 * verdict needs seven levels of Brazier reach — forty-nine Braziers — and the verdict is covered by its own suite.
 * What is under test here is what the seal's write does to the rest of the item, which is all in the half after
 * the price.
 */
public final class SealStripTests {
    private static final BlockPos ALTAR = new BlockPos(1, 1, 1);

    private static final BlockPos SHELF = ALTAR.offset(0, 0, 2);

    private SealStripTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "seal_files_mending_when_the_shelves_have_room", SealStripTests::files);
        AeGameTest.register(event, "seal_leaves_mending_owed_when_there_is_no_room", SealStripTests::owes);
        AeGameTest.register(event, "owed_mending_files_for_free_once_there_is_room", SealStripTests::paysDebt);
        AeGameTest.register(event, "unbreaking_below_its_ceiling_keeps_mending", SealStripTests::belowCeiling);
        AeGameTest.register(event, "an_item_unbreakable_by_other_means_keeps_mending",
            SealStripTests::alreadyUnbreakable);
        AeGameTest.register(event, "mending_on_an_unsealed_item_is_not_owed", SealStripTests::notOwed);
        AeGameTest.register(event, "owed_mending_files_from_the_extraction_tab", SealStripTests::throughTheMenu);
    }

    private static void files(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = altar(helper, true);
        AeInscription.Result result = sealTen(helper, altar, tool(helper, 9));

        if (!AeUnbreakable.isSealedByAltar(result.output())) {
            helper.fail(Component.literal("Unbreaking X did not seal the fixture"));
        }
        if (result.mending() != AeSealStrip.Outcome.FILED || mendingOn(helper, result.output()) != 0) {
            helper.fail(Component.literal("the seal kept Mending with room on the shelf: " + result.mending()));
        }
        if (altar.library(level).count(mendingEntry(helper)) != 1) {
            helper.fail(Component.literal("the seal's Mending did not reach the shelf: " + altar.library(level)));
        }
        helper.succeed();
    }

    private static void owes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = altar(helper, false);
        AeInscription.Result result = sealTen(helper, altar, tool(helper, 9));

        if (result.mending() != AeSealStrip.Outcome.OWED) {
            helper.fail(Component.literal("a shelfless seal came back as " + result.mending()));
        }
        // Owed, not lost: still on the item, and nothing reached a shelf that was not there.
        if (mendingOn(helper, result.output()) != 1 || !altar.library(level).isEmpty()) {
            helper.fail(Component.literal("owed Mending was lost or filed anyway"));
        }
        helper.succeed();
    }

    private static void paysDebt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = altar(helper, false);
        ItemStack sealed = sealTen(helper, altar, tool(helper, 9)).output();

        if (AeSealStrip.fileOwed(level, altar, sealed)) {
            helper.fail(Component.literal("owed Mending filed into a room with no shelf"));
        }
        helper.setBlock(SHELF, AeBlocks.SHELF.get());
        if (!AeSealStrip.fileOwed(level, altar, sealed)) {
            helper.fail(Component.literal("owed Mending would not file once a shelf stood there"));
        }
        if (mendingOn(helper, sealed) != 0 || altar.library(level).count(mendingEntry(helper)) != 1) {
            helper.fail(Component.literal("the free removal did not move Mending to the shelf"));
        }
        // The seal itself survives paying the debt: only Mending came off.
        if (!AeUnbreakable.isSealedByAltar(sealed)) {
            helper.fail(Component.literal("filing owed Mending lifted the seal"));
        }
        helper.succeed();
    }

    private static void belowCeiling(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = altar(helper, true);
        AeInscription.Result result = AeInscription.complete(level, altar, tool(helper, 8), unbreaking(helper), 9,
            AeInscription.Source.CRAFT);

        // The user's answer: only on reaching the ceiling, not at every step. Below it the item still wears, and
        // Mending still earns its place.
        if (result.mending() != AeSealStrip.Outcome.NONE || mendingOn(helper, result.output()) != 1
                || !altar.library(level).isEmpty()) {
            helper.fail(Component.literal("Unbreaking IX took Mending: " + result.mending()));
        }
        helper.succeed();
    }

    private static void alreadyUnbreakable(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = altar(helper, true);
        ItemStack tool = tool(helper, 9);
        tool.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);

        // The seal refuses an item something else already made unbreakable, so there is no seal to take Mending
        // with it -- and taking it anyway would be the altar collecting on a loan it never made.
        AeInscription.Result result = sealTen(helper, altar, tool);
        if (result.mending() != AeSealStrip.Outcome.NONE || mendingOn(helper, result.output()) != 1) {
            helper.fail(Component.literal("an item unbreakable by other means lost its Mending"));
        }
        helper.succeed();
    }

    private static void notOwed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = altar(helper, true);
        ItemStack tool = tool(helper, 9);

        if (AeSealStrip.fileOwed(level, altar, tool) || mendingOn(helper, tool) != 1) {
            helper.fail(Component.literal("the free removal took Mending off an item that was never sealed"));
        }
        helper.succeed();
    }

    /**
     * The surface the user chose: a zero-cost option in the Extraction tab. Driven through the menu's button with
     * a player who is really in the world, because the path ends in an action-bar line and a mock player with no
     * connection cannot be sent one.
     */
    private static void throughTheMenu(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        AltarBlockEntity altar = altar(helper, true);
        ItemStack sealed = tool(helper, 9);
        sealed.enchant(unbreaking(helper), 10);
        AeUnbreakable.seal(sealed);
        altar.itemContainer().setItem(0, sealed);

        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            AltarMenu menu = (AltarMenu) altar.createMenu(7, player.getInventory(), player);
            List<AeExtraction.Candidate> rows = menu.candidates();
            int index = -1;
            for (int i = 0; i < rows.size(); i++) {
                if (rows.get(i).enchantment().is(Enchantments.MENDING)) {
                    index = i;
                }
            }
            if (index < 0) {
                helper.fail(Component.literal("the sealed tool listed no Mending row"));
            }
            menu.clickMenuButton(player, (1 << index) | AltarMenu.FILE_OWED_FLAG);

            if (mendingOn(helper, altar.item()) != 0 || altar.library(level).count(mendingEntry(helper)) != 1) {
                helper.fail(Component.literal("the Extraction tab's free option did not file owed Mending"));
            }
            if (menu.library().count(mendingEntry(helper)) != 1) {
                helper.fail(Component.literal("the open screen's library snapshot missed the filed Mending"));
            }
            helper.succeed();
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
    }

    private static AeInscription.Result sealTen(GameTestHelper helper, AltarBlockEntity altar, ItemStack target) {
        return AeInscription.complete(helper.getLevel(), altar, target, unbreaking(helper), 10,
            AeInscription.Source.CRAFT);
    }

    private static AltarBlockEntity altar(GameTestHelper helper, boolean shelf) {
        helper.setBlock(ALTAR, AeBlocks.ALTAR.get());
        if (shelf) {
            helper.setBlock(SHELF, AeBlocks.SHELF.get());
        }
        return helper.getBlockEntity(ALTAR, AltarBlockEntity.class);
    }

    /** A worn diamond pickaxe with Unbreaking at a level and Mending I. */
    private static ItemStack tool(GameTestHelper helper, int unbreakingLevel) {
        ItemStack tool = new ItemStack(Items.DIAMOND_PICKAXE);
        tool.enchant(unbreaking(helper), unbreakingLevel);
        tool.enchant(holder(helper, Enchantments.MENDING), 1);
        tool.setDamageValue(100);
        return tool;
    }

    private static int mendingOn(GameTestHelper helper, ItemStack stack) {
        return stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY)
            .getLevel(holder(helper, Enchantments.MENDING));
    }

    private static LibraryEntry mendingEntry(GameTestHelper helper) {
        return AeLibrary.entryOf(holder(helper, Enchantments.MENDING), 1);
    }

    private static Holder<Enchantment> unbreaking(GameTestHelper helper) {
        return holder(helper, Enchantments.UNBREAKING);
    }

    private static Holder<Enchantment> holder(GameTestHelper helper, ResourceKey<Enchantment> key) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
    }
}
