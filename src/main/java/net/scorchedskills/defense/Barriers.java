package net.scorchedskills.defense;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.core.CoreShield;
import net.scorchedskills.core.Vehicles;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Stops shots, beams and blasts at the walls of Barrier Projectors. Walls only stop what comes from in front. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class Barriers {
    /** Things that fly but are no attack, such as fishing hooks and ender pearls. */
    private static final TagKey<EntityType<?>> PASSES = TagKey.create(Registries.ENTITY_TYPE, ScorchedSkills.id("passes_barriers"));
    /** What a shot costs a wall if it has no damage of its own that is known. */
    private static final float OTHER_DAMAGE = 2f;
    /** The least that rockets and grenades cost a wall, since most of their damage is in the blast. */
    private static final float EXPLOSIVE_DAMAGE = 15f;

    /** Projectors that tick, on the server. */
    private static final Set<BarrierBlockEntity> BARRIERS = new HashSet<>();
    /** The explosion that goes off now and the walls that stood when it did. */
    @Nullable
    private static Explosion blast;
    private static List<Wall> stoodAtBlast = List.of();

    /** A wall that is up, where it was a tick ago and where it is now. */
    private record Wall(BarrierBlockEntity barrier, BarrierBlockEntity.Frame before, BarrierBlockEntity.Frame now) {
        /** One that is taken to stand still. */
        Wall still() {
            return new Wall(barrier, now, now);
        }
    }

    /** A wall in the way, where, and how far from its middle. */
    public record Crossing(BarrierBlockEntity barrier, Vec3 at, double along, double across, double up) {
        public void absorb(float damage) {
            barrier.absorb(damage, at, across, up);
        }
    }

    private Barriers() {}

    static void track(BarrierBlockEntity barrier) {
        BARRIERS.add(barrier);
    }

    static void untrack(BarrierBlockEntity barrier) {
        BARRIERS.remove(barrier);
    }

    public static void forgetAll() {
        BARRIERS.clear();
        blast = null;
        stoodAtBlast = List.of();
    }

    private static List<Wall> up(Level level) {
        if (BARRIERS.isEmpty()) return List.of();
        return BARRIERS.stream().filter(b -> b.getLevel() == level && b.isUp() && b.frame() != null).map(b -> new Wall(b, b.lastFrame(), b.frame())).toList();
    }

    /** The first wall that stops something on its way from here to there, or null. */
    @Nullable
    public static Crossing between(Level level, Vec3 from, Vec3 to) {
        return first(up(level).stream().map(Wall::still).toList(), from, to);
    }

    /** Both ends are taken as seen from the wall, which may move too. */
    @Nullable
    private static Crossing first(List<Wall> walls, Vec3 from, Vec3 to) {
        Crossing first = null;
        for (Wall wall : walls) {
            BarrierBlockEntity.Frame a = wall.before(), b = wall.now();
            Vec3 start = from.subtract(a.center()), end = to.subtract(b.center());
            double before = start.dot(a.normal()), after = end.dot(b.normal());
            if (before <= 0 || after > 0) continue;
            double along = before / (before - after);
            double across = lerp(along, start.dot(a.across()), end.dot(b.across())), up = lerp(along, start.dot(a.up()), end.dot(b.up()));
            if (Math.abs(across) > BarrierBlockEntity.HALF || Math.abs(up) > BarrierBlockEntity.HALF) continue;
            if (first == null || along < first.along()) first = new Crossing(wall.barrier(), from.lerp(to, along), along, across, up);
        }
        return first;
    }

    private static double lerp(double along, double a, double b) {
        return a + (b - a) * along;
    }

    // Shots

    /** Before a shot moves, looks whether a wall is in its way. */
    @SubscribeEvent
    public static void onEntityTick(EntityTickEvent.Pre event) {
        Entity shot = event.getEntity();
        if (BARRIERS.isEmpty() || shot.level().isClientSide || shot.isRemoved() || !isShot(shot)) return;
        Vec3 from = shot.position(), to = from.add(shot.getDeltaMovement());
        if (shot.getDeltaMovement().lengthSqr() < 1.0e-4) return;
        Crossing crossing = first(up(shot.level()), from, to);
        if (crossing == null || hitsSomethingFirst(shot, from, crossing.at())) return;
        crossing.absorb(damageOf(shot));
        shot.discard();
        event.setCanceled(true);
    }

    static boolean isShot(Entity entity) {
        return (entity instanceof Projectile || ScorchedGunsCompat.isShot(entity)) && !entity.getType().is(PASSES);
    }

    private static float damageOf(Entity shot) {
        float damage = ScorchedGunsCompat.isShot(shot) ? ScorchedGunsCompat.shotDamage(shot) : CoreShield.damageOf(shot);
        if (damage < 0) damage = OTHER_DAMAGE;
        return shot.getType().is(InterceptorBlockEntity.INTERCEPTABLE) ? Math.max(damage, EXPLOSIVE_DAMAGE) : damage;
    }

    private static boolean hitsSomethingFirst(Entity shot, Vec3 from, Vec3 wall) {
        if (shot.level().clip(new ClipContext(from, wall, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shot)).getType() != HitResult.Type.MISS) return true;
        Entity shooter = ScorchedGunsCompat.shooterOf(shot);
        return !shot.level().getEntities(shot, new AABB(from, wall).inflate(1),
                e -> e != shooter && e.isPickable() && !e.isSpectator() && !isShot(e) && e.getBoundingBox().inflate(0.3).clip(from, wall).isPresent()).isEmpty();
    }

    // Beams

    /** Where a beam ends at a wall. Scorched Guns takes it for a beam that hit nothing. */
    public static final class BeamStop extends BlockHitResult {
        private final Crossing crossing;

        public BeamStop(Crossing crossing) {
            super(crossing.at(), Direction.UP, BlockPos.containing(crossing.at()), false);
            this.crossing = crossing;
        }

        public Crossing crossing() {
            return crossing;
        }

        @Override
        public Type getType() {
            return Type.MISS;
        }
    }

    // Explosions

    /** Before CoreShield looks at the same blast. What is behind a wall stays whole, and the wall takes the damage once. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onExplosion(ExplosionEvent.Detonate event) {
        Level level = event.getLevel();
        Explosion explosion = event.getExplosion();
        blast = null;
        stoodAtBlast = List.of();
        if (level.isClientSide || explosion.getBlockInteraction() == Explosion.BlockInteraction.TRIGGER_BLOCK) return;
        stoodAtBlast = up(level).stream().map(Wall::still).filter(wall -> reach(explosion, wall.now()) > 0).toList();
        if (stoodAtBlast.isEmpty()) return;
        blast = explosion;
        Vec3 center = explosion.center();
        event.getAffectedBlocks().removeIf(pos -> covers(explosion, Vehicles.toWorld(level, Vec3.atCenterOf(pos))));
        event.getAffectedEntities().removeIf(entity -> covers(explosion, entity.getBoundingBox().getCenter()));
        for (Wall wall : stoodAtBlast) {
            BarrierBlockEntity.Frame frame = wall.now();
            double closeness = reach(explosion, frame);
            Vec3 offset = center.subtract(frame.center());
            double across = clamp(offset.dot(frame.across())), up = clamp(offset.dot(frame.up()));
            // The same falloff explosions have on creatures.
            float damage = (float) ((closeness * closeness + closeness) / 2 * 7 * explosion.radius() * 2 + 1);
            wall.barrier().absorb(damage, frame.center().add(frame.across().scale(across)).add(frame.up().scale(up)), across, up);
        }
    }

    /** How close a wall is to an explosion in front of it, from 0, out of reach, to 1. */
    private static double reach(Explosion explosion, BarrierBlockEntity.Frame frame) {
        Vec3 offset = explosion.center().subtract(frame.center());
        double ahead = offset.dot(frame.normal());
        if (ahead <= 0) return 0;
        double across = offset.dot(frame.across()), up = offset.dot(frame.up());
        double distance = Math.sqrt(ahead * ahead + Math.pow(across - clamp(across), 2) + Math.pow(up - clamp(up), 2));
        return Math.max(0, 1 - distance / (explosion.radius() * 2));
    }

    private static double clamp(double value) {
        return Math.clamp(value, -BarrierBlockEntity.HALF, BarrierBlockEntity.HALF);
    }

    /** Whether a wall that stood when this explosion went off is between it and this point. */
    public static boolean covers(Explosion explosion, Vec3 point) {
        return explosion == blast && first(stoodAtBlast, explosion.center(), point) != null;
    }
}
