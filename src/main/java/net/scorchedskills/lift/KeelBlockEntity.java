package net.scorchedskills.lift;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.lift.KeelBlock.Part;

import java.util.ArrayList;
import java.util.List;

/** Every block of a Lift Keel has one, but only the middle block of three does the work. */
public class KeelBlockEntity extends LiftBlockEntity {
    /** How long it lets the vehicle down slowly after its power fails. */
    public static final int RESERVE_TICKS = 100;

    /** Where it holds the vehicle: the height of the vehicle's center of mass. NaN means where it is now. */
    private double target = Double.NaN;
    /** From -1, down, to 1, up. */
    private float command;
    private int reserve;
    /** Whether a signal raised the vehicle in the last physics step. */
    private boolean climbing;

    public KeelBlockEntity(BlockPos pos, BlockState state) {
        super(LiftContent.KEEL_ENTITY.get(), pos, state);
    }

    private Part part() {
        return getBlockState().getValue(KeelBlock.PART);
    }

    @Override
    public float capacity() {
        return SkillsConfig.KEEL_CAPACITY.get().floatValue();
    }

    @Override
    public boolean isPushing() {
        return part() == Part.MIDDLE && (isHolding() || status == Status.SINKING);
    }

    /** Whether it is powered. If not, it can only slow the fall. */
    public boolean isHolding() {
        return status == Status.WORKING || status == Status.TOO_HEAVY;
    }

    @Override
    protected boolean isInUse() {
        return part() == Part.MIDDLE && level != null && !level.hasNeighborSignal(worldPosition);
    }

    public double target() {
        return target;
    }

    public boolean isClimbing() {
        return climbing;
    }

    public void setTarget(double target, boolean climbing) {
        this.target = target;
        this.climbing = climbing;
    }

    public float command() {
        return command;
    }

    @Override
    protected void work(Level level) {
        if (!join(level)) {
            status = Status.INCOMPLETE;
            target = Double.NaN;
            load = 0f;
            return;
        }
        if (part() != Part.MIDDLE) return;
        load = share(level);
        if (load <= 0) {
            status = Status.NO_VEHICLE;
            target = Double.NaN;
            reserve = RESERVE_TICKS;
            return;
        }
        Direction front = getBlockState().getValue(KeelBlock.FACING);
        command = (level.getBestNeighborSignal(worldPosition.relative(front)) - level.getBestNeighborSignal(worldPosition.relative(front.getOpposite()))) / 15f;
        boolean stopped = level.hasNeighborSignal(worldPosition), wasHolding = isHolding();
        float cost = Math.min(load, capacity()) / SkillsConfig.KEEL_WEIGHT_PER_ARCANA.get().floatValue() * WORK_TICKS / 20f;
        if (!stopped && power.drawAll(level, worldPosition, cost, WORK_TICKS, core -> true)) {
            if (!wasHolding) target = Double.NaN;
            reserve = Math.min(RESERVE_TICKS, reserve + WORK_TICKS);
            status = load > capacity() ? Status.TOO_HEAVY : Status.WORKING;
            return;
        }
        reserve = Math.max(0, reserve - WORK_TICKS);
        status = reserve > 0 ? Status.SINKING : stopped ? Status.STOPPED : Status.NO_ARCANA;
    }

    /**
     * Joins itself in the middle of three loose blocks in a row, and lets go when one of the three is gone. Returns
     * whether it is part of a whole keel.
     */
    private boolean join(Level level) {
        BlockState state = getBlockState();
        Direction facing = state.getValue(KeelBlock.FACING);
        BlockPos front = worldPosition.relative(facing), back = worldPosition.relative(facing.getOpposite());
        if (!level.isLoaded(front) || !level.isLoaded(back)) return part() != Part.NONE;
        switch (part()) {
            case NONE -> {
                if (!isLoose(level, front, facing) || !isLoose(level, back, facing)) return false;
                level.setBlockAndUpdate(worldPosition, state.setValue(KeelBlock.PART, Part.MIDDLE));
                level.setBlockAndUpdate(front, level.getBlockState(front).setValue(KeelBlock.PART, Part.FRONT).setValue(KeelBlock.FACING, facing));
                level.setBlockAndUpdate(back, level.getBlockState(back).setValue(KeelBlock.PART, Part.BACK).setValue(KeelBlock.FACING, facing));
                return true;
            }
            case MIDDLE -> {
                if (is(level, front, Part.FRONT, facing) && is(level, back, Part.BACK, facing)) return true;
            }
            case FRONT -> {
                if (is(level, back, Part.MIDDLE, facing)) return true;
            }
            case BACK -> {
                if (is(level, front, Part.MIDDLE, facing)) return true;
            }
        }
        level.setBlockAndUpdate(worldPosition, state.setValue(KeelBlock.PART, Part.NONE));
        return false;
    }

    /** They may have been placed from either end. */
    private static boolean isLoose(Level level, BlockPos pos, Direction facing) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof KeelBlock && state.getValue(KeelBlock.PART) == Part.NONE && state.getValue(KeelBlock.FACING).getAxis() == facing.getAxis();
    }

    private static boolean is(Level level, BlockPos pos, Part part, Direction facing) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof KeelBlock && state.getValue(KeelBlock.PART) == part && state.getValue(KeelBlock.FACING) == facing;
    }

    /** The middle block of the keel this one is part of, or itself. */
    private KeelBlockEntity middle() {
        BlockPos pos = switch (part()) {
            case FRONT -> worldPosition.relative(getBlockState().getValue(KeelBlock.FACING).getOpposite());
            case BACK -> worldPosition.relative(getBlockState().getValue(KeelBlock.FACING));
            default -> worldPosition;
        };
        return level != null && level.getBlockEntity(pos) instanceof KeelBlockEntity keel ? keel : this;
    }

    @Override
    protected int extra() {
        return Double.isNaN(target) ? 0 : Mth.floor(target);
    }

    @Override
    public List<Component> describe() {
        KeelBlockEntity keel = middle();
        List<Component> lines = new ArrayList<>();
        lines.add(keel.statusLine());
        if (keel.load > 0) lines.add(keel.loadLine());
        if (keel.isHolding() && !Double.isNaN(keel.target)) lines.add(Component.translatable("gui.scorched_skills.lift.height", Mth.floor(keel.target)));
        return lines;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (!Double.isNaN(target)) tag.putDouble("target", target);
        tag.putInt("reserve", reserve);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        target = tag.contains("target") ? tag.getDouble("target") : Double.NaN;
        reserve = tag.getInt("reserve");
    }
}
