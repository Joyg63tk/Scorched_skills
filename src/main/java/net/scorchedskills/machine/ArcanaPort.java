package net.scorchedskills.machine;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** A block that live Arcana can pass into or out of: Soul Cores, Arcana Pipes and the machines they feed. */
public interface ArcanaPort {
    boolean hasArcanaPort(BlockState state, Direction side);

    /** Whether live Arcana passes through it to the next block, as in a pipe. Such a block has LIT, see ArcanaGlow. */
    default boolean carriesArcana() {
        return false;
    }

    /** Whether it is joined to the same kind of machine on this side, so that what feeds one feeds them all. */
    default boolean sharesArcana(BlockState state, Direction side) {
        return false;
    }
}
