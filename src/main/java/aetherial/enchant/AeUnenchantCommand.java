package aetherial.enchant;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import aetherial.integrity.AeIntegrityGrant;

/**
 * An admin edit to the held item, not an altar extraction: no book is minted and no currency is spent.
 *
 * <p>The command writes the same component the item uses for crafting, so an enchanted book loses a stored
 * enchantment and equipment loses an applied one. Removing the last entry removes the component entirely;
 * an empty component can leave an item looking enchanted when there is nothing on it.
 */
public final class AeUnenchantCommand {
    private static final SimpleCommandExceptionType ERROR_NO_ITEM =
        new SimpleCommandExceptionType(Component.translatable("commands.aetherial.unenchant.no_item"));
    private static final SimpleCommandExceptionType ERROR_NOT_PRESENT =
        new SimpleCommandExceptionType(Component.translatable("commands.aetherial.unenchant.not_present"));
    private static final SimpleCommandExceptionType ERROR_MANTLE_BONDED =
        new SimpleCommandExceptionType(Component.translatable("commands.aetherial.unenchant.mantle_bonded"));

    private AeUnenchantCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
        dispatcher.register(Commands.literal("unenchant")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.argument("enchantment", ResourceArgument.resource(context, Registries.ENCHANTMENT))
                .executes(c -> remove(c.getSource(), ResourceArgument.getEnchantment(c, "enchantment")))));
    }

    private static int remove(CommandSourceStack source, Holder<Enchantment> enchantment)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ItemStack stack = player.getMainHandItem();
        if (stack.isEmpty()) {
            throw ERROR_NO_ITEM.create();
        }

        DataComponentType<ItemEnchantments> component = EnchantmentHelper.getComponentType(stack);
        ItemEnchantments carried = stack.getOrDefault(component, ItemEnchantments.EMPTY);
        int oldLevel = carried.getLevel(enchantment);
        if (oldLevel <= 0) {
            throw ERROR_NOT_PRESENT.create();
        }
        if (enchantment.is(AeEnchantments.PHANTOM_MANTLE)
                && stack.has(aetherial.registry.AeDataComponents.PHANTOM_GLIDER_WEAR)) {
            throw ERROR_MANTLE_BONDED.create();
        }

        ItemEnchantments.Mutable remaining = new ItemEnchantments.Mutable(carried);
        remaining.removeIf(enchantment::equals);
        ItemEnchantments left = remaining.toImmutable();
        if (left.isEmpty()) {
            stack.remove(component);
        } else {
            stack.set(component, left);
        }

        // The seal belongs to Unbreaking at its ceiling, not to the item independently. Removing that
        // enchantment must return the borrowed unbreakability and the wear it hid. The marker inside unseal
        // prevents this command from stripping another mod's or an admin's unbreakable component.
        if (enchantment.is(Enchantments.UNBREAKING)) {
            AeUnbreakable.unseal(stack);
        }
        AeIntegrityGrant.ensureFor(source.registryAccess(), stack);

        source.sendSuccess(() -> Component.translatable("commands.aetherial.unenchant.success",
            Enchantment.getFullname(enchantment, oldLevel), stack.getHoverName()), true);
        return 1;
    }
}
