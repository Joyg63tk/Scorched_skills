package net.scorchedskills.compat;

import net.minecraft.world.entity.Entity;

/**
 * Scorched Guns decides whether a bullet hit the head just before it deals the damage. The mixin on
 * its projectile records that here for the duration of the hit.
 */
public final class Headshots {
    private static final ThreadLocal<Entity> HEADSHOT_BY = new ThreadLocal<>();

    private Headshots() {}

    public static void begin(Entity projectile, boolean headshot) {
        HEADSHOT_BY.set(headshot ? projectile : null);
    }

    public static void end() {
        HEADSHOT_BY.remove();
    }

    /** Whether the damage now being dealt by this projectile is a headshot. */
    public static boolean isHeadshot(Entity direct) {
        return direct != null && HEADSHOT_BY.get() == direct;
    }
}
