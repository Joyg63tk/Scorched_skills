package net.scorchedskills.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.scorchedskills.arcana.PlayerArcana;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.PlayerSkills;

import java.util.Collection;
import java.util.function.Consumer;

/**
 * /scskills info [player]
 * /scskills points add &lt;players&gt; &lt;amount&gt;     (op)
 * /scskills xp add &lt;players&gt; &lt;amount&gt;         (op)
 * /scskills arcana set &lt;players&gt; &lt;amount&gt;     (op)
 * /scskills reset &lt;players&gt;                    (op, free)
 */
public final class SkillCommands {
    private SkillCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("scskills")
                .then(Commands.literal("info")
                        .executes(c -> info(c, c.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .requires(s -> s.hasPermission(2))
                                .executes(c -> info(c, EntityArgument.getPlayer(c, "player")))))
                .then(Commands.literal("points").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("add")
                                .then(Commands.argument("players", EntityArgument.players())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer())
                                                .executes(c -> modify(c, s -> s.addPoints(IntegerArgumentType.getInteger(c, "amount"))))))))
                .then(Commands.literal("xp").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("add")
                                .then(Commands.argument("players", EntityArgument.players())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                                .executes(c -> modify(c, s -> s.addXp(IntegerArgumentType.getInteger(c, "amount"))))))))
                .then(Commands.literal("arcana").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("set")
                                .then(Commands.argument("players", EntityArgument.players())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                                .executes(SkillCommands::setArcana)))))
                .then(Commands.literal("reset").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(c -> modify(c, s -> s.reset())))));
    }

    private static int info(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        PlayerSkills s = PlayerSkills.get(p);
        c.getSource().sendSuccess(() -> Component.translatable("command.scorched_skills.info",
                p.getDisplayName(), s.level(), s.xp(), PlayerSkills.xpToNext(s.level()), s.unspentPoints(), s.earnedPoints()), false);
        return 1;
    }

    private static int setArcana(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(c, "players");
        for (ServerPlayer p : players) {
            PlayerArcana.get(p).set(Math.min(IntegerArgumentType.getInteger(c, "amount"), PlayerArcana.max(p)));
            ModNetwork.syncArcana(p);
        }
        c.getSource().sendSuccess(() -> Component.translatable("command.scorched_skills.updated", players.size()), true);
        return players.size();
    }

    private static int modify(CommandContext<CommandSourceStack> c, Consumer<PlayerSkills> action) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(c, "players");
        for (ServerPlayer p : players) {
            PlayerSkills s = PlayerSkills.get(p);
            s.ensureInitialized();
            action.accept(s);
            PlayerEvents.refreshAttributes(p);
            ModNetwork.syncSkills(p);
        }
        c.getSource().sendSuccess(() -> Component.translatable("command.scorched_skills.updated", players.size()), true);
        return players.size();
    }
}
