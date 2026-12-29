package net.scorchedskills.core;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.defense.Barriers;
import net.scorchedskills.defense.VeilBlockEntity;
import net.scorchedskills.machine.Extractor;
import net.scorchedskills.lift.LiftBlockEntity;
import net.scorchedskills.machine.SoulCollectorBlockEntity;
import net.scorchedskills.weapon.Crew;
import net.scorchedskills.weapon.FireControlBlockEntity;
import net.scorchedskills.weapon.MortarShell;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * How a working Soul Core shields the vehicle it is on: hits on the hull cost the core health instead, and
 * explosions leave the hull whole. Cores that are not on a vehicle shield nothing.
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class CoreShield {
    /** Priority of attacking vehicles among a mob's targets. Players and villagers come first. */
    private static final int TARGET_PRIORITY = 5;
    private static final int MOB_SEARCH_INTERVAL = 10;
    /** Blocks around an explosion that are looked at, however big it is. */
    private static final int MAX_BLAST_REACH = 8;

    /** Cores that tick, on the server. */
    private static final Set<SoulCoreBlockEntity> CORES = new HashSet<>();

    private CoreShield() {}

    static void track(SoulCoreBlockEntity core) {
        CORES.add(core);
    }

    static void untrack(SoulCoreBlockEntity core) {
        CORES.remove(core);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        CORES.clear();
        SoulCollectorBlockEntity.forgetAll();
        LiftBlockEntity.forgetAll();
        Barriers.forgetAll();
        VeilBlockEntity.forgetAll();
        FireControlBlockEntity.forgetAll();
    }

    /** The core that shields this vehicle: a working one, if there is any. */
    @Nullable
    public static SoulCoreBlockEntity coreOn(Level level, @Nullable UUID vehicle) {
        if (vehicle == null) return null;
        for (SoulCoreBlockEntity core : CORES) {
            if (core.getLevel() == level && vehicle.equals(Vehicles.at(level, core.getBlockPos())) && core.isWorking()) return core;
        }
        return null;
    }

    /** The loaded core with this id. A core keeps its id when it becomes part of a vehicle, but not its position. */
    @Nullable
    public static SoulCoreBlockEntity byId(UUID id) {
        for (SoulCoreBlockEntity core : CORES) if (core.coreId().equals(id)) return core;
        return null;
    }

    // Hits

    /** A shot hit this block. If it is part of a shielded vehicle, the core takes the damage. A bare extractor takes it itself. */
    public static void hullHit(Level level, BlockPos pos, @Nullable Entity projectile, @Nullable Entity shooter, float damage) {
        if (level.isClientSide) return;
        SoulCoreBlockEntity core = coreOn(level, Vehicles.at(level, pos));
        if (core != null) {
            float taken = hit(core, shooter, damage, pos);
            // Beams have no projectile, and no blast that would count twice.
            if (projectile != null) core.rememberHit(projectile.getId(), taken);
        } else if (!(shooter instanceof Player)) {
            // Players who want an extractor gone can break it.
            Extractor extractor = Extractor.at(level, pos);
            if (extractor != null) extractor.damage(damage);
        }
    }

    /**
     * A bolt or beam of a mounted weapon hit this block. It never hurts the core of the vehicle the weapon is on. A
     * piercing one hits as if the hull were soft.
     */
    public static void mountedHit(Level level, BlockPos pos, Crew crew, float damage, boolean piercing) {
        SoulCoreBlockEntity core = coreOn(level, Vehicles.at(level, pos));
        if (core == null || isOwn(core, crew) || !canHurt(core, crew.gunner())) return;
        core.damage(HullDamage.ofHit(damage, piercing ? 0f : HullDamage.hardness(level, pos), core.armor()));
    }

    /** Whether this core is on the same vehicle as a mounted weapon. With friendly fire off, also whether they have the same owner. */
    private static boolean isOwn(SoulCoreBlockEntity core, Crew crew) {
        if (crew.vehicle() != null && crew.vehicle().equals(Vehicles.at(core.getLevel(), core.getBlockPos()))) return true;
        if (SkillsConfig.CORE_FRIENDLY_FIRE.get() || crew.owner() == null) return false;
        // The owner may be offline.
        Player owner = core.getLevel().getPlayerByUUID(crew.owner());
        return crew.owner().equals(core.owner()) || owner != null && !canHurt(core, owner);
    }

    /** Damages the core for a hit on this hull block and returns how much it took. */
    public static float hit(SoulCoreBlockEntity core, @Nullable Entity attacker, float damage, BlockPos hull) {
        if (!canHurt(core, attacker)) return 0f;
        float taken = HullDamage.ofHit(damage, HullDamage.hardness(core.getLevel(), hull), core.armor());
        core.damage(taken);
        return taken;
    }

    /** With friendly fire off, the core's owner, their team and the linked player cannot hurt it. */
    public static boolean canHurt(SoulCoreBlockEntity core, @Nullable Entity attacker) {
        if (SkillsConfig.CORE_FRIENDLY_FIRE.get() || !(attacker instanceof Player player)) return true;
        UUID id = player.getUUID();
        if (id.equals(core.owner()) || id.equals(core.linkedPlayer())) return false;
        Player owner = core.owner() == null ? null : core.getLevel().getPlayerByUUID(core.owner());
        return owner == null || !player.isAlliedTo(owner);
    }

    /** Arrows, tridents and the fireballs of blazes and ghasts. Scorched Guns' own shots come in through ScorchedGunsCompat. */
    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return;
        var projectile = event.getProjectile();
        float damage = damageOf(projectile);
        if (damage >= 0) hullHit(projectile.level(), hit.getBlockPos(), projectile, projectile.getOwner(), damage);
    }

    /** What an arrow or fireball deals, or -1 for anything else. */
    public static float damageOf(Entity projectile) {
        if (projectile instanceof AbstractArrow arrow) return Mth.ceil(arrow.getDeltaMovement().length() * arrow.getBaseDamage());
        if (projectile instanceof SmallFireball) return 5f;
        return projectile instanceof LargeFireball ? 6f : -1f;
    }

    // Explosions

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate event) {
        Level level = event.getLevel();
        Explosion explosion = event.getExplosion();
        // Wind charges push things without hurting them.
        if (level.isClientSide || CORES.isEmpty() || explosion.getBlockInteraction() == Explosion.BlockInteraction.TRIGGER_BLOCK) return;
        Set<UUID> done = new HashSet<>();
        for (SoulCoreBlockEntity core : Set.copyOf(CORES)) {
            if (core.getLevel() != level || !core.isWorking()) continue;
            UUID vehicle = Vehicles.at(level, core.getBlockPos());
            if (vehicle == null || !done.add(vehicle)) continue;
            blast(core, vehicle, explosion, event);
        }
    }

    private static void blast(SoulCoreBlockEntity core, UUID vehicle, Explosion explosion, ExplosionEvent.Detonate event) {
        Level level = core.getLevel();
        Vec3 center = explosion.center();
        double reach = explosion.radius() * 2;
        AABB bounds = Vehicles.bounds(level, core.getBlockPos());
        if (bounds == null || !bounds.inflate(reach).contains(center)) return;

        // Even the blast that finishes the core leaves the hull whole.
        boolean reached = event.getAffectedBlocks().removeIf(pos -> vehicle.equals(Vehicles.at(level, pos)));

        Vec3 local = Vehicles.toVehicle(level, core.getBlockPos(), center);
        Hull hull = Hull.around(level, vehicle, local, explosion.radius(), reach);
        if (hull == null || Barriers.covers(explosion, Vehicles.toWorld(level, hull.nearest())) || !(reached || inTheOpen(level, vehicle, center, hull.nearest()))) return;
        Entity attacker = explosion.getIndirectSourceEntity();
        if (!canHurt(core, attacker) || explosion.getDirectSourceEntity() instanceof MortarShell shell && isOwn(core, shell.crew())) return;

        // The same falloff explosions have on creatures, at the closest part of the hull.
        double closeness = 1 - Math.min(1, Math.sqrt(hull.nearest().distanceToSqr(local)) / reach);
        float damage = (float) ((closeness * closeness + closeness) / 2 * 7 * reach + 1);
        float taken = HullDamage.ofBlast(damage, hull.hardness(), core.armor());
        Entity direct = explosion.getDirectSourceEntity();
        if (direct != null) taken -= core.alreadyDealtBy(direct.getId());
        core.damage(taken);
    }

    /** Whether nothing else stands between an explosion and this point on the vehicle. */
    private static boolean inTheOpen(Level level, UUID vehicle, Vec3 center, Vec3 onVehicle) {
        BlockHitResult hit = level.clip(new ClipContext(center, Vehicles.toWorld(level, onVehicle),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() == HitResult.Type.MISS || vehicle.equals(Vehicles.at(level, hit.getBlockPos()));
    }

    /** The part of a hull near an explosion, in the vehicle's coordinates: its closest point and average hardness. */
    private record Hull(Vec3 nearest, float hardness) {
        @Nullable
        static Hull around(Level level, UUID vehicle, Vec3 center, double radius, double reach) {
            int r = Mth.ceil(Math.min(reach, MAX_BLAST_REACH));
            Vec3 nearest = null;
            double best = reach * reach;
            float nearestHardness = 0f, sum = 0f;
            int blocks = 0;
            for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(center).offset(-r, -r, -r), BlockPos.containing(center).offset(r, r, r))) {
                if (level.getBlockState(pos).isAir() || !vehicle.equals(Vehicles.at(level, pos))) continue;
                Vec3 point = new Vec3(Mth.clamp(center.x, pos.getX(), pos.getX() + 1), Mth.clamp(center.y, pos.getY(), pos.getY() + 1),
                        Mth.clamp(center.z, pos.getZ(), pos.getZ() + 1));
                double distance = point.distanceToSqr(center);
                if (distance > best && distance > radius * radius) continue;
                float hardness = HullDamage.hardness(level, pos);
                if (distance <= best) {
                    best = distance;
                    nearest = point;
                    nearestHardness = hardness;
                }
                if (distance <= radius * radius) {
                    sum += hardness;
                    blocks++;
                }
            }
            return nearest == null ? null : new Hull(nearest, blocks == 0 ? nearestHardness : sum / blocks);
        }
    }

    // Mobs

    /** Monsters attack powered vehicles. Those that only fight back, such as endermen, leave them alone. */
    @SubscribeEvent
    public static void onMobJoin(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel && event.getEntity() instanceof Mob mob && mob instanceof Enemy && !(mob instanceof NeutralMob)) {
            mob.targetSelector.addGoal(TARGET_PRIORITY, new AttackVehicleGoal(mob));
        }
    }

    private static final class AttackVehicleGoal extends NearestAttackableTargetGoal<AttackTarget> {
        AttackVehicleGoal(Mob mob) {
            super(mob, AttackTarget.class, MOB_SEARCH_INTERVAL, false, false, null);
        }

        @Override
        public boolean canUse() {
            return !CORES.isEmpty() && super.canUse();
        }
    }
}
