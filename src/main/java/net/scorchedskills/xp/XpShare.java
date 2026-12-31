package net.scorchedskills.xp;

/** How the XP of a kill is divided among the killer and the teammates who are there. */
public enum XpShare {
    /** Only the killer gets XP. */
    OFF,
    /** Everyone gets all of it. */
    FULL,
    /** Everyone gets an equal part, of a total that grows with the group. */
    SPLIT,
    /** Everyone gets the part of the damage they dealt, and healers as much as those they healed. */
    CONTRIBUTION
}
