package net.scorchedskills.client;

import net.minecraft.world.entity.Entity;

import java.util.List;
import java.util.Set;

/** The enemies that the player's set helmet outlines, as the server last named them. Safe to load on a server. */
public final class ArmorVision {
    private static final int THREAT = 0xFF8A2B;

    private static Set<Integer> threats = Set.of();

    private static List<Integer> stalkers = List.of();

    /** The enemy that the Rime Skull has marked, or -1. */
    private static int marked = -1;

    private ArmorVision() {}

    public static void setThreats(List<Integer> ids) {
        threats = Set.copyOf(ids);
    }

    /** The mobs that are after the player. */
    public static void setStalkers(List<Integer> ids) {
        stalkers = List.copyOf(ids);
    }

    public static List<Integer> stalkers() {
        return stalkers;
    }

    public static void setMarked(int id) {
        marked = id;
    }

    public static boolean isMarked(Entity entity) {
        return entity.getId() == marked;
    }

    public static int marked() {
        return marked;
    }

    public static void clear() {
        marked = -1;
        stalkers = List.of();
        threats = Set.of();
    }

    public static boolean isThreat(Entity entity) {
        return !threats.isEmpty() && threats.contains(entity.getId());
    }

    /** The outline's color, or -1 to leave it alone: other entities and members of a team with a color keep theirs. */
    public static int outlineColor(Entity entity) {
        return !isThreat(entity) || entity.getTeam() != null && entity.getTeam().getColor().getColor() != null ? -1 : THREAT;
    }
}
