package net.scorchedskills.gametest;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.ftb.mods.ftbteams.data.PartyTeam;
import dev.ftb.mods.ftbteams.data.TeamManagerImpl;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/** Only loaded with FTB Teams. */
final class FtbTeamsParty {
    private FtbTeamsParty() {}

    /** Tells FTB Teams about a player who did not really log in. */
    static void login(ServerPlayer player) {
        TeamManagerImpl.INSTANCE.playerLoggedIn(player, player.getUUID(), player.getScoreboardName());
    }

    /** A new party of these players, the first of whom owns it. */
    static void of(ServerPlayer owner, ServerPlayer member) {
        try {
            PartyTeam party = TeamManagerImpl.INSTANCE.createParty(owner, "xp");
            party.invite(owner, List.of(member.getGameProfile()));
            party.join(member);
        } catch (CommandSyntaxException e) {
            throw new IllegalStateException(e);
        }
    }
}
