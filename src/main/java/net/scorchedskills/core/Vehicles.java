package net.scorchedskills.core;

import dev.ryanhcode.sable.companion.SableCompanion;
import dev.ryanhcode.sable.companion.SubLevelAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Create: Aeronautics vehicles, through Sable Companion. A vehicle's blocks live far away in the same level, and the
 * vehicle's pose says where they appear. Without Sable installed nothing is ever part of a vehicle.
 */
public final class Vehicles {
    private Vehicles() {}

    /** The vehicle this block is part of. Its id stays the same while it moves. */
    @Nullable
    public static UUID at(Level level, BlockPos pos) {
        SubLevelAccess vehicle = SableCompanion.INSTANCE.getContaining(level, pos);
        return vehicle == null ? null : vehicle.getUniqueId();
    }

    /** Where a point on a vehicle appears in the world. Other points stay as they are. */
    public static Vec3 toWorld(Level level, Vec3 pos) {
        return SableCompanion.INSTANCE.projectOutOfSubLevel(level, pos);
    }

    /** A point in the world, in the coordinates of the vehicle that holds this block. */
    public static Vec3 toVehicle(Level level, BlockPos onVehicle, Vec3 world) {
        SubLevelAccess vehicle = SableCompanion.INSTANCE.getContaining(level, onVehicle);
        return vehicle == null ? world : vehicle.logicalPose().transformPositionInverse(world);
    }

    /** The space the vehicle that holds this block takes up in the world. */
    @Nullable
    public static AABB bounds(Level level, BlockPos onVehicle) {
        SubLevelAccess vehicle = SableCompanion.INSTANCE.getContaining(level, onVehicle);
        return vehicle == null ? null : vehicle.boundingBox().toMojang();
    }

    public static double distanceToSqr(Level level, Vec3 a, Vec3 b) {
        // Without Sable, the version of this that takes two positions only measures along x.
        return SableCompanion.INSTANCE.distanceSquaredWithSubLevels(level, a.x, a.y, a.z, b.x, b.y, b.z);
    }
}
