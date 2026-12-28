package net.scorchedskills.machine;

import net.minecraft.util.Mth;

/** How far the moving parts of a machine have turned. They gather speed when it starts and coast when it stops. For clients. */
public final class Spin {
    /** At full speed, in radians per tick: one turn in about three seconds. */
    private static final float SPEED = 0.1f;
    /** How fast it reaches full speed or stops, as a share of the difference per tick. */
    private static final float EASE = 0.06f;
    /** Starts over here, where parts that turn at any multiple of 0.05 of its speed are back where they began. */
    private static final float WRAP = 40 * Mth.PI;

    private float angle, last, pace;

    public void tick(boolean on) {
        last = angle;
        pace += ((on ? 1f : 0f) - pace) * EASE;
        if (!on && pace < 0.01f) pace = 0f;
        angle += pace * SPEED;
        if (angle < WRAP) return;
        angle -= WRAP;
        last -= WRAP;
    }

    /** In radians. */
    public float angle(float partialTick) {
        return Mth.lerp(partialTick, last, angle);
    }
}
