package net.scorchedskills.client;

import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.SkillTrees;

import java.util.Map;

/** The client's copy of the trees and of its own player's skills. Safe to load on a server. */
public final class ClientSkillData {
    private static PlayerSkills skills = new PlayerSkills();
    private static int revision;

    private ClientSkillData() {}

    public static void setTrees(Map<String, String> raw) {
        SkillTrees.CLIENT.loadRaw(raw);
        revision++;
    }

    public static void setSkills(PlayerSkills s) {
        skills = s;
        revision++;
    }

    public static PlayerSkills skills() {
        return skills;
    }

    /** Bumped on every sync so an open screen knows to rebuild. */
    public static int revision() {
        return revision;
    }
}
