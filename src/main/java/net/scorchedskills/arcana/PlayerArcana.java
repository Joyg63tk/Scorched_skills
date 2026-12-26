package net.scorchedskills.arcana;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.entity.player.Player;
import net.scorchedskills.player.ModAttachments;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A player's Arcana, the active talents in their skill slots and the cooldowns of those talents.
 * Talents are named by their PlayerSkills key, "tree_id#node_id".
 */
public class PlayerArcana {
    public static final int SLOTS = 4;

    public static final Codec<PlayerArcana> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.optionalFieldOf("amount", -1f).forGetter(a -> a.amount),
            Codec.STRING.listOf().optionalFieldOf("slots", List.of()).forGetter(PlayerArcana::slots),
            Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("ready_at", Map.of()).forGetter(a -> a.readyAt)
    ).apply(i, PlayerArcana::new));

    /** -1 until it is first used, which counts as full. */
    private float amount;
    private final String[] slots = new String[SLOTS];
    /** Game time at which each talent can be used again. */
    private final Map<String, Long> readyAt;

    public PlayerArcana() {
        this(-1f, List.of(), Map.of());
    }

    private PlayerArcana(float amount, List<String> slots, Map<String, Long> readyAt) {
        this.amount = amount;
        this.readyAt = new HashMap<>(readyAt);
        for (int i = 0; i < SLOTS; i++) this.slots[i] = i < slots.size() ? slots.get(i) : "";
    }

    public static PlayerArcana get(Player player) {
        return player.getData(ModAttachments.ARCANA);
    }

    public static float max(Player player) {
        return (float) player.getAttributeValue(ArcanaAttributes.MAX_ARCANA);
    }

    public float amount(Player player) {
        return amount < 0 ? max(player) : amount;
    }

    public void set(float value) {
        amount = Math.max(0f, value);
    }

    /** Adds Arcana up to the maximum and returns how much was added. Never lowers it. */
    public float add(Player player, float value) {
        float now = amount(player);
        float added = Math.max(0f, Math.min(value, max(player) - now));
        amount = now + added;
        return added;
    }

    /** Spends Arcana if there is enough. */
    public boolean spend(Player player, float cost) {
        float now = amount(player);
        if (now < cost) return false;
        amount = now - cost;
        return true;
    }

    public List<String> slots() {
        return List.copyOf(Arrays.asList(slots));
    }

    /** The talent in a slot, or "" if it is empty. */
    public String slot(int slot) {
        return slot < 0 || slot >= SLOTS ? "" : slots[slot];
    }

    /** Puts a talent in a slot and takes it out of any other. An empty key clears the slot. */
    public void setSlot(int slot, String key) {
        if (slot < 0 || slot >= SLOTS) return;
        if (!key.isEmpty()) clear(key);
        slots[slot] = key;
    }

    public void clear(String key) {
        for (int i = 0; i < SLOTS; i++) if (slots[i].equals(key)) slots[i] = "";
    }

    /** Puts a talent in the first empty slot, if it is not in one already and there is room. */
    public void fillSlot(String key) {
        if (Arrays.asList(slots).contains(key)) return;
        int free = Arrays.asList(slots).indexOf("");
        if (free >= 0) slots[free] = key;
    }

    public Map<String, Long> readyAt() {
        return readyAt;
    }

    public boolean onCooldown(String key, long gameTime) {
        return readyAt.getOrDefault(key, 0L) > gameTime;
    }

    public void startCooldown(String key, long gameTime, int ticks) {
        readyAt.values().removeIf(t -> t <= gameTime);
        if (ticks > 0) readyAt.put(key, gameTime + ticks);
    }
}
