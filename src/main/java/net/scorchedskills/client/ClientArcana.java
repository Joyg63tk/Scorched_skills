package net.scorchedskills.client;

import net.scorchedskills.arcana.PlayerArcana;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/** The client's copy of its own player's Arcana. Safe to load on a server. */
public final class ClientArcana {
    private static final List<String> NO_SLOTS = Collections.nCopies(PlayerArcana.SLOTS, "");

    private static float amount;
    private static List<String> slots = NO_SLOTS;
    private static Map<String, Long> readyAt = Map.of();

    private ClientArcana() {}

    public static void set(float newAmount, List<String> newSlots, Map<String, Long> newReadyAt) {
        amount = newAmount;
        slots = newSlots.size() == PlayerArcana.SLOTS ? newSlots : NO_SLOTS;
        readyAt = newReadyAt;
    }

    public static void clear() {
        set(0, NO_SLOTS, Map.of());
    }

    public static float amount() {
        return amount;
    }

    /** Counts Arcana the server is about to give back, until it sends the real amount. */
    public static void expect(float returned, float max) {
        amount = Math.max(amount, Math.min(max, amount + returned));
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
