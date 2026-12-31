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

    /** Blocks a target has to cover in a second to bleed as a moving one. */
    private static final double BLEED_MOVE = 0.5;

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
    private long lastBurn = Long.MIN_VALUE / 2;
    /** Damage per second of a bleed while standing still and while moving, and where its target was a second ago. */
    private float bleedStill, bleedMoving;
    private long bleedsUntil;
    private double bledX, bledZ;
    /** When holy damage last healed this creature. */
    private long lastHeal = Long.MIN_VALUE / 2;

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

    /** How close every status is, 0 to 100, in the order of Element. Never 0 while there is anything. */
    public byte[] percentages(LivingEntity target) {
        byte[] out = new byte[Element.values().length];
        for (Element element : Element.values()) {
            double part = element == Element.FIRE ? flammability(target) : fill(target, element);
            out[element.ordinal()] = (byte) Math.min(100, Math.ceil(part * 100 - 1e-4));
        }
        return out;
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

    /** Whether this many ticks have passed since the burn last hurt. Flamethrowers restart the fire so often that it would hurt with every hit. */
    boolean burnReady(LivingEntity target, int ticks) {
        long now = target.level().getGameTime();
        if (now - lastBurn < ticks) return false;
        lastBurn = now;
        return true;
    }

    /** Damage per second of the burn a fire hit left, or 0. */
    public float burnDamage(LivingEntity target) {
        return target.isOnFire() && target.level().getGameTime() <= burnsUntil ? burnDamage : 0;
    }

    /** Only the strongest bleed counts. Returns false if a stronger one is going. */
    boolean bleed(LivingEntity target, float still, float moving, int ticks) {
        long now = target.level().getGameTime();
        if (now <= bleedsUntil && moving < bleedMoving && target.hasEffect(StatusEffects.LACERATED)) return false;
        bleedStill = still;
        bleedMoving = moving;
        bleedsUntil = now + ticks;
        bledX = target.getX();
        bledZ = target.getZ();
        return true;
    }

    /** Gives another creature the burn and the bleed of this one, as long as they are not weaker than its own. */
    void spreadTo(LivingEntity from, LivingEntity to, int fireTicks, int bleedTicks) {
        Buildup other = get(to);
        if (fireTicks > 0) other.burn(to, burnDamage(from), fireTicks);
        if (bleedTicks > 0 && from.level().getGameTime() <= bleedsUntil) other.bleed(to, bleedStill, bleedMoving, bleedTicks);
    }

    /** Damage of the bleed for the second that just passed, or 0 if no hit caused it. */
    float nextBleed(LivingEntity target) {
        if (target.level().getGameTime() > bleedsUntil) return 0;
        double dx = target.getX() - bledX, dz = target.getZ() - bledZ;
        bledX = target.getX();
        bledZ = target.getZ();
        return dx * dx + dz * dz >= BLEED_MOVE * BLEED_MOVE ? bleedMoving : bleedStill;
    }

    /** Whether a holy hit may heal now: at most twice a second, so that fast guns heal no more. */
    boolean healReady(LivingEntity target) {
        long now = target.level().getGameTime();
        if (now - lastHeal < 10) return false;
        lastHeal = now;
        return true;
    }

    public static Buildup get(LivingEntity target) {
        return target.getData(net.scorchedskills.player.ModAttachments.BUILDUP);
    }
}
