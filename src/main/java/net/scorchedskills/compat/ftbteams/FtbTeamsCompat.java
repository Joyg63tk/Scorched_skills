package net.scorchedskills.compat.ftbteams;

import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import net.minecraft.server.level.ServerPlayer;

/** Only loaded with FTB Teams. */
public final class FtbTeamsCompat {
    private FtbTeamsCompat() {}

    /** Whether both are members of one party. Allies of the party are not. */
    public static boolean sameTeam(ServerPlayer a, ServerPlayer b) {
        FTBTeamsAPI.API api = FTBTeamsAPI.api();
        return api.isManagerLoaded() && api.getManager().arePlayersInSameTeam(a.getUUID(), b.getUUID());
    }
}
