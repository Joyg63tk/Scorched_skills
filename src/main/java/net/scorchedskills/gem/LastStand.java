package net.scorchedskills.gem;

import net.minecraft.world.entity.LivingEntity;

/** The limit that the Last Stand gem sets on healing. */
public final class LastStand {
    private LastStand() {}

    /** The health up to which this creature can be healed. */
    public static float healingLimit(LivingEntity entity) {
        return GemEffect.LAST_STAND.worn(entity) > 0 ? entity.getMaxHealth() / 2 : entity.getMaxHealth();
    }

    /** Whether natural regeneration could do nothing, and so must not use up food. */
    public static boolean stopsHealing(LivingEntity entity) {
        return entity.getHealth() >= entity.getMaxHealth() / 2 && GemEffect.LAST_STAND.worn(entity) > 0;
    }

    /** How much more damage this creature deals now. */
    public static float damageBonus(LivingEntity entity) {
        return entity.getHealth() <= entity.getMaxHealth() / 2 ? GemEffect.LAST_STAND.worn(entity) : 0;
    }
}
