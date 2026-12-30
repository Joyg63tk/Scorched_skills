package net.scorchedskills.fuel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.ArcanaParticles;

import java.util.List;

/** Turns Arcanojet and more live Arcana into superheat Arcanojet, while all the blocks around it are there. */
public class RefineryBlockEntity extends FuelMachineBlockEntity {
    private static final int TANK_BUCKETS = 16;

    private final FluidTank input = new FluidTank(TANK_BUCKETS * FluidType.BUCKET_VOLUME, stack -> stack.getFluidType() == FuelContent.ARCANOJET.type().get()) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };
    private final IFluidHandler tanks = new Tanks();

    public RefineryBlockEntity(BlockPos pos, BlockState state) {
        super(FuelContent.REFINERY_ENTITY.get(), pos, state, TANK_BUCKETS, FuelContent.SUPERHEAT_ARCANOJET);
    }

    public FluidTank input() {
        return input;
    }

    public boolean isFormed() {
        return getBlockState().getValue(RefineryBlock.FORMED);
    }

    @Override
    public void tick(Level level, BlockState state) {
        if (!level.isClientSide && level.getGameTime() % WORK_TICKS == 0) {
            // Half of it may be in a chunk that is not there.
            if (!RefineryShape.isLoaded(level, worldPosition)) return;
            check(level);
        }
        super.tick(level, state);
    }

    /** Joins the blocks around it once they are all there, and lets go of them when one is gone. */
    private void check(Level level) {
        if (isFormed()) {
            if (RefineryShape.isWhole(level, worldPosition)) return;
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(RefineryBlock.FORMED, false).setValue(RefineryBlock.LIT, false));
            RefineryShape.comeApart(level, worldPosition);
            return;
        }
        if (!RefineryShape.missing(level, worldPosition).isEmpty()) return;
        // The parts look for this, so it comes first.
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(RefineryBlock.FORMED, true));
        RefineryShape.join(level, worldPosition);
        level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8f, 1.2f);
        if (level instanceof ServerLevel s) {
            s.sendParticles(ArcanaParticles.MOTE.get(), worldPosition.getX() + 0.5, worldPosition.getY() + 2, worldPosition.getZ() + 0.5, 80, 0.9, 1.1, 0.9, 0.02);
        }
    }

    /** The crystal on its roof glows along with it. The other parts glow while they have power, see ArcanaGlow. */
    @Override
    protected void light(Level level, boolean lit) {
        super.light(level, lit);
        BlockPos roof = worldPosition.above(RefineryShape.HEIGHT - 1);
        BlockState state = level.getBlockState(roof);
        if (isFormed() && state.getBlock() instanceof RefineryPartBlock && state.getValue(RefineryPartBlock.LIT) != lit) {
            level.setBlock(roof, state.setValue(RefineryPartBlock.LIT, lit), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    @Override
    protected float arcana() {
        return SkillsConfig.REFINERY_SOURCE.get().floatValue();
    }

    @Override
    protected double rate() {
        return SkillsConfig.REFINERY_RATE.get();
    }

    @Override
    protected double intake() {
        return SkillsConfig.REFINERY_INTAKE.get();
    }

    @Override
    protected int stock() {
        return input.getFluidAmount();
    }

    @Override
    protected void use(int mb) {
        input.drain(mb, IFluidHandler.FluidAction.EXECUTE);
    }

    @Override
    protected boolean complete() {
        return isFormed();
    }

    @Override
    protected boolean stopped(Level level) {
        return RefineryShape.hasSignal(level, worldPosition);
    }

    /** Its own parts take no superheat fuel, so only what is around the bottom layer gets some. */
    @Override
    protected void push(Level level) {
        if (!isFormed()) return;
        for (BlockPos pos : RefineryShape.bottom(worldPosition)) output.push(level, pos);
    }

    @Override
    public IFluidHandler tanks() {
        return tanks;
    }

    @Override
    public List<Component> describe() {
        List<Component> lines = super.describe();
        if (level != null && !isFormed()) {
            RefineryShape.missing(level, worldPosition).forEach((block, count) ->
                    lines.add(Component.translatable("gui.scorched_skills.fuel.missing", count, block.getName())));
        }
        lines.add(amount(FuelContent.ARCANOJET, input.getFluidAmount(), input.getCapacity()));
        lines.add(amount(FuelContent.SUPERHEAT_ARCANOJET, output.amount(), output.getTankCapacity(0)));
        return lines;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("input", input.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        input.readFromNBT(registries, tag.getCompound("input"));
    }

    /** Arcanojet goes in, superheat Arcanojet comes out. */
    private final class Tanks implements IFluidHandler {
        @Override
        public int getTanks() {
            return 2;
        }

        @Override
        public FluidStack getFluidInTank(int i) {
            return i == 0 ? input.getFluid() : output.getFluidInTank(0);
        }

        @Override
        public int getTankCapacity(int i) {
            return i == 0 ? input.getCapacity() : output.getTankCapacity(0);
        }

        @Override
        public boolean isFluidValid(int i, FluidStack stack) {
            return i == 0 && input.isFluidValid(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return input.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return output.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return output.drain(maxDrain, action);
        }
    }
}
