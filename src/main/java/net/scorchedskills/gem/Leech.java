package net.scorchedskills.gem;

import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** Healing that comes from damage dealt, so that the Bloodwell gem can tell it from other healing. */
public final class Leech {
    /** Only touched on the server thread. */
    @Nullable
    private static LivingEntity leeching;

    private Leech() {}

    public static void heal(LivingEntity healed, float amount) {
        during(healed, () -> healed.heal(amount));
    }

    public static void during(LivingEntity healed, Runnable heal) {
        LivingEntity before = leeching;
        leeching = healed;
        try {
            heal.run();
        } finally {
            leeching = before;
        }
    }

    public static boolean isLeeching(LivingEntity entity) {
        return leeching == entity;
    }
}
