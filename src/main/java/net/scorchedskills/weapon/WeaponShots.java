package net.scorchedskills.weapon;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.entity.PartEntity;
import net.minecraft.core.BlockPos;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.core.CoreShield;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.defense.Barriers;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** What the bolts and beams of mounted weapons hit. */
public final class WeaponShots {
    public static final ResourceKey<DamageType> SOUL_REPEATER = type("soul_repeater"), ARCANA_LANCE = type("arcana_lance"), GRAVITY_MORTAR = type("gravity_mortar");
    /** Damage of all three. A gunner's kills with it count for skill XP like those with a gun. */
    public static final TagKey<DamageType> MOUNTED = TagKey.create(Registries.DAMAGE_TYPE, ScorchedSkills.id("mounted_weapon"));
    /** Creatures are this much easier to hit than they look. */
    private static final double MARGIN = 0.2;
    private static final double CHUNK = 16;

    private WeaponShots() {}

    private static ResourceKey<DamageType> type(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ScorchedSkills.id(name));
    }

    static DamageSource source(Level level, ResourceKey<DamageType> type, @Nullable Entity direct, Crew crew) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type), direct, crew.gunner());
    }

    /** How far along this line something is hit, or -1. */
    static double distance(Entity entity, Vec3 from, Vec3 to) {
        AABB box = entity.getBoundingBox().inflate(MARGIN);
        return box.contains(from) ? 0 : box.clip(from, to).map(from::distanceTo).orElse(-1.0);
    }

    /** What shots can hit, apart from blocks. */
    static boolean isTarget(Entity entity) {
        return entity.isAlive() && entity.isPickable() && !entity.isSpectator()
                && (entity instanceof LivingEntity || entity instanceof PartEntity<?> || entity instanceof EndCrystal);
    }

    /** Everything a shot on this line would hit, nearest first. Of creatures with several parts only the nearest one. */
    static List<Entity> targets(Level level, Crew crew, Vec3 from, Vec3 to) {
        List<Entity> found = new ArrayList<>(level.getEntities((Entity) null, new AABB(from, to).inflate(1),
                e -> isTarget(e) && !crew.spares(level, e) && distance(e, from, to) >= 0));
        found.sort(Comparator.comparingDouble(e -> distance(e, from, to)));
        Set<Entity> whole = new HashSet<>();
        found.removeIf(e -> !whole.add(e instanceof PartEntity<?> part ? part.getParent() : e));
        return found;
    }

    /** As far as the range goes, but not into parts of the world that are not loaded. */
    private static Vec3 reach(Level level, Vec3 from, Vec3 direction, double range) {
        double far = 0;
        while (far < range && level.isLoaded(BlockPos.containing(from.add(direction.scale(Math.min(range, far + CHUNK)))))) far = Math.min(range, far + CHUNK);
        return from.add(direction.scale(far));
    }

    /**
     * Shoots in a straight line in the world and returns where the shot ended. Without piercing it stops at the first
     * creature. A piercing one also ignores how hard a hull is, so only the core's armor helps.
     */
    static Vec3 shoot(Level level, Crew crew, Vec3 from, Vec3 direction, double range, DamageSource source, float damage, boolean piercing) {
        Vec3 end = reach(level, from, direction, range);
        BlockHitResult hit = level.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        boolean blocked = hit.getType() != HitResult.Type.MISS;
        if (blocked) end = Vehicles.toWorld(level, hit.getLocation());
        Barriers.Crossing wall = Barriers.between(level, from, end);
        if (wall != null) end = wall.at();
        for (Entity target : targets(level, crew, from, end)) {
            double distance = distance(target, from, end);
            target.hurt(source, damage);
            if (!piercing) return from.add(direction.scale(distance));
        }
        if (wall != null) wall.absorb(damage);
        else if (blocked) CoreShield.mountedHit(level, hit.getBlockPos(), crew, damage, piercing);
        return end;
    }
}
