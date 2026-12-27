package net.scorchedskills.status;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.skill.SkillEffect;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Short-lived player states from grant_status talents, such as "your next reload is faster". Each
 * status is also a keyword, so other effects can test for it, and numeric effects can scale with its
 * stacks (per_stack). Server side only; statuses end on logout.
 */
public final class Statuses {
    private record Status(int stacks, long expires, int duration, String until) {}

    private static final Map<UUID, Map<String, Status>> ACTIVE = new ConcurrentHashMap<>();
    /** Statuses a shot used up, kept for the rest of that tick so the shot's own bullets still carry them. */
    private static final Map<UUID, Map<String, Integer>> SPENT_BY_SHOT = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> SPENT_TICK = new ConcurrentHashMap<>();
    /** One stack per enemy per tick, so a shotgun's pellets on one enemy count once. */
    private static final Map<String, Long> LAST_GRANT = new ConcurrentHashMap<>();

    /** Persistent-data tag on a fired projectile: the shooter's statuses when it was fired. */
    public static final String PROJECTILE_TAG = "scorched_skills:statuses";

    private Statuses() {}

    public static void grant(Player player, SkillEffect effect, Entity cause) {
        long now = player.level().getGameTime();
        if (cause != null) {
            String key = player.getUUID() + "/" + effect.status() + "/" + cause.getId();
            Long last = LAST_GRANT.put(key, now);
            if (last != null && last == now) return;
            if (LAST_GRANT.size() > 4096) LAST_GRANT.clear();
        }
        Map<String, Status> map = ACTIVE.computeIfAbsent(player.getUUID(), u -> new ConcurrentHashMap<>());
        Status old = live(map.get(effect.status()), now);
        int stacks = Math.min(effect.maxStacks(), old == null ? 1 : old.stacks() + 1);
        map.put(effect.status(), new Status(stacks, now + effect.duration(), effect.duration(), effect.until()));
        if (old == null) PlayerEvents.refreshAttributes(player);
    }

    /** Makes a status the player has last longer, up to its full duration from now. Returns the ticks it gained. */
    public static int extend(Player player, String status, int ticks) {
        Map<String, Status> map = ACTIVE.get(player.getUUID());
        long now = player.level().getGameTime();
        Status old = map == null ? null : live(map.get(status), now);
        if (old == null) return 0;
        long expires = Math.min(now + old.duration(), old.expires() + ticks);
        map.put(status, new Status(old.stacks(), expires, old.duration(), old.until()));
        return (int) (expires - old.expires());
    }

    /** Active statuses and their stacks. */
    public static Map<String, Integer> of(Player player) {
        Map<String, Status> map = ACTIVE.get(player.getUUID());
        if (map == null || map.isEmpty()) return Map.of();
        long now = player.level().getGameTime();
        Map<String, Integer> out = new HashMap<>();
        map.entrySet().removeIf(e -> live(e.getValue(), now) == null);
        map.forEach((name, s) -> out.put(name, s.stacks()));
        return out;
    }

    /** Statuses for a hit: the ones its bullet carried if it is a bullet, otherwise the shooter's current ones. */
    public static Map<String, Integer> forHit(Player player, Entity direct) {
        if (direct != null && direct.getPersistentData().contains(PROJECTILE_TAG)) {
            CompoundTag tag = direct.getPersistentData().getCompound(PROJECTILE_TAG);
            Map<String, Integer> out = new HashMap<>();
            for (String k : tag.getAllKeys()) out.put(k, tag.getInt(k));
            return out;
        }
        return of(player);
    }

    /** Called when a projectile spawns: it carries the shooter's statuses, including what its own shot used up. */
    public static void stamp(Player shooter, Entity projectile) {
        Map<String, Integer> all = new HashMap<>(of(shooter));
        Long spentTick = SPENT_TICK.get(shooter.getUUID());
        if (spentTick != null && spentTick == shooter.level().getGameTime()) {
            SPENT_BY_SHOT.getOrDefault(shooter.getUUID(), Map.of()).forEach((k, v) -> all.merge(k, v, Math::max));
        }
        if (all.isEmpty()) return;
        CompoundTag tag = new CompoundTag();
        all.forEach(tag::putInt);
        projectile.getPersistentData().put(PROJECTILE_TAG, tag);
    }

    /** Ends every status that lasts "until" this happens ("reload" or "shot"). */
    public static void consume(Player player, String until) {
        Map<String, Status> map = ACTIVE.get(player.getUUID());
        if (map == null) return;
        Map<String, Integer> spent = new HashMap<>();
        map.entrySet().removeIf(e -> {
            if (!e.getValue().until().equals(until)) return false;
            spent.put(e.getKey(), e.getValue().stacks());
            return true;
        });
        if (spent.isEmpty()) return;
        if (until.equals("shot")) {
            SPENT_BY_SHOT.put(player.getUUID(), spent);
            SPENT_TICK.put(player.getUUID(), player.level().getGameTime());
        }
        PlayerEvents.refreshAttributes(player);
    }

    public static void forget(Player player) {
        ACTIVE.remove(player.getUUID());
        SPENT_BY_SHOT.remove(player.getUUID());
        SPENT_TICK.remove(player.getUUID());
    }

    private static Status live(Status s, long now) {
        return s == null || s.expires() < now ? null : s;
    }
}
