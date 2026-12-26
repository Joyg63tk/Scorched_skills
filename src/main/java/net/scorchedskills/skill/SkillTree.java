package net.scorchedskills.skill;

import net.minecraft.resources.ResourceLocation;

import java.util.Map;

/** A specialization: one column of the skill screen. Lower orders are further left. */
public record SkillTree(
        ResourceLocation id,
        String name,
        String description,
        String lore,
        String icon,
        int color,
        int order,
        Map<String, SkillNode> nodes
) {
    public SkillNode node(String nodeId) {
        return nodes.get(nodeId);
    }
}
