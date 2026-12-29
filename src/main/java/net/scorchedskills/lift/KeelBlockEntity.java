package net.scorchedskills.lift;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.lift.KeelBlock.Part;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Every block of a Lift Keel has one, but only the front block of a row does the work. */
public class KeelBlockEntity extends LiftBlockEntity {
    /** How long it lets the vehicle down slowly after its power or its signal is gone. */
    public static final int RESERVE_TICKS = 100;
    /** The longest keel. A longer row makes several. */
    public static final int MAX_LENGTH = 25;
    /** What counts as the sea level of worlds that have no sea, like the End. */
    private static final int USUAL_SEA_LEVEL = 63;

    /** Blocks in the row, 0 while there are too few. */
    private int length;
    /** The strongest redstone signal at any of its blocks. */
    private int signal;
    /** The heights that all keels of the vehicle together bring it to now, and with a full signal at each, in the world. */
    private double target, highest;
    private int reserve = RESERVE_TICKS;

    public KeelBlockEntity(BlockPos pos, BlockState state) {
        super(LiftContent.KEEL_ENTITY.get(), pos, state);
    }

    private Part part() {
        return getBlockState().getValue(KeelBlock.PART);
    }

    @Override
    public float capacity() {
        return SkillsConfig.KEEL_CAPACITY.get().floatValue() * length;
    }

    @Override
    public boolean isPushing() {
        return part() == Part.FRONT && (isHolding() || reserve > 0 && (status == Status.SINKING || status == Status.NO_SIGNAL));
    }

    /** Whether it has power and a signal. If not, it can only slow the fall. */
    public boolean isHolding() {
        return status == Status.WORKING || status == Status.TOO_HEAVY;
    }

    @Override
    protected boolean isInUse() {
        return part() == Part.FRONT && signal > 0;
    }

    public int length() {
        return length;
    }

    public double target() {
        return target;
    }

    public double highest() {
        return highest;
    }

    /** Blocks above sea level that it adds to the height of its vehicle with this signal. */
    private double rise(int signal) {
        return length * SkillsConfig.KEEL_HEIGHT.get() * signal / 15;
    }

    /** What it adds now. */
    public double rise() {
        return isHolding() ? rise(signal) : 0;
    }

    /** The middle of the whole keel, in the vehicle's own blocks. */
    public Vec3 center() {
        Direction back = getBlockState().getValue(KeelBlock.FACING).getOpposite();
        return Vec3.atCenterOf(worldPosition).relative(back, (length - 1) / 2.0);
    }

    @Override
    protected void work(Level level) {
        if (!join(level)) {
            status = Status.INCOMPLETE;
            length = 0;
            load = 0f;
            return;
        }
        if (part() != Part.FRONT) return;
        length = KeelBlock.length(level, worldPosition, getBlockState());
        signal = 0;
        Direction back = getBlockState().getValue(KeelBlock.FACING).getOpposite();
        for (int i = 0; i < length; i++) signal = Math.max(signal, level.getBestNeighborSignal(worldPosition.relative(back, i)));
        List<LiftBlockEntity> rows = aboard(level);
        // Every block carries the same, whichever row it is in, and every block that helps makes the vehicle cost more.
        int blocks = 0;
        for (LiftBlockEntity lift : rows) if (lift instanceof KeelBlockEntity row && (row == this || row.isInUse())) blocks += row.length;
        load = VehiclePhysics.weight(level, worldPosition) * length / blocks;
        status = power(level, blocks);
        target = highest = seaLevel(level);
        for (LiftBlockEntity lift : rows) {
            if (!(lift instanceof KeelBlockEntity row) || row.part() != Part.FRONT) continue;
            target += row.rise();
            highest += row.rise(15);
        }
    }

    /** Arcana it uses while so many keel blocks help on its vehicle. The config gives the cost of the shortest keel. */
    public double costPerSecond(int blocks) {
        return Math.min(load, capacity()) / SkillsConfig.KEEL_WEIGHT_PER_ARCANA.get() * blocks / KeelBlock.MIN_LENGTH;
    }

    private Status power(Level level, int blocks) {
        if (load <= 0) {
            reserve = RESERVE_TICKS;
            return Status.NO_VEHICLE;
        }
        if (signal > 0 && power.drawAll(level, worldPosition, (float) costPerSecond(blocks) * WORK_TICKS / 20, WORK_TICKS, core -> true)) {
            reserve = Math.min(RESERVE_TICKS, reserve + WORK_TICKS);
            return load > capacity() ? Status.TOO_HEAVY : Status.WORKING;
        }
        reserve = Math.max(0, reserve - WORK_TICKS);
        return signal == 0 ? Status.NO_SIGNAL : reserve > 0 ? Status.SINKING : Status.NO_ARCANA;
    }

    public static int seaLevel(Level level) {
        int sea = level instanceof ServerLevel server ? server.getChunkSource().getGenerator().getSeaLevel() : USUAL_SEA_LEVEL;
        return sea <= level.getMinBuildHeight() ? USUAL_SEA_LEVEL : sea;
    }

    /**
     * Takes its place in the row of keel blocks it is in, or none if the row is too short. All blocks of a row come to the
     * same result by themselves. Returns whether it is part of a keel.
     */
    private boolean join(Level level) {
        BlockState state = getBlockState();
        Direction.Axis axis = state.getValue(KeelBlock.FACING).getAxis();
        BlockPos first = end(level, Direction.fromAxisAndDirection(axis, Direction.AxisDirection.NEGATIVE));
        BlockPos last = end(level, Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE));
        if (first == null || last == null) return part() != Part.NONE;
        int index = worldPosition.get(axis) - first.get(axis), row = last.get(axis) - first.get(axis) + 1;
        int start = index / MAX_LENGTH * MAX_LENGTH, blocks = Math.min(MAX_LENGTH, row - start);
        BlockState joined = state.setValue(KeelBlock.PART, Part.NONE);
        if (blocks >= KeelBlock.MIN_LENGTH) {
            // They may have been placed from either end.
            Direction facing = level.getBlockState(first).getValue(KeelBlock.FACING);
            int fromFront = facing.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? index - start : start + blocks - 1 - index;
            joined = state.setValue(KeelBlock.FACING, facing).setValue(KeelBlock.PART, fromFront == 0 ? Part.FRONT : fromFront == blocks - 1 ? Part.BACK : Part.MIDDLE);
        }
        if (joined != state) level.setBlockAndUpdate(worldPosition, joined);
        return joined.getValue(KeelBlock.PART) != Part.NONE;
    }

    /** The last keel block in this direction that lies along the same line. Null if that is not loaded. */
    @Nullable
    private BlockPos end(Level level, Direction direction) {
        BlockPos pos = worldPosition;
        while (true) {
            BlockPos next = pos.relative(direction);
            if (!level.isLoaded(next)) return null;
            BlockState state = level.getBlockState(next);
            if (!(state.getBlock() instanceof KeelBlock) || state.getValue(KeelBlock.FACING).getAxis() != direction.getAxis()) return pos;
            pos = next;
        }
    }

    /** The front block of the keel this one is part of, or itself. */
    private KeelBlockEntity front() {
        if (level == null || part() == Part.NONE) return this;
        Direction facing = getBlockState().getValue(KeelBlock.FACING);
        for (int i = 0; i < MAX_LENGTH; i++) {
            if (!(level.getBlockEntity(worldPosition.relative(facing, i)) instanceof KeelBlockEntity keel)) break;
            if (keel.part() == Part.FRONT) return keel;
        }
        return this;
    }

    @Override
    protected int extra() {
        return 31 * (31 * (31 * signal + length) + Mth.floor(highest)) + Mth.floor(target);
    }

    @Override
    public List<Component> describe() {
        KeelBlockEntity keel = front();
        List<Component> lines = new ArrayList<>();
        lines.add(keel.statusLine());
        if (keel.load > 0) lines.add(keel.loadLine());
        if (keel.length > 0) {
            lines.add(keel.isHolding() ? Component.translatable("gui.scorched_skills.lift.height", Mth.floor(keel.target), Mth.floor(keel.highest))
                    : Component.translatable("gui.scorched_skills.lift.highest", Mth.floor(keel.highest)));
        }
        return lines;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("length", length);
        tag.putInt("signal", signal);
        tag.putDouble("target", target);
        tag.putDouble("highest", highest);
        tag.putInt("reserve", reserve);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        length = tag.getInt("length");
        signal = tag.getInt("signal");
        target = tag.getDouble("target");
        highest = tag.getDouble("highest");
        // Keels from before they had a length held without a signal. This lets their vehicles down slowly.
        reserve = tag.contains("length") ? tag.getInt("reserve") : RESERVE_TICKS;
    }
}
