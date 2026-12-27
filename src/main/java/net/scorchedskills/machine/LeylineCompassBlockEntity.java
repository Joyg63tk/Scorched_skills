package net.scorchedskills.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.core.Vehicles;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Arrays;
import java.util.Objects;

/** The server looks for the leyline, and each side works out the needle by itself, since a vehicle turns all the time. */
public class LeylineCompassBlockEntity extends BlockEntity {
    private static final int SEARCH_TICKS = 20, SIGNAL_TICKS = 4;
    /** Closer than this to straight above or below, it points nowhere. */
    private static final double DEAD_ZONE = 0.5;
    private static final int MAX_SIGNAL = 15;
    /** How much of the way to its goal the needle turns per tick, and how it drifts without one, in radians. */
    private static final float TURN = 0.5f, DRIFT = 0.03f;

    /** Part of the nearest full leyline, in the world. */
    @Nullable
    private BlockPos target;
    /** By side. */
    private int[] signals = new int[6];
    private float needle, lastNeedle;

    public LeylineCompassBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.LEYLINE_COMPASS_ENTITY.get(), pos, state);
    }

    @Nullable
    public BlockPos target() {
        return target;
    }

    private Vec3 position() {
        return Vehicles.toWorld(level, Vec3.atCenterOf(worldPosition));
    }

    void serverTick() {
        long time = level.getGameTime();
        if (time % SEARCH_TICKS == 0) {
            BlockPos found = LeylineIndex.nearestFull((ServerLevel) level, position());
            if (!Objects.equals(found, target)) {
                target = found;
                setChanged();
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
            }
        }
        if (time % SIGNAL_TICKS != 0) return;
        int[] now = signalsNow();
        if (Arrays.equals(now, signals)) return;
        signals = now;
        level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
    }

    /** Which way the leyline is along the dial, one block long and as the block itself is turned, or null if nowhere. */
    @Nullable
    private Vec3 heading() {
        if (target == null) return null;
        Vec3 there = Vehicles.toVehicle(level, worldPosition, Vec3.atCenterOf(target)).subtract(Vec3.atCenterOf(worldPosition));
        Vec3 out = Vec3.atLowerCornerOf(getBlockState().getValue(LeylineCompassBlock.FACING).getNormal());
        Vec3 flat = there.subtract(out.scale(there.dot(out)));
        return flat.lengthSqr() < DEAD_ZONE * DEAD_ZONE ? null : flat.normalize();
    }

    /** Full toward the leyline, and less the more a side turns away from it. */
    private int[] signalsNow() {
        int[] now = new int[6];
        Vec3 heading = heading();
        if (heading == null) return now;
        for (Direction side : Direction.values()) {
            double toward = Mth.clamp(heading.dot(Vec3.atLowerCornerOf(side.getNormal())), 0, 1);
            now[side.ordinal()] = (int) Math.round(Math.asin(toward) / (Math.PI / 2) * MAX_SIGNAL);
        }
        return now;
    }

    public int signal(Direction side) {
        return signals[side.ordinal()];
    }

    /** How far away and how deep the leyline is, for a player to read. */
    public Component report() {
        if (target == null) return Component.translatable("message.scorched_skills.compass.nothing");
        Vec3 from = position();
        int away = (int) Math.round(Math.hypot(target.getX() + 0.5 - from.x, target.getZ() + 0.5 - from.z));
        int up = target.getY() - Mth.floor(from.y);
        return Component.translatable("message.scorched_skills.compass." + (up > 0 ? "above" : "below"), away, Math.abs(up));
    }

    // Needle

    void clientTick() {
        lastNeedle = needle;
        Vec3 heading = heading();
        if (heading == null) {
            needle += DRIFT;
        } else {
            needle += TURN * (float) Mth.wrapDegrees(Math.toDegrees(angle(getBlockState().getValue(LeylineCompassBlock.FACING), heading) - needle)) * Mth.DEG_TO_RAD;
        }
    }

    /** The turn that brings a needle from north to this heading, on a dial that lies flat before it is turned to face this way. */
    public static float angle(Direction facing, Vec3 heading) {
        Vector3f flat = facing.getRotation().conjugate(new Quaternionf()).transform(heading.toVector3f());
        return (float) Mth.atan2(-flat.x, -flat.z);
    }

    public float needle(float partialTick) {
        return Mth.lerp(partialTick, lastNeedle, needle);
    }

    // Saving

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (target != null) tag.putLong("target", target.asLong());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        target = tag.contains("target") ? BlockPos.of(tag.getLong("target")) : null;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
