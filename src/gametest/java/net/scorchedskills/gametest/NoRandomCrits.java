package net.scorchedskills.gametest;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.scorchedskills.ScorchedSkills;

/** With Apothic Attributes, players and mobs crit at random, which changes the damage that the tests measure. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class NoRandomCrits {
    private NoRandomCrits() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAttributes(EntityAttributeModificationEvent event) {
        BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.fromNamespaceAndPath("apothic_attributes", "crit_chance"))
                .ifPresent(crit -> event.getTypes().forEach(type -> {
                    if (type == EntityType.PLAYER || event.has(type, crit)) event.add(type, crit, 0);
                }));
    }
}
