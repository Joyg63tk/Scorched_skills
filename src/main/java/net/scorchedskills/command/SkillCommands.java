package net.scorchedskills.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.SkillTree;
import net.scorchedskills.skill.SkillTrees;

import java.util.Collection;
import java.util.function.Consumer;

/**
 * /scskills info [player]
 * /scskills points add &lt;players&gt; &lt;amount&gt;     (op)
 * /scskills xp add &lt;players&gt; &lt;amount&gt;         (op)
 * /scskills reset &lt;players&gt;                    (op, free, also clears class)
 * /scskills class set &lt;players&gt; &lt;class&gt;      (op)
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
                .then(Commands.literal("reset").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("players", EntityArgument.players())
                                .executes(c -> modify(c, s -> s.reset(true)))))
                .then(Commands.literal("class").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("set")
                                .then(Commands.argument("players", EntityArgument.players())
                                        .then(Commands.argument("class", ResourceLocationArgument.id())
                                                .suggests((c, b) -> SharedSuggestionProvider.suggestResource(
                                                        SkillTrees.SERVER.all().stream().map(SkillTree::id), b))
                                                .executes(SkillCommands::setClass))))));
    }

    private static int info(CommandContext<CommandSourceStack> c, ServerPlayer p) {
        PlayerSkills s = PlayerSkills.get(p);
        SkillTree cls = SkillTrees.SERVER.get(s.playerClass());
        c.getSource().sendSuccess(() -> Component.translatable("command.scorched_skills.info",
                p.getDisplayName(), cls == null ? Component.translatable("gui.scorched_skills.no_class") : Component.translatable(cls.name()),
                s.level(), s.xp(), PlayerSkills.xpToNext(s.level()), s.unspentPoints(), s.earnedPoints()), false);
        return 1;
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

    private static int setClass(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocationArgument.getId(c, "class");
        if (SkillTrees.SERVER.get(id) == null) {
            c.getSource().sendFailure(Component.translatable("command.scorched_skills.unknown_class", id.toString()));
            return 0;
        }
        return modify(c, s -> s.setPlayerClass(id));
    }
}
