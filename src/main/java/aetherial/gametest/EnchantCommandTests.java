package aetherial.gametest;

import java.util.ArrayList;
import java.util.List;

import com.mojang.brigadier.ParseResults;

import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/**
 * Does {@code /enchant} reach this mod's ceilings, and stop at them?
 *
 * <p>These are worth a gametest rather than a unit test twice over. The thing under test is a
 * <b>mixin</b> — {@code EnchantCommandMixin} redirects a call inside a private static method, and a descriptor
 * that matches nothing is the failure a unit test cannot see. And the thing it changes is a <b>Brigadier
 * command</b>, which needs a dispatcher, a source, a registry access and an entity holding an item; a running
 * server is the honest way to have all four.
 *
 * <p><b>The boundary is the assertion.</b> Sharpness declares a ceiling of 7, so level 7 succeeding and level 8
 * failing pin the number exactly — neither case alone would. That is also why nothing here reads the failure
 * text: a message is a translation that may or may not be loaded on a bare server, while the item either
 * carries the enchantment or does not.
 *
 * <p><b>26.2 note:</b> there is no {@code performPrefixedCommand}. A command is parsed and then performed, and
 * {@code performCommand} returns {@code void} — so a refusal is observed through the source's own output, which
 * is why the source below records what it is sent.
 */
public final class EnchantCommandTests {
    /** Sharpness' declared ceiling, from the shipped datapack entry. The whole point of the boundary cases. */
    private static final int SHARPNESS_CEILING = 7;

    private EnchantCommandTests() {}

    /** Files every case. */
    public static void register(RegisterGameTestsEvent event) {
        AeGameTest.register(event, "enchant_command_reaches_the_declared_ceiling",
            EnchantCommandTests::reachesTheCeiling);
        AeGameTest.register(event, "enchant_command_refuses_past_the_declared_ceiling",
            EnchantCommandTests::refusesPastTheCeiling);
        AeGameTest.register(event, "enchant_command_leaves_an_undeclared_enchantment_alone",
            EnchantCommandTests::leavesVanillaAlone);
    }

    /** A {@link CommandSource} that keeps what it was told, since {@code performCommand} reports nothing. */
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

    private static void reachesTheCeiling(GameTestHelper helper) {
        Zombie holder = armed(helper);

        run(helper, holder, Enchantments.SHARPNESS, SHARPNESS_CEILING);

        int applied = level(helper, holder, Enchantments.SHARPNESS);
        if (applied != SHARPNESS_CEILING) {
            helper.fail(Component.literal("the command would not reach the ceiling: sword has Sharpness "
                + applied + " rather than " + SHARPNESS_CEILING));
        }
        helper.succeed();
    }

    private static void refusesPastTheCeiling(GameTestHelper helper) {
        Zombie holder = armed(helper);

        run(helper, holder, Enchantments.SHARPNESS, SHARPNESS_CEILING + 1);

        // Nothing at all, rather than the ceiling: the command refuses outright, it does not clamp. Together
        // with the case above this pins the ceiling at exactly 7 -- a mixin that simply removed the limit
        // would pass that one and fail this.
        int applied = level(helper, holder, Enchantments.SHARPNESS);
        if (applied != 0) {
            helper.fail(Component.literal("a level past the ceiling was applied anyway, as Sharpness " + applied));
        }
        helper.succeed();
    }

    private static void leavesVanillaAlone(GameTestHelper helper) {
        Zombie holder = armed(helper);

        // Mending has no ceiling entry in this mod, so absent-means-unextendable should leave vanilla's own
        // maximum of one in force. This is the case that says the mixin cannot make every enchantment in the
        // game unbounded, which is what makes it safe to apply to all of them rather than only to ours.
        run(helper, holder, Enchantments.MENDING, 2);

        int applied = level(helper, holder, Enchantments.MENDING);
        if (applied != 0) {
            helper.fail(Component.literal("an enchantment with no declared ceiling was pushed to " + applied));
        }
        helper.succeed();
    }

    /** A zombie holding a plain diamond sword, which is what {@code /enchant} works on. */
    private static Zombie armed(GameTestHelper helper) {
        Zombie zombie = helper.spawn(EntityTypes.ZOMBIE, new BlockPos(0, 1, 0));
        zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
        return zombie;
    }

    /**
     * Runs {@code /enchant} against one entity, by UUID.
     *
     * <p><b>By UUID rather than by selector.</b> Gametests share one world and run at once, so
     * {@code @e[type=zombie,sort=nearest]} would be a race against every other case that happens to spawn one.
     * {@code EntityArgument} accepts a UUID and searches the server, which is unambiguous by construction.
     */
    private static void run(GameTestHelper helper, LivingEntity target, ResourceKey<Enchantment> enchantment,
                            int level) {
        MinecraftServer server = helper.getLevel().getServer();
        String command = "enchant " + target.getUUID() + " " + enchantment.identifier() + " " + level;

        // Full console permissions, so the command's own gamemaster requirement is never what refuses it, and
        // a recording source because performCommand hands back nothing at 26.2.
        CommandSourceStack source = server.createCommandSourceStack()
            .withSource(new Recorder())
            .withLevel(helper.getLevel());

        ParseResults<CommandSourceStack> parsed = server.getCommands().getDispatcher().parse(command, source);
        server.getCommands().performCommand(parsed, command);
    }

    /** What level of {@code enchantment} the target's mainhand item carries, or zero. */
    private static int level(GameTestHelper helper, LivingEntity target, ResourceKey<Enchantment> enchantment) {
        Holder<Enchantment> holder =
            helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment);
        return target.getMainHandItem().getEnchantments().getLevel(holder);
    }
}
