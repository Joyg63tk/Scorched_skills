package net.scorchedskills.client;

import net.scorchedskills.arcana.SkillSlots;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/** The client's copy of its own player's skill slots. Safe to load on a server. */
public final class ClientSkillSlots {
    private static final List<String> NO_SLOTS = Collections.nCopies(SkillSlots.SLOTS, "");

    private static List<String> slots = NO_SLOTS;
    private static Map<String, Long> readyAt = Map.of();

    private ClientSkillSlots() {}

    public static void set(List<String> newSlots, Map<String, Long> newReadyAt) {
        slots = newSlots.size() == SkillSlots.SLOTS ? newSlots : NO_SLOTS;
        readyAt = newReadyAt;
    }

    public static void clear() {
        set(NO_SLOTS, Map.of());
    }

    /** Talent keys by slot, "" where a slot is empty. */
    public static List<String> slots() {
        return slots;
    }

    /** Ticks until a talent can be used again. */
    public static int cooldownLeft(String key, long gameTime) {
        return (int) Math.max(0, readyAt.getOrDefault(key, 0L) - gameTime);
    }
}
