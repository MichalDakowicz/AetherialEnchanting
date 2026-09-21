package aetherial.essence;

import java.util.Collection;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@code /essence}, shaped after vanilla's {@code /experience}.
 *
 * <p>Essence is a second experience bar, so the command that manages it should be the second experience
 * command — same verbs, same argument order, same optional {@code points}/{@code levels} tail, so that anyone
 * who can use one can use the other without reading anything. Deviating would have meant a player having to
 * learn a second grammar for a resource deliberately built to need no new learning.
 *
 * <p><b>It is also the only way to reach a bank directly</b>, which matters more than it sounds: several things
 * about essence cannot be gametested, because writing the synced attachment needs a real {@code ServerPlayer}
 * with a connection. This command is how those are checked in a live world instead.
 *
 * <p>Gamemaster level, the same as {@code /experience}: it edits another player's resources.
 */
public final class AeEssenceCommand {
    /**
     * Refusing a negative {@code set} rather than clamping it.
     *
     * <p>Vanilla does the same for {@code /experience set ... points}, and the reason is that a clamp answers a
     * different question silently: somebody typing a negative meant to <i>subtract</i>, and setting them to
     * zero is the one outcome that looks like it worked and is not what they asked for.
     */
    private static final SimpleCommandExceptionType ERROR_NEGATIVE =
        new SimpleCommandExceptionType(Component.translatable("commands.aetherial.essence.set.negative"));

    /** Which unit an amount is in. The tail argument of every verb, defaulting to points as vanilla's does. */
    private enum Unit {
        POINTS,
        LEVELS
    }

    private AeEssenceCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("essence")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("add")
                .then(Commands.argument("targets", EntityArgument.players())
                    .then(withUnits("amount", (source, targets, amount, unit) -> add(source, targets, amount, unit)))))
            .then(Commands.literal("set")
                .then(Commands.argument("targets", EntityArgument.players())
                    .then(withUnits("amount", (source, targets, amount, unit) -> set(source, targets, amount, unit)))))
            .then(Commands.literal("query")
                .then(Commands.argument("targets", EntityArgument.player())
                    .then(Commands.literal("points")
                        .executes(c -> query(c.getSource(), EntityArgument.getPlayer(c, "targets"), Unit.POINTS)))
                    .then(Commands.literal("levels")
                        .executes(c -> query(c.getSource(), EntityArgument.getPlayer(c, "targets"), Unit.LEVELS))))));
    }

    /** What a verb does, once its targets, its amount and its unit are known. */
    private interface Action {
        int run(CommandSourceStack source, Collection<ServerPlayer> targets, int amount, Unit unit)
            throws CommandSyntaxException;
    }

    /**
     * An integer argument with an optional {@code points}/{@code levels} tail.
     *
     * <p>Built once and reused by both {@code add} and {@code set}, because vanilla's own command spells the
     * same three branches out twice and the duplication is where a mismatch between the two verbs would hide.
     */
    private static com.mojang.brigadier.builder.RequiredArgumentBuilder<CommandSourceStack, Integer> withUnits(
            String name, Action action) {
        return Commands.argument(name, IntegerArgumentType.integer())
            .executes(c -> action.run(c.getSource(), EntityArgument.getPlayers(c, "targets"),
                IntegerArgumentType.getInteger(c, name), Unit.POINTS))
            .then(Commands.literal("points")
                .executes(c -> action.run(c.getSource(), EntityArgument.getPlayers(c, "targets"),
                    IntegerArgumentType.getInteger(c, name), Unit.POINTS)))
            .then(Commands.literal("levels")
                .executes(c -> action.run(c.getSource(), EntityArgument.getPlayers(c, "targets"),
                    IntegerArgumentType.getInteger(c, name), Unit.LEVELS)));
    }

    private static int add(CommandSourceStack source, Collection<ServerPlayer> targets, int amount, Unit unit) {
        for (ServerPlayer target : targets) {
            if (unit == Unit.LEVELS) {
                AeEssence.addLevels(target, amount);
            } else if (amount >= 0) {
                AeEssence.gain(target, amount);
            } else {
                // No negative gain: Essence.gain ignores one by contract, so subtracting points has to go
                // through the setter or "/essence add -10 points" would silently do nothing.
                AeEssence.setPoints(target, Math.max(0, AeEssence.balance(target) + amount));
            }
        }
        return report(source, targets, amount, unit, "add");
    }

    private static int set(CommandSourceStack source, Collection<ServerPlayer> targets, int amount, Unit unit)
            throws CommandSyntaxException {
        if (amount < 0) {
            throw ERROR_NEGATIVE.create();
        }
        for (ServerPlayer target : targets) {
            if (unit == Unit.LEVELS) {
                AeEssence.setLevel(target, amount);
            } else {
                AeEssence.setPoints(target, amount);
            }
        }
        return report(source, targets, amount, unit, "set");
    }

    private static int query(CommandSourceStack source, ServerPlayer target, Unit unit) {
        int value = unit == Unit.LEVELS ? AeEssence.level(target) : AeEssence.balance(target);
        source.sendSuccess(() -> Component.translatable(
            "commands.aetherial.essence.query." + key(unit), target.getDisplayName(), value), false);
        return value;
    }

    /**
     * Tells the source what happened, and returns the command's result.
     *
     * <p>One message for one target and a different one for several, which is vanilla's convention throughout
     * and the reason a command that hit twelve players does not print twelve lines. The result is the number of
     * targets, so a command block can branch on whether anything was affected.
     */
    private static int report(CommandSourceStack source, Collection<ServerPlayer> targets, int amount, Unit unit,
                              String verb) {
        String unitKey = key(unit);
        if (targets.size() == 1) {
            ServerPlayer only = targets.iterator().next();
            source.sendSuccess(() -> Component.translatable(
                "commands.aetherial.essence." + verb + "." + unitKey + ".success.single",
                amount, only.getDisplayName()), true);
        } else {
            source.sendSuccess(() -> Component.translatable(
                "commands.aetherial.essence." + verb + "." + unitKey + ".success.multiple",
                amount, targets.size()), true);
        }
        return targets.size();
    }

    private static String key(Unit unit) {
        return unit == Unit.LEVELS ? "levels" : "points";
    }
}
