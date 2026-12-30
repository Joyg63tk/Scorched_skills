package net.scorchedskills.defense;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.ArcanaParticles;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.machine.DeviceBlockEntity;
import net.scorchedskills.machine.PowerPriority;
import net.scorchedskills.weapon.MortarShell;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/** Shoots at most one incoming rocket, grenade or fireball per second out of the air. */
public class InterceptorBlockEntity extends DeviceBlockEntity {
    public static final TagKey<EntityType<?>> INTERCEPTABLE = TagKey.create(Registries.ENTITY_TYPE, ScorchedSkills.id("interceptable"));
    private static final int SHOT_TICKS = 20;
    /** How long clients see a shot. */
    public static final int FLASH_TICKS = 5;
    /** From the middle of the block to its head. */
    public static final double HEAD = 0.1;
    /** From the middle of the block to where its shots start, just outside. */
    private static final double MUZZLE = 0.55;

    @Nullable
    private UUID owner;
    private int cooldown;
    private int shots;
    /** Where the last shot went, in the world. */
    private Vec3 target = Vec3.ZERO;
    /** On clients: when it last fired, by its clock. */
    private long flash = Long.MIN_VALUE / 2;
    private boolean loaded;

    public InterceptorBlockEntity(BlockPos pos, BlockState state) {
        super(DefenseContent.INTERCEPTOR_ENTITY.get(), pos, state, PowerPriority.DEFENSE);
    }

    public void setOwner(UUID owner) {
        this.owner = owner;
        setChanged();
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

    @Override
    protected void serverTick(Level level) {
        if (cooldown > 0) cooldown--;
        float cost = SkillsConfig.INTERCEPTOR_SOURCE.get().floatValue();
        if (level.getGameTime() % WORK_TICKS == 0) {
            // While it reloads, its core is still busy with the last shot.
            if (level.hasNeighborSignal(worldPosition)) status = Status.STOPPED;
            else if (cooldown == 0) status = power.canDraw(level, worldPosition, cost, SHOT_TICKS) ? Status.READY : Status.NO_ARCANA;
            BlockState state = getBlockState();
            if (state.getValue(InterceptorBlock.LIT) != isOn()) level.setBlock(worldPosition, state.setValue(InterceptorBlock.LIT, isOn()), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        if (status != Status.READY || cooldown > 0) return;
        Vec3 muzzle = Vehicles.toWorld(level, Vec3.atCenterOf(worldPosition).add(Vec3.atLowerCornerOf(getBlockState().getValue(InterceptorBlock.FACING).getNormal()).scale(MUZZLE)));
        Entity shot = incoming(level, muzzle);
        if (shot != null && power.drawAll(level, worldPosition, cost, SHOT_TICKS, core -> true)) shootDown((ServerLevel) level, muzzle, shot);
    }

    /** The closest one that comes nearer and is in sight. */
    @Nullable
    private Entity incoming(Level level, Vec3 muzzle) {
        double range = SkillsConfig.INTERCEPTOR_RANGE.get();
        Entity closest = null;
        for (Entity shot : level.getEntities((Entity) null, new AABB(muzzle, muzzle).inflate(range), e -> e.getType().is(INTERCEPTABLE) && e.isAlive())) {
            Vec3 way = muzzle.subtract(shot.position());
            if (way.length() > range || way.dot(shot.getDeltaMovement()) <= 0 || isFriendly(level, shot)) continue;
            if (closest != null && closest.distanceToSqr(muzzle) <= way.lengthSqr()) continue;
            if (level.clip(new ClipContext(muzzle, shot.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty())).getType() == HitResult.Type.MISS) closest = shot;
        }
        return closest;
    }

    private boolean isFriendly(Level level, Entity shot) {
        if (owner == null) return false;
        if (shot instanceof MortarShell shell && owner.equals(shell.crew().owner())) return true;
        if (!(ScorchedGunsCompat.shooterOf(shot) instanceof Player shooter)) return false;
        if (shooter.getUUID().equals(owner)) return true;
        Player placer = level.getPlayerByUUID(owner);
        return placer != null && shooter.isAlliedTo(placer);
    }

    private void shootDown(ServerLevel level, Vec3 muzzle, Entity shot) {
        target = shot.getBoundingBox().getCenter();
        shots++;
        cooldown = SHOT_TICKS;
        shot.discard();
        level.sendParticles(ParticleTypes.EXPLOSION, target.x, target.y, target.z, 1, 0, 0, 0, 0);
        level.sendParticles(ArcanaParticles.MOTE.get(), target.x, target.y, target.z, 12, 0.2, 0.2, 0.2, 0.08);
        level.playSound(null, target.x, target.y, target.z, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.BLOCKS, 1.5f, 0.8f);
        level.playSound(null, muzzle.x, muzzle.y, muzzle.z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.BLOCKS, 1.5f, 1.6f);
    }

    @Override
    protected int extra() {
        return shots;
    }

    @Override
    public List<Component> describe() {
        return List.of(statusLine());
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
        int before = shots;
        shots = tag.getInt("shots");
        target = new Vec3(tag.getDouble("target_x"), tag.getDouble("target_y"), tag.getDouble("target_z"));
        if (level != null && level.isClientSide && loaded && shots != before) flash = clock();
        loaded = true;
    }
}
