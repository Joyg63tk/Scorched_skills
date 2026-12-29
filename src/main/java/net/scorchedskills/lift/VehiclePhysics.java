package net.scorchedskills.lift;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.scorchedskills.compat.sable.SablePhysics;

/** What lifts ask about the vehicle they are on. Without Sable there are no vehicles. */
public final class VehiclePhysics {
    /** Whether Sable is installed. Classes in compat.sable may only be touched if it is. */
    public static final boolean SABLE = ModList.get().isLoaded("sable");

    private VehiclePhysics() {}

    /** From then on the lifts push their vehicles. */
    static void register() {
        if (SABLE) SablePhysics.register();
    }

    /** The weight of the vehicle that holds this block, on the server. Most blocks weigh 1. 0 means there is no vehicle. */
    static float weight(Level level, BlockPos pos) {
        return SABLE ? SablePhysics.weight(level, pos) : 0f;
    }
}
