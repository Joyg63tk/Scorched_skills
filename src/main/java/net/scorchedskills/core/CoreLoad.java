package net.scorchedskills.core;

import net.minecraft.core.BlockPos;
import net.scorchedskills.machine.PowerPriority;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Which machines take live Arcana from a core and how much, so that together they stay within its output. Machines
 * that were there first keep their share, so an overloaded core leaves the latest ones without power instead of
 * making all of them flicker. More important machines take it from less important ones, whenever they started. Nothing is saved: running machines claim their share again within a second.
 */
final class CoreLoad {
    /** Arcana per second, until this game time. */
    private record Claim(PowerPriority priority, float rate, long until) {}

    /** In the order in which the machines started. */
    private final Map<BlockPos, Claim> claims = new LinkedHashMap<>();

    /** Arcana per second that this machine can have, next to the others and what the core uses itself. */
    float roomFor(BlockPos machine, PowerPriority priority, float output, float ownUse, long now) {
        if (output <= 0) return Float.MAX_VALUE;
        dropOld(now);
        float before = 0f, others = 0f, held = 0f;
        boolean known = false;
        for (var e : claims.entrySet()) {
            if (e.getKey().equals(machine)) {
                known = true;
                held = e.getValue().rate;
            } else if (e.getValue().priority.compareTo(priority) <= 0) {
                // Less important machines notice themselves that there is less left for them.
                others += e.getValue().rate;
                if (!known || e.getValue().priority != priority) before += e.getValue().rate;
            }
        }
        float free = output - ownUse - others;
        // It can keep what it has unless older machines need it, but grows only into what is free.
        return Math.max(0f, known ? Math.min(output - ownUse - before, Math.max(held, free)) : free);
    }

    /** Remembers what a machine took for this many ticks. A machine that stops asking loses its share soon after. */
    void claim(BlockPos machine, PowerPriority priority, float amount, int ticks, long now) {
        if (amount > 0) claims.put(machine.immutable(), new Claim(priority, amount * 20f / ticks, now + 2L * ticks));
        else claims.remove(machine);
    }

    /** Arcana per second that machines take now. */
    float total(long now) {
        dropOld(now);
        float sum = 0f;
        for (Claim c : claims.values()) sum += c.rate;
        return sum;
    }

    private void dropOld(long now) {
        claims.values().removeIf(c -> c.until < now);
    }
}
