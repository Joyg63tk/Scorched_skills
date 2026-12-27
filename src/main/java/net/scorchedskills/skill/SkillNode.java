package net.scorchedskills.skill;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A node in a skill tree. x/y are grid cells within the tree's column. A node with arrows into it
 * (requires) unlocks once any one of those nodes is at max rank. A node with no arrows unlocks once
 * treePoints are spent in the tree: 5 per row below the top unless the tree file says otherwise.
 * active is set for talents the player uses from a skill slot, and null for passive ones.
 */
public record SkillNode(
        String id,
        String name,
        String description,
        String lore,
        String icon,
        int x,
        int y,
        int maxRank,
        int cost,
        int treePoints,
        List<String> requires,
        List<SkillEffect> effects,
        @Nullable ActiveSkill active
) {
    public static final int POINTS_PER_ROW = 5;
}
