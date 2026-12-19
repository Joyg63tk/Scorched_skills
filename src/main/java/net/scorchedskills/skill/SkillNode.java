package net.scorchedskills.skill;

import java.util.List;

/**
 * A node in a skill tree. x/y are grid cells within the tree's column; requires lists node ids in the
 * same tree that need at least one rank; treePoints is how many points must already be spent in
 * this tree before the node unlocks.
 */
public record SkillNode(
        String id,
        String name,
        String description,
        String icon,
        int x,
        int y,
        int maxRank,
        int cost,
        int treePoints,
        List<String> requires,
        List<SkillEffect> effects
) {
}
