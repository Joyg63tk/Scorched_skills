package net.scorchedskills.fuel;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.scorchedskills.SkillsConfig;

import java.util.List;

/** In the lower half of an Arcana Refiner. */
public class RefinerBlockEntity extends FuelMachineBlockEntity {
    private static final int TANK_BUCKETS = 8;

    public RefinerBlockEntity(BlockPos pos, BlockState state) {
        super(FuelContent.REFINER_ENTITY.get(), pos, state, TANK_BUCKETS, FuelContent.ARCANOJET);
    }

    @Override
    protected float arcana() {
        return SkillsConfig.REFINER_ARCANA.get().floatValue();
    }

    @Override
    protected double rate() {
        return SkillsConfig.REFINER_RATE.get();
    }

    @Override
    protected boolean stopped(Level level) {
        return level.hasNeighborSignal(worldPosition) || level.hasNeighborSignal(worldPosition.above());
    }

    /** The lamp on top belongs to the upper half. */
    @Override
    protected void light(Level level, boolean lit) {
        super.light(level, lit);
        BlockPos above = worldPosition.above();
        BlockState upper = level.getBlockState(above);
        if (upper.is(getBlockState().getBlock()) && upper.getValue(RefinerBlock.LIT) != lit) {
            level.setBlock(above, upper.setValue(RefinerBlock.LIT, lit), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    @Override
    protected void push(Level level) {
        output.push(level, worldPosition);
        output.push(level, worldPosition.above());
    }

    @Override
    public IFluidHandler tanks() {
        return output;
    }

    @Override
    public List<Component> describe() {
        List<Component> lines = super.describe();
        lines.add(amount(FuelContent.ARCANOJET, output.amount(), output.getTankCapacity(0)));
        return lines;
    }
}
