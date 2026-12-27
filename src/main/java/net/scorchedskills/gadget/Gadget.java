package net.scorchedskills.gadget;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.core.Vehicles;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Something an active talent sets down on a block for a short time. It remembers the block and not a place in the world,
 * so it goes along when that block is part of a vehicle.
 */
public abstract class Gadget extends Entity {
    /** Where a gadget sits: a point on a block's face, in the coordinates of the vehicle if the block is part of one. */
    public record Spot(BlockPos block, Vec3 at, Direction face) {}

    private static final EntityDataAccessor<BlockPos> BLOCK = SynchedEntityData.defineId(Gadget.class, EntityDataSerializers.BLOCK_POS);
    /** From the block's corner. World coordinates would not fit in floats, since vehicles are kept far away. */
    private static final EntityDataAccessor<Vector3f> OFFSET = SynchedEntityData.defineId(Gadget.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Direction> FACING = SynchedEntityData.defineId(Gadget.class, EntityDataSerializers.DIRECTION);

    @Nullable
    protected Player owner;
    protected int life;

    protected Gadget(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** Adds it to the world. "facing" is seen from the vehicle, if it is on one. */
    protected void place(ServerLevel level, Player owner, Spot spot, Direction facing, int life) {
        this.owner = owner;
        this.life = life;
        entityData.set(BLOCK, spot.block());
        entityData.set(OFFSET, spot.at().subtract(Vec3.atLowerCornerOf(spot.block())).toVector3f());
        entityData.set(FACING, facing);
        follow();
        level.addFreshEntity(this);
    }

    /** What the player looks at within reach. Only the tops of blocks count if it has to stand. */
    @Nullable
    static Spot aimedAt(Player player, double range, boolean standing) {
        Vec3 eyes = player.getEyePosition();
        Spot spot = clip(player, eyes, eyes.add(player.getLookAngle().scale(range)));
        return spot == null || standing && spot.face() != Direction.UP ? null : spot;
    }

    /** The ground below a point. */
    @Nullable
    static Spot below(Player player, Vec3 from, double depth) {
        Spot spot = clip(player, from, from.subtract(0, depth, 0));
        return spot == null || spot.face() != Direction.UP ? null : spot;
    }

    @Nullable
    private static Spot clip(Player player, Vec3 from, Vec3 to) {
        Level level = player.level();
        BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.MISS || hit.isInside()) return null;
        BlockPos block = hit.getBlockPos();
        Vec3 at = hit.getLocation();
        // The block of a vehicle is in the vehicle's coordinates, but the point may still be in the world's.
        if (at.distanceToSqr(Vec3.atCenterOf(block)) > 9) at = Vehicles.toVehicle(level, block, at);
        return new Spot(block, at, hit.getDirection());
    }

    /** A direction in the world as the closest one of the four on the vehicle that holds this block. */
    static Direction facingOn(Level level, Spot spot, Vec3 direction) {
        Vec3 world = Vehicles.toWorld(level, spot.at());
        Vec3 local = Vehicles.toVehicle(level, spot.block(), world.add(direction)).subtract(Vehicles.toVehicle(level, spot.block(), world));
        return Direction.getNearest(local.x, 0, local.z);
    }

    private Vec3 anchor() {
        Vector3f offset = entityData.get(OFFSET);
        return Vec3.atLowerCornerOf(entityData.get(BLOCK)).add(offset.x, offset.y, offset.z);
    }

    protected Direction facing() {
        return entityData.get(FACING);
    }

    /** The way it faces in the world, which turns with its vehicle. */
    public Vec3 worldFacing() {
        Vec3 at = anchor();
        return Vehicles.toWorld(level(), at.add(Vec3.atLowerCornerOf(facing().getNormal()))).subtract(Vehicles.toWorld(level(), at)).normalize();
    }

    protected boolean onVehicle() {
        return Vehicles.at(level(), entityData.get(BLOCK)) != null;
    }

    private void follow() {
        Vec3 at = Vehicles.toWorld(level(), anchor());
        setPos(at.x, at.y, at.z);
    }

    @Override
    public void tick() {
        if (level() instanceof ServerLevel level) {
            // One without an owner, such as from /summon, has nothing to do.
            if (owner == null || owner.isRemoved() || owner.level() != level || --life <= 0
                    || level.getBlockState(entityData.get(BLOCK)).isAir()) {
                if (owner != null) expire(level);
                discard();
                return;
            }
            follow();
            work(level);
        } else if (!entityData.get(BLOCK).equals(BlockPos.ZERO)) {
            // The client works out the place by itself, so that it does not trail behind a moving vehicle.
            follow();
        }
    }

    /** Every tick on the server while it is there. */
    protected abstract void work(ServerLevel level);

    /** Its time is up or its block is gone. */
    protected abstract void expire(ServerLevel level);

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        setRot(yRot, xRot);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(BLOCK, BlockPos.ZERO);
        builder.define(OFFSET, new Vector3f());
        builder.define(FACING, Direction.NORTH);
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
