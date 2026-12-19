package net.scorchedskills.skill;

import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Map;

/** A class and its skill tree. The innate effects apply only to players who picked this class. */
public record SkillTree(
        ResourceLocation id,
        String name,
        String description,
        String icon,
        int color,
        int order,
        List<String> classWeapons,
        List<SkillEffect> innate,
        String innateDescription,
        Map<String, SkillNode> nodes
) {
    public SkillNode node(String nodeId) {
        return nodes.get(nodeId);
    }
}
