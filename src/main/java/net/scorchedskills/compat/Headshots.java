package net.scorchedskills.compat;

import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * Scorched Guns decides whether a bullet hit the head just before it deals the damage. The mixin on
 * its projectile records that here for the duration of the hit.
 */
public final class Headshots {
    private static final ThreadLocal<Entity> HEADSHOT_BY = new ThreadLocal<>();
    private static final ThreadLocal<Entity> CURRENT = new ThreadLocal<>();

    private Headshots() {}

    public static void begin(Entity projectile, boolean headshot) {
        HEADSHOT_BY.set(headshot ? projectile : null);
        CURRENT.set(projectile);
    }

    public static void end() {
        HEADSHOT_BY.remove();
        CURRENT.remove();
    }

    /** The projectile that is hitting something right now, or null. */
    @Nullable
    public static Entity currentShot() {
        return CURRENT.get();
    }

    /** Whether the damage now being dealt by this projectile is a headshot. */
    public static boolean isHeadshot(Entity direct) {
        return direct != null && HEADSHOT_BY.get() == direct;
    }
}
