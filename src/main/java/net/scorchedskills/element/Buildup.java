package net.scorchedskills.element;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * How close a creature is to each status, modelled on Path of Exile 2. Fire works like its Flammability:
 * every hit leaves a chance to ignite that runs out on its own, and chances add up. The others work like
 * its Freeze Buildup: a bar that hits fill, that drains once they stop, and that is harder to fill again
 * right after it was full. Not saved: it lasts seconds.
 */
public final class Buildup {
    /** Ticks after the last hit until a bar drains, and the share it then loses per second. */
    private static final int MOB_HOLD = 160, PLAYER_HOLD = 40;
    private static final double MOB_DRAIN = 0.05, PLAYER_DRAIN = 0.5;
    /** Ticks each hit's chance to ignite lasts. */
    private static final int MOB_FLAMMABLE = 160, PLAYER_FLAMMABLE = 80;

    private static final class Bar {
        double fill;
        /** The damage of the hits that filled it. Drains along with it. */
        double damage;
        long lastHit;
        long resistedFrom;
        boolean resists;
    }

    private record Chance(double chance, long expires) {}

    private final Map<Element, Bar> bars = new EnumMap<>(Element.class);
    private final List<Chance> flammability = new ArrayList<>();
    private float burnDamage;
    private long burnsUntil;
    /** When holy damage last hurt or healed this creature. */
    private long lastHoly = Long.MIN_VALUE / 2;

    /** How full a bar is now, 0 to 1. */
    public double fill(LivingEntity target, Element element) {
        Bar bar = bars.get(element);
        if (bar == null) return 0;
        boolean player = target instanceof Player;
        long idle = target.level().getGameTime() - bar.lastHit - (player ? PLAYER_HOLD : MOB_HOLD);
        return idle <= 0 ? bar.fill : Math.max(0, bar.fill - idle / 20.0 * (player ? PLAYER_DRAIN : MOB_DRAIN));
    }

    /**
     * Fills a bar by this share for a hit of this damage. When that makes it full, empties it and returns the
     * damage of all the hits that filled it; otherwise returns 0.
     */
    double fill(LivingEntity target, Element element, double share, double damage, double resistance, double resistanceTicks) {
        long now = target.level().getGameTime();
        double before = fill(target, element);
        Bar bar = bars.computeIfAbsent(element, e -> new Bar());
        if (bar.resists && resistanceTicks > 0) {
            share /= 1 + resistance * Math.max(0, 1 - (now - bar.resistedFrom) / resistanceTicks);
        }
        bar.damage = (bar.fill > 0 ? bar.damage * before / bar.fill : 0) + damage;
        bar.fill = before + share;
        bar.lastHit = now;
        if (bar.fill < 1) return 0;
        double dealt = bar.damage;
        bar.fill = 0;
        bar.damage = 0;
        bar.resists = true;
        bar.resistedFrom = now;
        return dealt;
    }

    /** The chance that the next fire hit ignites, 0 to 1, before what that hit adds. */
    public double flammability(LivingEntity target) {
        long now = target.level().getGameTime();
        flammability.removeIf(c -> c.expires() <= now);
        return Math.min(1, flammability.stream().mapToDouble(Chance::chance).sum());
    }

    /** Adds a hit's share and returns the chance to ignite, which counts that hit. */
    double addFlammability(LivingEntity target, double share) {
        double chance = Math.min(1, flammability(target) + share);
        // At 100% more hits only have to keep it there, so the oldest can go.
        if (flammability.size() >= 200) flammability.removeFirst();
        flammability.add(new Chance(share, target.level().getGameTime() + (target instanceof Player ? PLAYER_FLAMMABLE : MOB_FLAMMABLE)));
        return chance;
    }

    /** Only the strongest burn counts. Returns false if a stronger one is going. */
    boolean burn(LivingEntity target, float damage, int ticks) {
        if (damage < burnDamage(target)) return false;
        burnDamage = damage;
        burnsUntil = target.level().getGameTime() + ticks;
        return true;
    }

    /** Damage per second of the burn a fire hit left, or 0. */
    public float burnDamage(LivingEntity target) {
        return target.isOnFire() && target.level().getGameTime() <= burnsUntil ? burnDamage : 0;
    }

    /** Whether holy damage may count now: at most twice a second, so that fast guns gain no more from it. */
    boolean holyReady(LivingEntity target) {
        long now = target.level().getGameTime();
        if (now - lastHoly < 10) return false;
        lastHoly = now;
        return true;
    }

    public static Buildup get(LivingEntity target) {
        return target.getData(net.scorchedskills.player.ModAttachments.BUILDUP);
    }
}
