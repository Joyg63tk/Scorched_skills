package net.scorchedskills.arcana;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.scorchedskills.ScorchedSkills;

/** Arcana limits as player attributes, so talents, gear and other mods can change them like any other attribute. */
public final class ArcanaAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, ScorchedSkills.MODID);

    /** Synced, so the bar on screen knows how full it is. */
    public static final DeferredHolder<Attribute, Attribute> MAX_ARCANA = ATTRIBUTES.register("max_arcana",
            () -> new RangedAttribute("attribute.scorched_skills.max_arcana", 100.0, 0.0, 100_000.0).setSyncable(true));

    /** Arcana regained per second. */
    public static final DeferredHolder<Attribute, Attribute> ARCANA_REGEN = ATTRIBUTES.register("arcana_regen",
            () -> new RangedAttribute("attribute.scorched_skills.arcana_regen", 1.0, 0.0, 10_000.0).setSyncable(true));

    private ArcanaAttributes() {}

    public static void addToPlayers(EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, MAX_ARCANA);
        event.add(EntityType.PLAYER, ARCANA_REGEN);
    }
}
