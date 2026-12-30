package net.scorchedskills.scope;

import net.scorchedskills.SkillsConfig;

/** What a player sees through a vision scope. */
public enum Vision {
    HIGHLIGHT, NIGHT;

    public double manaPerSecond() {
        return (this == HIGHLIGHT ? SkillsConfig.SEEKER_MANA : SkillsConfig.NIGHTWATCH_MANA).get();
    }
}
