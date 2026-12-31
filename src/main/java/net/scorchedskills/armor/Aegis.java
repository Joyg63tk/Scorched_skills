package net.scorchedskills.armor;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

/** The dome of the Bulwark Plate. It goes along with its owner; they and allies inside take less damage and heal. */
public class Aegis extends Entity {
    public static final double RADIUS = 5;
    static final double REDUCTION = 0.3;
    /** Also how long it is drawn. */
    public static final int LIFE = 120;
    private static final float HEALING = 1;

    private static final EntityDataAccessor<Integer> OWNER = SynchedEntityData.defineId(Aegis.class, EntityDataSerializers.INT);

    @Nullable
    private Player owner;

    public Aegis(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** Puts one around the player, in place of an older one. */
    static void raise(Player player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        level.getEntitiesOfClass(Aegis.class, player.getBoundingBox().inflate(RADIUS), dome -> dome.owner == player).forEach(Entity::discard);
        Aegis dome = new Aegis(ArmorContent.AEGIS.get(), level);
        dome.owner = player;
        dome.entityData.set(OWNER, player.getId());
        dome.setPos(player.position());
        level.addFreshEntity(dome);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1f, 1.5f);
    }

    /** A dome that protects this one, or null. */
    @Nullable
    static Aegis over(LivingEntity target) {
        return over(target, owner -> true);
    }

    @Nullable
    static Aegis over(LivingEntity target, Predicate<Player> owner) {
        Vec3 at = target.getBoundingBox().getCenter();
        for (Aegis dome : target.level().getEntitiesOfClass(Aegis.class, new AABB(at, at).inflate(RADIUS + 2))) {
            if (dome.owner != null && dome.covers(target) && owner.test(dome.owner)) return dome;
        }
        return null;
    }

    private boolean covers(LivingEntity target) {
        return owner != null && target.getBoundingBox().getCenter().distanceToSqr(center()) <= RADIUS * RADIUS && Paladin.protects(owner, target);
    }

    @Nullable
    Player owner() {
        return owner;
    }

    Vec3 center() {
        return position().add(0, 1, 0);
    }

    /** Its owner as the client knows them, to draw it where they are drawn. */
    @Nullable
    public Entity drawnOwner() {
        return level().getEntity(entityData.get(OWNER));
    }

    @Override
    public void tick() {
        if (!(level() instanceof ServerLevel level)) {
            Entity drawn = drawnOwner();
            if (drawn != null) setPos(drawn.position());
            return;
        }
        if (owner == null || !owner.isAlive() || owner.isRemoved() || owner.level() != level || tickCount > LIFE) {
            if (owner != null) level.playSound(null, getX(), getY(), getZ(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8f, 1.5f);
            discard();
            return;
        }
        setPos(owner.position());
        if (tickCount % 20 != 0) return;
        for (LivingEntity inside : level.getEntitiesOfClass(LivingEntity.class, new AABB(center(), center()).inflate(RADIUS + 1), e -> e.isAlive() && covers(e))) {
            Paladin.heal(owner, inside, HEALING);
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {}

    @Override
    public AABB getBoundingBoxForCulling() {
        return new AABB(center(), center()).inflate(RADIUS);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER, -1);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }
}
