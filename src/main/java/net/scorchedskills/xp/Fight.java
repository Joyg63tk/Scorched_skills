package net.scorchedskills.xp;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Who hurt a creature, and by how much. Not saved with the world. */
public final class Fight {
    private final Map<UUID, Double> damage = new HashMap<>();
    private long start = -1;

    void hurt(UUID player, double amount, long now) {
        if (start < 0) start = now;
        damage.merge(player, amount, Double::sum);
    }

    /** When a player first hurt it, in game time. */
    long start() {
        return start;
    }

    double damageBy(UUID player) {
        return damage.getOrDefault(player, 0.0);
    }
}
