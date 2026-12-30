package net.scorchedskills.machine;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Arrays;

/** Outlines of the glowing sockets that the models of machines have on their sides. */
public final class PortShapes {
    private PortShapes() {}

    public static VoxelShape ports(Direction... sides) {
        VoxelShape all = Shapes.empty();
        for (Direction side : sides) {
            all = Shapes.or(all, switch (side) {
                case DOWN -> Block.box(4.5, 0, 4.5, 11.5, 1.5, 11.5);
                case UP -> Block.box(4.5, 14.5, 4.5, 11.5, 16, 11.5);
                case NORTH -> Block.box(4.5, 4.5, 0, 11.5, 11.5, 1.5);
                case SOUTH -> Block.box(4.5, 4.5, 14.5, 11.5, 11.5, 16);
                case WEST -> Block.box(0, 4.5, 4.5, 1.5, 11.5, 11.5);
                case EAST -> Block.box(14.5, 4.5, 4.5, 16, 11.5, 11.5);
            });
        }
        return all;
    }

    /** The four around this axis. */
    public static VoxelShape portsAround(Direction.Axis axis) {
        return ports(Arrays.stream(Direction.values()).filter(d -> d.getAxis() != axis).toArray(Direction[]::new));
    }
}
