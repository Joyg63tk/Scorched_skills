package net.scorchedskills.weapon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.defense.VeilBlockEntity;
import net.scorchedskills.machine.DeviceBlockEntity;
import net.scorchedskills.machine.PowerPriority;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * What mounted weapons share: aiming and the trigger. A gunner at a Fire Control aims and fires them. Without one they
 * point straight ahead and fire on a redstone signal. Of a weapon made of several blocks, one does all the work.
 * Directions are those of the vehicle's blocks, and clients work out by themselves where a weapon points.
 */
public abstract class WeaponBlockEntity extends DeviceBlockEntity {
    /** Weapons that tick, on the server. */
    private static final Set<WeaponBlockEntity> WEAPONS = new HashSet<>();
    private static final int LOOK_TICKS = 5;
    private static final int NOBODY = -1;

    @Nullable
    private UUID owner;
    /** The id of its gunner's seat. */
    private int seat = NOBODY;
    @Nullable
    private Vec3 aim, lastAim;
    private int shots;
    /** Where the last shot went, in the world. */
    private Vec3 target = Vec3.ZERO;
    /** On clients: when it last fired, by its clock. */
    private long flash = Long.MIN_VALUE / 2;
    private boolean loaded;
    /** Only in ponder scenes, which have no gunner: where it aims instead of straight ahead. */
    @Nullable
    private Vec3 posed;

    protected WeaponBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, PowerPriority.WEAPONS);
    }

    static void forgetAll() {
        WEAPONS.clear();
    }

    /** Weapons that this Fire Control reaches. */
    static List<WeaponBlockEntity> reachedBy(FireControlBlockEntity station) {
        return WEAPONS.stream().filter(station::reaches).toList();
    }

    void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
    }

    // What kinds of weapons differ in

    /** Puts its blocks together, or lets go when one is gone. Returns whether the weapon is whole. */
    protected boolean join(Level level) {
        return true;
    }

    protected boolean isWhole() {
        return true;
    }

    /** The block that does the work for the whole weapon, or itself. */
    protected WeaponBlockEntity main() {
        return this;
    }

    /** Every block of the weapon. */
    protected List<BlockPos> blocks() {
        return List.of(worldPosition);
    }

    /** What the weapon turns around. */
    public abstract Vec3 pivot();

    /** Straight ahead. */
    protected abstract Vec3 rest();

    /** From the pivot to the end of the barrel. */
    protected abstract double muzzle();

    /** How far it turns in a tick, in radians. */
    protected abstract double turnSpeed();

    /** The closest it can get to this direction. */
    protected abstract Vec3 limit(Vec3 direction);

    /** The direction in which it hits this point in the world. */
    protected Vec3 directionTo(Level level, Vec3 target) {
        return Vehicles.toVehicle(level, worldPosition, target).subtract(pivot()).normalize();
    }

    /** Every tick on the server, if the weapon is whole. */
    protected abstract void work(Level level);

    // Aiming

    /** Where it points now. */
    public Vec3 aim() {
        return aim == null ? rest() : aim;
    }

    public Vec3 aim(float partialTick) {
        return lastAim == null ? aim() : lastAim.lerp(aim(), partialTick).normalize();
    }

    private void turn(Level level) {
        lastAim = aim();
        GunnerSeat gunner = gunnerSeat(level);
        Vec3 goal = gunner == null ? posed : gunner.target();
        aim = limit(towards(aim(), goal == null ? rest() : limit(directionTo(level, goal)), turnSpeed()));
    }

    /** Turns one direction toward another by at most this angle. */
    static Vec3 towards(Vec3 from, Vec3 to, double angle) {
        double cos = Mth.clamp(from.dot(to), -1, 1);
        if (Math.acos(cos) <= angle) return to;
        Vec3 side = to.subtract(from.scale(cos));
        if (side.lengthSqr() < 1e-6) side = from.cross(Math.abs(from.y) < 0.9 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0));
        return from.scale(Math.cos(angle)).add(side.normalize().scale(Math.sin(angle))).normalize();
    }

    /** The closest direction that is at most this angle away from another one. */
    static Vec3 within(Vec3 direction, Vec3 center, double angle) {
        return towards(center, direction, angle);
    }

    static Vec3 of(Direction direction) {
        return Vec3.atLowerCornerOf(direction.getNormal());
    }

    protected Vec3 worldPivot(Level level) {
        return Vehicles.toWorld(level, pivot());
    }

    /** Where it points in the world. */
    protected Vec3 worldAim(Level level) {
        return Vehicles.toWorld(level, pivot().add(aim())).subtract(worldPivot(level)).normalize();
    }

    protected Vec3 worldMuzzle(Level level) {
        return Vehicles.toWorld(level, pivot().add(aim().scale(muzzle())));
    }

    @Nullable
    private GunnerSeat gunnerSeat(Level level) {
        return seat != NOBODY && level.getEntity(seat) instanceof GunnerSeat there && there.gunner() != null ? there : null;
    }

    // Shooting

    protected boolean isTriggered(Level level) {
        GunnerSeat gunner = gunnerSeat(level);
        if (gunner != null) return gunner.isFiring();
        for (BlockPos pos : blocks()) if (level.hasNeighborSignal(pos)) return true;
        return false;
    }

    protected Crew crew(Level level) {
        GunnerSeat gunner = gunnerSeat(level);
        return new Crew(Vehicles.at(level, worldPosition), owner, gunner == null ? null : gunner.gunner());
    }

    /** Remembers a shot for clients, and gives a veiled vehicle away. */
    protected void fired(Level level, Vec3 target) {
        shots++;
        this.target = target;
        VeilBlockEntity.firedFrom(level, worldPosition);
    }

    protected void sound(Level level, SoundEvent sound, float volume, float pitch) {
        Vec3 at = worldPivot(level);
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch);
    }

    @Override
    protected void serverTick(Level level) {
        boolean whole = level.getGameTime() % WORK_TICKS == 0 ? join(level) : isWhole();
        if (!whole || main() != this) {
            WEAPONS.remove(this);
            seat = NOBODY;
            status = whole ? Status.READY : Status.INCOMPLETE;
            return;
        }
        WEAPONS.add(this);
        if (level.getGameTime() % LOOK_TICKS == 0 || seat != NOBODY && gunnerSeat(level) == null) {
            GunnerSeat found = FireControlBlockEntity.seatFor(this);
            seat = found == null ? NOBODY : found.getId();
        }
        turn(level);
        work(level);
    }

    // Clients

    @Override
    protected boolean isTurning() {
        return status == Status.CHARGING || status == Status.FIRING;
    }

    @Override
    protected void clientTick(Level level) {
        super.clientTick(level);
        turn(level);
    }

    public int shots() {
        return shots;
    }

    public Vec3 target() {
        return target;
    }

    /** On clients: ticks since it last fired. */
    public float sinceShot(float partialTick) {
        return clock() - flash + partialTick;
    }

    /** Each kind needs other blocks to be whole. */
    @Override
    protected Component statusLine() {
        if (status != Status.INCOMPLETE) return super.statusLine();
        return Component.translatable("gui.scorched_skills.weapon.incomplete." + BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).getPath());
    }

    /** What its gunner reads about it. */
    Component report() {
        return Component.translatable("gui.scorched_skills.weapon.report", getBlockState().getBlock().getName(), statusLine());
    }

    @Override
    public List<Component> describe() {
        return List.of(main().statusLine());
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        WEAPONS.remove(this);
    }

    @Override
    protected int extra() {
        return 31 * shots + seat;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (owner != null) tag.putUUID("owner", owner);
        tag.putInt("shots", shots);
        tag.putDouble("target_x", target.x);
        tag.putDouble("target_y", target.y);
        tag.putDouble("target_z", target.z);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        owner = tag.hasUUID("owner") ? tag.getUUID("owner") : null;
        seat = tag.contains("seat") ? tag.getInt("seat") : NOBODY;
        int before = shots;
        shots = tag.getInt("shots");
        target = new Vec3(tag.getDouble("target_x"), tag.getDouble("target_y"), tag.getDouble("target_z"));
        if (level != null && level.isClientSide && loaded && shots != before) flash = clock();
        loaded = true;
        posed = tag.contains("posed_x") ? new Vec3(tag.getDouble("posed_x"), tag.getDouble("posed_y"), tag.getDouble("posed_z")) : null;
    }

    /** The seat's id means nothing once the game was closed, so only clients get it. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        tag.putInt("seat", seat);
        return tag;
    }
}
