package net.scorchedskills.defense;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.machine.DeviceBlockEntity;
import net.scorchedskills.machine.PowerPriority;
import net.scorchedskills.defense.BarrierBlock.Part;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;

/** Every block of a Barrier Projector has one, but only the middle block of three holds up the wall. */
public class BarrierBlockEntity extends DeviceBlockEntity {
    /** Half the width and height of the wall. */
    public static final double HALF = 4.5;
    /** From the middle of the projector to its wall. */
    public static final double DISTANCE = 2;
    /** After a hit, it recovers no health for this long. */
    private static final int CALM_TICKS = 60;
    /** The share of its health it comes back with after it broke. */
    private static final float COMEBACK = 0.25f;
    /** How long a ripple is seen. */
    public static final int RIPPLE_TICKS = 16;
    private static final int RIPPLES = 6;

    /** Where the wall is in the world: its middle, the way it faces, and one block along its two sides. */
    record Frame(Vec3 center, Vec3 normal, Vec3 across, Vec3 up) {}

    /** On clients: a hit, in blocks from the middle of the wall, and when it was by the projector's clock. */
    public record Ripple(float across, float up, long start) {}

    private float health = -1f;
    /** Ticks until it comes back after it broke. */
    private int down;
    private long lastHit = Long.MIN_VALUE / 2;
    @Nullable
    private Frame frame, lastFrame;
    /** The last hit, for ripples on clients. */
    private int hits;
    private float hitAcross, hitUp;
    /** On clients. */
    private final Ripple[] ripples = new Ripple[RIPPLES];
    private float open, lastOpen;
    private boolean shattered;
    private boolean loaded;

    public BarrierBlockEntity(BlockPos pos, BlockState state) {
        super(DefenseContent.BARRIER_ENTITY.get(), pos, state, PowerPriority.DEFENSE);
    }

    private Part part() {
        return getBlockState().getValue(BarrierBlock.PART);
    }

    public static float maxHealth() {
        return SkillsConfig.BARRIER_HEALTH.get().floatValue();
    }

    public float health() {
        return health < 0 ? maxHealth() : Math.min(health, maxHealth());
    }

    /** Whether its wall stops shots now. */
    public boolean isUp() {
        return part() == Part.MIDDLE && isOn() && !isRemoved();
    }

    @Nullable
    Frame frame() {
        return frame;
    }

    /** Where the wall was a tick ago, for one on a moving vehicle. */
    @Nullable
    Frame lastFrame() {
        return lastFrame == null ? frame : lastFrame;
    }

    private Frame look(Level level) {
        Direction facing = getBlockState().getValue(BarrierBlock.FACING), right = BarrierBlock.left(getBlockState()).getOpposite();
        Vec3 normal = Vec3.atLowerCornerOf(facing.getNormal()), across = Vec3.atLowerCornerOf(right.getNormal());
        Vec3 center = Vec3.atCenterOf(worldPosition).add(normal.scale(DISTANCE));
        Vec3 at = Vehicles.toWorld(level, center);
        return new Frame(at, Vehicles.toWorld(level, center.add(normal)).subtract(at), Vehicles.toWorld(level, center.add(across)).subtract(at),
                Vehicles.toWorld(level, center.add(across.cross(normal))).subtract(at));
    }

    @Override
    protected void serverTick(Level level) {
        Barriers.track(this);
        if (down > 0) down--;
        if (level.getGameTime() % WORK_TICKS == 0 || status == Status.BROKEN && down == 0) work(level);
        if (!isUp()) {
            frame = lastFrame = null;
            return;
        }
        lastFrame = frame;
        frame = look(level);
    }

    private void work(Level level) {
        if (!join(level)) {
            status = Status.INCOMPLETE;
            return;
        }
        if (part() != Part.MIDDLE) return;
        boolean was = isOn();
        status = next(level);
        if (isOn() != was) sound(level, was ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.BEACON_ACTIVATE, 0.7f, 1.5f);
    }

    private Status next(Level level) {
        if (down > 0) return Status.BROKEN;
        Direction left = BarrierBlock.left(getBlockState());
        if (level.hasNeighborSignal(worldPosition) || level.hasNeighborSignal(worldPosition.relative(left)) || level.hasNeighborSignal(worldPosition.relative(left.getOpposite()))) {
            return Status.STOPPED;
        }
        float share = WORK_TICKS / 20f;
        if (health() < maxHealth() && level.getGameTime() - lastHit >= CALM_TICKS
                && power.drawAll(level, worldPosition, SkillsConfig.BARRIER_RECHARGE_ARCANA.get().floatValue() * share, WORK_TICKS, core -> true)) {
            health = Math.min(maxHealth(), health() + SkillsConfig.BARRIER_RECHARGE.get().floatValue() * share);
            return Status.RECHARGING;
        }
        return power.drawAll(level, worldPosition, SkillsConfig.BARRIER_ARCANA.get().floatValue() * share, WORK_TICKS, core -> true) ? Status.WORKING : Status.NO_ARCANA;
    }

    /** Something hit the wall here, in blocks from its middle. Even the hit that breaks it goes no further. */
    void absorb(float damage, Vec3 at, double across, double up) {
        if (level == null || !isUp()) return;
        health = Math.max(0f, health() - damage);
        lastHit = level.getGameTime();
        hits++;
        hitAcross = (float) across;
        hitUp = (float) up;
        setChanged();
        if (health > 0) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.2f, 0.7f + 0.6f * health / maxHealth());
            return;
        }
        status = Status.BROKEN;
        down = SkillsConfig.BARRIER_DOWN_SECONDS.get() * 20;
        health = maxHealth() * COMEBACK;
        frame = lastFrame = null;
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 2f, 0.6f);
        sound(level, SoundEvents.BEACON_DEACTIVATE, 1.5f, 1.8f);
    }

    private void sound(Level level, SoundEvent sound, float volume, float pitch) {
        Vec3 at = Vehicles.toWorld(level, Vec3.atCenterOf(worldPosition));
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch);
    }

    /** Joins itself in the middle of three loose blocks, and lets go when one of the three is gone. Returns whether it is part of a whole projector. */
    private boolean join(Level level) {
        BlockState state = getBlockState();
        BlockPos left = worldPosition.relative(BarrierBlock.left(state)), right = worldPosition.relative(BarrierBlock.left(state).getOpposite());
        if (!level.isLoaded(left) || !level.isLoaded(right)) return part() != Part.NONE;
        switch (part()) {
            case NONE -> {
                if (!is(level, left, Part.NONE) || !is(level, right, Part.NONE)) return false;
                level.setBlockAndUpdate(worldPosition, state.setValue(BarrierBlock.PART, Part.MIDDLE));
                level.setBlockAndUpdate(left, level.getBlockState(left).setValue(BarrierBlock.PART, Part.LEFT));
                level.setBlockAndUpdate(right, level.getBlockState(right).setValue(BarrierBlock.PART, Part.RIGHT));
                return true;
            }
            case MIDDLE -> {
                if (is(level, left, Part.LEFT) && is(level, right, Part.RIGHT)) return true;
            }
            case LEFT -> {
                if (is(level, right, Part.MIDDLE)) return true;
            }
            case RIGHT -> {
                if (is(level, left, Part.MIDDLE)) return true;
            }
        }
        level.setBlockAndUpdate(worldPosition, state.setValue(BarrierBlock.PART, Part.NONE));
        return false;
    }

    private boolean is(Level level, BlockPos pos, Part part) {
        BlockState there = level.getBlockState(pos), mine = getBlockState();
        return there.getBlock() instanceof BarrierBlock && there.getValue(BarrierBlock.PART) == part
                && there.getValue(BarrierBlock.FACING) == mine.getValue(BarrierBlock.FACING) && there.getValue(BarrierBlock.ROW) == mine.getValue(BarrierBlock.ROW);
    }

    /** The middle block of the projector this one is part of, or itself. */
    private BarrierBlockEntity middle() {
        Direction left = BarrierBlock.left(getBlockState());
        BlockPos pos = switch (part()) {
            case LEFT -> worldPosition.relative(left.getOpposite());
            case RIGHT -> worldPosition.relative(left);
            default -> worldPosition;
        };
        return level != null && level.getBlockEntity(pos) instanceof BarrierBlockEntity barrier ? barrier : this;
    }

    // Clients

    @Override
    protected void clientTick(Level level) {
        super.clientTick(level);
        lastOpen = open;
        if (status == Status.BROKEN && !shattered && open > 0.5f) shatter(level);
        shattered = status == Status.BROKEN;
        open = Mth.clamp(open + (isUp() ? 0.08f : -0.08f), 0f, 1f);
    }

    /** The wall falls to pieces. */
    private void shatter(Level level) {
        Frame wall = look(level);
        DustParticleOptions shard = new DustParticleOptions(new Vector3f(0.45f, 0.95f, 0.9f), 1.6f);
        for (int i = 0; i < 120; i++) {
            Vec3 at = wall.center().add(wall.across().scale((level.random.nextDouble() * 2 - 1) * HALF)).add(wall.up().scale((level.random.nextDouble() * 2 - 1) * HALF));
            level.addParticle(shard, at.x, at.y, at.z, 0, -0.1, 0);
        }
        open = 0.5f;
    }

    /** How far its arms are unfolded, from 0 to 1. */
    public float open(float partialTick) {
        return Mth.lerp(partialTick, lastOpen, open);
    }

    public Ripple[] ripples() {
        return ripples;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        Barriers.untrack(this);
    }

    @Override
    protected int extra() {
        return 31 * hits + Math.round(health() * 10);
    }

    @Override
    public List<Component> describe() {
        BarrierBlockEntity barrier = middle();
        if (barrier.part() != Part.MIDDLE) return List.of(barrier.statusLine());
        return List.of(barrier.statusLine(), Component.translatable("gui.scorched_skills.machine_health", (int) Math.ceil(barrier.health()), (int) maxHealth()));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("health", health());
        tag.putInt("down", down);
        tag.putInt("hits", hits);
        tag.putFloat("hit_across", hitAcross);
        tag.putFloat("hit_up", hitUp);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        health = tag.contains("health") ? tag.getFloat("health") : -1f;
        down = tag.getInt("down");
        int before = hits;
        hits = tag.getInt("hits");
        hitAcross = tag.getFloat("hit_across");
        hitUp = tag.getFloat("hit_up");
        if (level != null && level.isClientSide && loaded && hits != before) {
            ripples[Math.floorMod(hits, RIPPLES)] = new Ripple(hitAcross, hitUp, clock());
        }
        loaded = true;
    }
}
