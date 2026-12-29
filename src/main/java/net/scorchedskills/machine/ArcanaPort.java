package net.scorchedskills.machine;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Arrays;

/** A block that live Arcana can pass into or out of: Soul Cores, Arcana Pipes and the machines they feed. */
public interface ArcanaPort {
    boolean hasArcanaPort(BlockState state, Direction side);

    /** The outline of the ports for pipes that a model has on these sides. */
    static VoxelShape ports(Direction... sides) {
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

    /** The four ports around this axis. */
    static VoxelShape portsAround(Direction.Axis axis) {
        return ports(Arrays.stream(Direction.values()).filter(d -> d.getAxis() != axis).toArray(Direction[]::new));
    }

    /** Whether live Arcana passes through it to the next block, as in a pipe. Such a block has LIT, see ArcanaGlow. */
    default boolean carriesArcana() {
        return false;
    }

    /** Whether it is joined to the same kind of machine on this side, so that what feeds one feeds them all. */
    default boolean sharesArcana(BlockState state, Direction side) {
        return false;
    }
}
