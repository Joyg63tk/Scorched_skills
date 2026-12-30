package net.scorchedskills.lift;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.core.Vehicles;

import java.util.ArrayList;
import java.util.List;

/** Holds its vehicle a few blocks above the ground or water under it. */
public class SkidBlockEntity extends LiftBlockEntity {
    /** The lowest and the highest it can hover. */
    public static final float LOWEST = 1f, HIGHEST = 4f;
    private static final double MAX_TILT = 0.45;
    private static final int TILT_TICKS = 4;

    private float height = 2f;
    /** The height of the ground under it in the world, as of groundTick. NaN means there is none in reach. */
    private double ground = Double.NaN;
    private long groundTick = Long.MIN_VALUE;
    /** On clients: where the ring points, as a slope along x and z in the vehicle, and where it is turning to. */
    private double tiltX, tiltZ, lastTiltX, lastTiltZ, wantX, wantZ;

    public SkidBlockEntity(BlockPos pos, BlockState state) {
        super(LiftContent.SKID_ENTITY.get(), pos, state);
    }

    @Override
    public float capacity() {
        return SkillsConfig.SKID_CAPACITY.get().floatValue();
    }

    @Override
    public boolean isPushing() {
        return status == Status.WORKING || status == Status.TOO_HEAVY || status == Status.NO_GROUND;
    }

    @Override
    protected boolean isInUse() {
        return true;
    }

    /** Blocks it wants between itself and the ground. */
    public float height() {
        return height;
    }

    public double ground() {
        return ground;
    }

    /** The ground is only looked for once per tick, though physics runs more often. */
    public boolean isGroundOld(long now) {
        return groundTick != now;
    }

    public void setGround(double ground, long now) {
        this.ground = ground;
        groundTick = now;
    }

    @Override
    protected void work(Level level) {
        load = share(level);
        int signal = level.getBestNeighborSignal(worldPosition);
        height = signal == 0 ? SkillsConfig.SKID_HEIGHT.get().floatValue() : LOWEST + (HIGHEST - LOWEST) * (signal - 1) / 14f;
        float cost = SkillsConfig.SKID_SOURCE.get().floatValue() * WORK_TICKS / 20f;
        if (load <= 0) status = Status.NO_VEHICLE;
        else if (!power.drawAll(level, worldPosition, cost, WORK_TICKS, core -> true)) status = Status.NO_ARCANA;
        else if (load > capacity()) status = Status.TOO_HEAVY;
        else status = groundTick != Long.MIN_VALUE && Double.isNaN(ground) ? Status.NO_GROUND : Status.WORKING;
        boolean lit = isPushing();
        BlockState state = getBlockState();
        if (state.getValue(SkidBlock.LIT) != lit) level.setBlock(worldPosition, state.setValue(SkidBlock.LIT, lit), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    @Override
    public void tick(Level level) {
        super.tick(level);
        if (!level.isClientSide) return;
        if (level.getGameTime() % TILT_TICKS == 0) lookAtGround(level);
        lastTiltX = tiltX;
        lastTiltZ = tiltZ;
        tiltX += (wantX - tiltX) * 0.2;
        tiltZ += (wantZ - tiltZ) * 0.2;
    }

    /** The ring lies along the ground under it, whichever way the vehicle leans. */
    private void lookAtGround(Level level) {
        wantX = wantZ = 0;
        if (!getBlockState().getValue(SkidBlock.LIT)) return;
        Vec3 at = Vehicles.toWorld(level, Vec3.atCenterOf(worldPosition));
        double middle = surface(level, at.x, at.y, at.z);
        if (Double.isNaN(middle)) return;
        double slopeX = slope(level, at, middle, 1.5, 0), slopeZ = slope(level, at, middle, 0, 1.5);
        Vec3 up = Vehicles.toVehicle(level, worldPosition, at.add(-slopeX, 1, -slopeZ)).subtract(Vehicles.toVehicle(level, worldPosition, at));
        if (up.y < 0.2) return;
        wantX = Mth.clamp(up.x / up.y, -MAX_TILT, MAX_TILT);
        wantZ = Mth.clamp(up.z / up.y, -MAX_TILT, MAX_TILT);
    }

    private static double slope(Level level, Vec3 at, double middle, double x, double z) {
        double ahead = surface(level, at.x + x, at.y, at.z + z), behind = surface(level, at.x - x, at.y, at.z - z);
        return ((Double.isNaN(ahead) ? middle : ahead) - (Double.isNaN(behind) ? middle : behind)) / 3;
    }

    /** The height of the first solid or liquid surface below, in the world without its vehicles. */
    private static double surface(Level level, double x, double y, double z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i <= HIGHEST + 3; i++) {
            pos.set(x, y - i, z);
            BlockState state = level.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (!shape.isEmpty()) return pos.getY() + shape.max(Direction.Axis.Y);
            FluidState fluid = state.getFluidState();
            if (!fluid.isEmpty()) return pos.getY() + fluid.getHeight(level, pos);
        }
        return Double.NaN;
    }

    public double tiltX(float partialTick) {
        return Mth.lerp(partialTick, lastTiltX, tiltX);
    }

    public double tiltZ(float partialTick) {
        return Mth.lerp(partialTick, lastTiltZ, tiltZ);
    }

    @Override
    protected int extra() {
        return Math.round(height * 10);
    }

    @Override
    public List<Component> describe() {
        List<Component> lines = new ArrayList<>();
        lines.add(statusLine());
        if (load > 0) lines.add(loadLine());
        lines.add(Component.translatable("gui.scorched_skills.lift.hover", tenths(height)));
        return lines;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putFloat("height", height);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("height")) height = tag.getFloat("height");
    }
}
