package net.scorchedskills.weapon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;
import net.scorchedskills.core.Vehicles;

import java.util.List;
import java.util.UUID;

/**
 * What a gunner sits on, at a Fire Control. On a vehicle it stays with the vehicle's blocks, far away, while its rider
 * appears in the world. The rider's view turns with the vehicle.
 */
public class GunnerSeat extends Entity {
    /** Above the bottom of its block, so that the rider's legs rest on the seat. */
    static final double HEIGHT = 0.15;
    private static final double SIGHT = 128;
    /** How often the view may pass through parts of the gunner's own vehicle, and how far it goes on each time. */
    private static final int OWN_BLOCKS = 48;
    private static final double SKIP = 0.4;
    private static final int LEAVE_TICKS = 5;

    /** Whether the gunner holds the trigger. Only the server knows. */
    private boolean firing;
    @Nullable
    private Vec3 target;
    private long lookedAt = Long.MIN_VALUE;

    public GunnerSeat(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Nullable
    public Player gunner() {
        return getFirstPassenger() instanceof Player player ? player : null;
    }

    public boolean isFiring() {
        return firing && gunner() != null;
    }

    public void setFiring(boolean firing) {
        this.firing = firing;
    }

    /** Where in the world the gunner looks. The same on the server and on clients, apart from what they don't know yet. */
    @Nullable
    public Vec3 target() {
        Player gunner = gunner();
        if (gunner == null) return null;
        if (lookedAt != level().getGameTime() || target == null) {
            lookedAt = level().getGameTime();
            target = look(gunner);
        }
        return target;
    }

    private Vec3 look(Player gunner) {
        Vec3 eye = gunner.position().add(0, gunner.getEyeHeight(), 0);
        Vec3 ahead = Vec3.directionFromRotation(gunner.getViewXRot(1), gunner.getViewYRot(1));
        Vec3 way = Vehicles.toWorld(level(), position().add(ahead)).subtract(Vehicles.toWorld(level(), position())).normalize();
        Vec3 end = eye.add(way.scale(SIGHT)), from = eye;
        UUID vehicle = Vehicles.at(level(), blockPosition());
        for (int i = 0; i < OWN_BLOCKS; i++) {
            BlockHitResult hit = level().clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (hit.getType() == HitResult.Type.MISS) break;
            Vec3 at = Vehicles.toWorld(level(), hit.getLocation());
            boolean own = vehicle != null ? vehicle.equals(Vehicles.at(level(), hit.getBlockPos())) : hit.getBlockPos().equals(blockPosition());
            if (!own) {
                end = at;
                break;
            }
            from = at.add(way.scale(SKIP));
        }
        List<Entity> seen = WeaponShots.targets(level(), new Crew(vehicle, null, gunner), eye, end);
        return seen.isEmpty() ? end : eye.add(way.scale(WeaponShots.distance(seen.getFirst(), eye, end)));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (tickCount > LEAVE_TICKS && gunner() == null || !(level().getBlockState(blockPosition()).getBlock() instanceof FireControlBlock)) discard();
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return passenger instanceof Player && getPassengers().isEmpty();
    }

    /** Gunners start out looking ahead. */
    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        passenger.setYRot(getYRot());
        passenger.setXRot(0);
        if (passenger instanceof LivingEntity living) living.setYHeadRot(getYRot());
    }

    /** On top of the seat. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return super.getDismountLocationForPassenger(passenger).add(0, 0.5, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
