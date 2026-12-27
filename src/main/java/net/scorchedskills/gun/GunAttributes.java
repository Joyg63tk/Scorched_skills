package net.scorchedskills.gun;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.scorchedskills.ScorchedSkills;

/** Gun stats that Scorched Guns has no player attribute for. Talents, gear and other mods can change them. */
public final class GunAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, ScorchedSkills.MODID);

    /** 1.25 = 25% more shots per second. Adds to the bonus from talents and shares its cap (see EnchantBonuses). */
    public static final DeferredHolder<Attribute, Attribute> FIRE_RATE = ATTRIBUTES.register("fire_rate",
            () -> new RangedAttribute("attribute.scorched_skills.fire_rate", 1.0, 0.0, 100.0).setSyncable(true));

    /** Multiplies the damage of bullets that hit the head, on top of Scorched Guns' own headshot bonus. */
    public static final DeferredHolder<Attribute, Attribute> HEADSHOT_DAMAGE = ATTRIBUTES.register("headshot_damage",
            () -> new RangedAttribute("attribute.scorched_skills.headshot_damage", 1.0, 0.0, 100.0).setSyncable(true));

    private GunAttributes() {}

    public static void addToPlayers(EntityAttributeModificationEvent event) {
        event.add(EntityType.PLAYER, FIRE_RATE);
        event.add(EntityType.PLAYER, HEADSHOT_DAMAGE);
    }
}
