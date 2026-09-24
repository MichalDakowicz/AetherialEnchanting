package aetherial.gametest;

import java.util.ArrayList;
import java.util.List;

import com.mojang.brigadier.ParseResults;

import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import aetherial.enchant.AeEnchantments;
import aetherial.enchant.AeUnbreakable;
import aetherial.integrity.AeIntegrity;
import aetherial.integrity.AeIntegrityGrant;

/** The registered command, its held-item target, and the mod components that removal has to reconcile. */
public final class UnenchantCommandTests {
    private UnenchantCommandTests() {}

    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "unenchant_command_removes_only_the_named_enchantment",
            UnenchantCommandTests::removesOnlyNamed);
        AeGameTest.register(event, "unenchant_command_removes_stored_book_enchantment",
            UnenchantCommandTests::removesFromBook);
        AeGameTest.register(event, "unenchant_command_clears_unbreaking_seal",
            UnenchantCommandTests::clearsSeal);
        AeGameTest.register(event, "unenchant_command_clears_unused_integrity",
            UnenchantCommandTests::clearsIntegrity);
    }

    private static void removesOnlyNamed(GameTestHelper helper) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(holder(helper, Enchantments.SHARPNESS), 3);
        sword.enchant(holder(helper, Enchantments.UNBREAKING), 2);
        ServerPlayer player = holding(helper, sword);

        run(helper, player, Enchantments.SHARPNESS);

        if (level(helper, sword, Enchantments.SHARPNESS) != 0
                || level(helper, sword, Enchantments.UNBREAKING) != 2) {
            helper.fail(Component.literal("/unenchant changed more than the named enchantment"));
        }
        helper.succeed();
    }

    private static void removesFromBook(GameTestHelper helper) {
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        book.enchant(holder(helper, Enchantments.SHARPNESS), 3);
        ServerPlayer player = holding(helper, book);

        run(helper, player, Enchantments.SHARPNESS);

        if (!EnchantmentHelper.getEnchantmentsForCrafting(book).isEmpty()) {
            helper.fail(Component.literal("/unenchant left a stored enchantment on the book"));
        }
        helper.succeed();
    }

    private static void clearsSeal(GameTestHelper helper) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.setDamageValue(17);
        sword.enchant(holder(helper, Enchantments.UNBREAKING), 10);
        if (!AeUnbreakable.seal(sword)) {
            helper.fail(Component.literal("fixture could not seal the sword"));
        }
        ServerPlayer player = holding(helper, sword);

        run(helper, player, Enchantments.UNBREAKING);

        if (AeUnbreakable.isSealedByAltar(sword) || !sword.isDamageableItem()
                || sword.getDamageValue() != 17) {
            helper.fail(Component.literal("/unenchant left the Unbreaking seal or lost the saved wear"));
        }
        helper.succeed();
    }

    private static void clearsIntegrity(GameTestHelper helper) {
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(holder(helper, AeEnchantments.SIPHON), 1);
        AeIntegrityGrant.ensureFor(helper.getLevel().registryAccess(), sword);
        if (!AeIntegrity.hasPool(sword)) {
            helper.fail(Component.literal("fixture could not grant integrity"));
        }
        ServerPlayer player = holding(helper, sword);

        run(helper, player, AeEnchantments.SIPHON);

        if (AeIntegrity.hasPool(sword)) {
            helper.fail(Component.literal("/unenchant left an inert integrity pool"));
        }
        helper.succeed();
    }

    private static ServerPlayer holding(GameTestHelper helper, ItemStack stack) {
        ServerPlayer player = (ServerPlayer) helper.makeMockServerPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(0, stack);
        return player;
    }

    private static void run(GameTestHelper helper, ServerPlayer player, ResourceKey<Enchantment> enchantment) {
        MinecraftServer server = helper.getLevel().getServer();
        String command = "unenchant " + enchantment.identifier();
        CommandSourceStack source = server.createCommandSourceStack()
            .withSource(new Recorder())
            .withLevel(helper.getLevel())
            .withEntity(player);
        ParseResults<CommandSourceStack> parsed = server.getCommands().getDispatcher().parse(command, source);
        server.getCommands().performCommand(parsed, command);
    }

    private static int level(GameTestHelper helper, ItemStack stack, ResourceKey<Enchantment> enchantment) {
        return EnchantmentHelper.getEnchantmentsForCrafting(stack).getLevel(holder(helper, enchantment));
    }

    private static Holder<Enchantment> holder(GameTestHelper helper, ResourceKey<Enchantment> enchantment) {
        return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment);
    }

    /** A mock player has no network connection, so command feedback goes here. */
    private static final class Recorder implements CommandSource {
        private final List<Component> messages = new ArrayList<>();

        @Override
        public void sendSystemMessage(Component message) {
            this.messages.add(message);
        }

        @Override
        public boolean acceptsSuccess() {
            return true;
        }

        @Override
        public boolean acceptsFailure() {
            return true;
        }

        @Override
        public boolean shouldInformAdmins() {
            return false;
        }
    }
}
