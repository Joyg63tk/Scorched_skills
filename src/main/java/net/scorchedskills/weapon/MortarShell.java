package net.scorchedskills.weapon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.ArcanaParticles;
import net.scorchedskills.core.Vehicles;

import java.util.List;

/** Flies in an arc. Where it comes down it pulls enemies together for a second and then bursts, without breaking blocks. */
public class MortarShell extends Projectile {
    private static final EntityDataAccessor<Boolean> PULLING = SynchedEntityData.defineId(MortarShell.class, EntityDataSerializers.BOOLEAN);
    /** Blocks per tick, and how much of that it loses to gravity each tick. Together they reach about 60 blocks. */
    public static final double SPEED = 1.9, FALL = 0.06;
    public static final int PULL_TICKS = 20;
    /** From how far it pulls. */
    private static final double PULL = 6, PULL_SPEED = 0.35;
    private static final int LIFETIME = 200;

    private Crew crew = new Crew(null, null, null);
    private int pulled;

    public MortarShell(EntityType<? extends MortarShell> type, Level level) {
        super(type, level);
    }

    public Crew crew() {
        return crew;
    }

    public boolean isPulling() {
        return entityData.get(PULLING);
    }

    /** The direction for the higher of the two arcs that hit something this far away, or the farthest shot if it is out of reach. */
    public static Vec3 arc(Vec3 way) {
        double flat = way.horizontalDistance(), square = SPEED * SPEED;
        if (flat < 1e-3) return new Vec3(0, 1, 0);
        double root = square * square - FALL * (FALL * flat * flat + 2 * way.y * square);
        double steepness = (square + (root > 0 ? Math.sqrt(root) : 0)) / (FALL * flat);
        if (root <= 0) steepness = Math.max(1, way.y / flat + Math.sqrt(1 + way.y * way.y / (flat * flat)));
        return new Vec3(way.x / flat, steepness, way.z / flat).normalize();
    }

    public void launch(Crew crew, Vec3 from, Vec3 direction) {
        this.crew = crew;
        setOwner(crew.gunner());
        setPos(from);
        // Half a tick of falling makes its steps lie on the arc.
        setDeltaMovement(direction.scale(SPEED).subtract(0, FALL / 2, 0));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(PULLING, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (isPulling()) {
            setDeltaMovement(Vec3.ZERO);
            if (level().isClientSide) swirl();
            else pull();
            return;
        }
        Vec3 from = position(), to = from.add(getDeltaMovement());
        if (level().isClientSide) {
            ArcanaParticles.mote(level(), from.x, from.y, from.z, 0, 0, 0);
        } else {
            BlockHitResult hit = level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            Vec3 end = hit.getType() == HitResult.Type.MISS ? to : Vehicles.toWorld(level(), hit.getLocation());
            List<Entity> struck = WeaponShots.targets(level(), crew, from, end);
            if (!struck.isEmpty()) end = from.lerp(end, WeaponShots.distance(struck.getFirst(), from, end) / Math.max(1e-6, from.distanceTo(end)));
            if (!struck.isEmpty() || hit.getType() != HitResult.Type.MISS || tickCount > LIFETIME) {
                // A little back, so that it is not inside what it hit.
                land(end.subtract(getDeltaMovement().normalize().scale(0.2)));
                return;
            }
        }
        setPos(to);
        setDeltaMovement(getDeltaMovement().subtract(0, FALL, 0));
    }

    private void land(Vec3 at) {
        setPos(at);
        setDeltaMovement(Vec3.ZERO);
        entityData.set(PULLING, true);
        level().playSound(null, at.x, at.y, at.z, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 2f, 0.6f);
    }

    private void pull() {
        if (++pulled > PULL_TICKS) {
            burst();
            return;
        }
        Vec3 center = position();
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(PULL), e -> WeaponShots.isTarget(e) && !crew.spares(level(), e))) {
            Vec3 way = center.subtract(target.position());
            double distance = way.length();
            if (distance > PULL || distance < 0.5) continue;
            double hold = 1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
            if (hold <= 0) continue;
            Vec3 pulling = way.normalize().scale(Math.min(PULL_SPEED, distance * 0.2) * hold);
            // A small hop, so that they don't stick to the ground.
            target.setDeltaMovement(pulling.x, Math.max(target.getDeltaMovement().y, pulling.y + 0.05), pulling.z);
            target.hurtMarked = true;
        }
    }

    private void burst() {
        Vec3 at = position();
        level().explode(this, WeaponShots.source(level(), WeaponShots.GRAVITY_MORTAR, this, crew), new ExplosionDamageCalculator() {
            @Override
            public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
                return WeaponShots.isTarget(entity) && !crew.spares(level(), entity);
            }

            @Override
            public float getKnockbackMultiplier(Entity entity) {
                return shouldDamageEntity(null, entity) ? 1 : 0;
            }
        }, at.x, at.y, at.z, SkillsConfig.MORTAR_POWER.get().floatValue(), false, Level.ExplosionInteraction.NONE);
        discard();
    }

    /** Motes rush in from all around. */
    private void swirl() {
        for (int i = 0; i < 6; i++) {
            Vec3 from = position().offsetRandom(random, (float) PULL * 1.6f), way = position().subtract(from).scale(0.12);
            ArcanaParticles.mote(level(), from.x, from.y, from.z, way.x, way.y, way.z);
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 128 * 128;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
