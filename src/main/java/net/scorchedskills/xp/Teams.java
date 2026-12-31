package net.scorchedskills.xp;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.scorchedskills.compat.ftbteams.FtbTeamsCompat;

/** Who shares XP with whom. */
final class Teams {
    private static final boolean FTB_TEAMS = ModList.get().isLoaded("ftbteams");

    private Teams() {}

    /** With FTB Teams, its parties. Otherwise the teams of /team, or everyone where players can't hurt each other. */
    static boolean together(ServerPlayer a, ServerPlayer b) {
        if (FTB_TEAMS) return FtbTeamsCompat.sameTeam(a, b);
        if (!a.server.isPvpAllowed()) return true;
        return a.getTeam() != null && a.isAlliedTo(b);
    }
}
