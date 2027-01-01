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
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.PlayerSkills;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.scorchedskills.worldtier.MobTrait;
import net.scorchedskills.worldtier.MobTraits;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import java.util.function.Consumer;

/**
 * /scskills info [player]
 * /scskills points add &lt;players&gt; &lt;amount&gt;     (op)
 * /scskills xp add &lt;players&gt; &lt;amount&gt;         (op)
 * /scskills mana set &lt;players&gt; &lt;amount&gt;     (op)
 * /scskills traits &lt;mobs&gt; &lt;trait ...|none&gt; (op)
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
                .then(Commands.literal("mana").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("set")
                                .then(Commands.argument("players", EntityArgument.players())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(0))
                                                .executes(SkillCommands::setMana)))))
                .then(Commands.literal("traits").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("mobs", EntityArgument.entities())
                                .then(Commands.argument("traits", StringArgumentType.greedyString())
                                        .suggests(SkillCommands::suggestTraits)
                                        .executes(SkillCommands::setTraits))))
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

    private static int setMana(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        Collection<ServerPlayer> players = EntityArgument.getPlayers(c, "players");
        for (ServerPlayer p : players) {
            Mana.set(p, IntegerArgumentType.getInteger(c, "amount"));
        }
        c.getSource().sendSuccess(() -> Component.translatable("command.scorched_skills.updated", players.size()), true);
        return players.size();
    }

    /** Names are separated by spaces, so this suggests the next one. */
    private static CompletableFuture<Suggestions> suggestTraits(CommandContext<CommandSourceStack> c, SuggestionsBuilder builder) {
        String typed = builder.getRemaining();
        List<String> used = List.of(typed.split(" "));
        List<String> names = new ArrayList<>(Stream.of(MobTrait.values()).map(MobTrait::getSerializedName).filter(n -> !used.contains(n)).toList());
        int start = typed.lastIndexOf(' ') + 1;
        if (start == 0) names.add("none");
        return SharedSuggestionProvider.suggest(names, builder.createOffset(builder.getStart() + start));
    }

    private static int setTraits(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        List<MobTrait> traits = new ArrayList<>();
        String typed = StringArgumentType.getString(c, "traits").trim();
        if (!typed.equals("none")) {
            for (String name : typed.split("\\s+")) {
                MobTrait trait = Stream.of(MobTrait.values()).filter(t -> t.getSerializedName().equals(name)).findFirst().orElse(null);
                if (trait == null) {
                    c.getSource().sendFailure(Component.translatable("command.scorched_skills.unknown_trait", name));
                    return 0;
                }
                traits.add(trait);
            }
        }
        int mobs = 0;
        for (Entity entity : EntityArgument.getEntities(c, "mobs")) {
            if (!(entity instanceof Mob mob)) continue;
            MobTraits.set(mob, traits);
            mobs++;
        }
        int changed = mobs;
        c.getSource().sendSuccess(() -> Component.translatable("command.scorched_skills.traits", changed), true);
        return mobs;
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
