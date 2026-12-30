package net.scorchedskills.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.scorchedskills.core.SoulCoreContent;

import java.util.function.Supplier;

/**
 * The tank of a machine that makes liquid Arcana, or a fuel from it. Pipes and buckets can only take from it. It also
 * fills Soul Cores and tanks that touch the machine by itself.
 */
public final class LiquidOutput implements IFluidHandler {
    private final FluidTank tank;
    private final Supplier<? extends Fluid> product;

    public LiquidOutput(int buckets, Runnable onChange) {
        this(buckets, onChange, SoulCoreContent.LIQUID_SOURCE);
    }

    public LiquidOutput(int buckets, Runnable onChange, Supplier<? extends Fluid> product) {
        this.product = product;
        tank = new FluidTank(buckets * FluidType.BUCKET_VOLUME) {
            @Override
            protected void onContentsChanged() {
                onChange.run();
            }
        };
    }

    public void resize(int buckets) {
        tank.setCapacity(buckets * FluidType.BUCKET_VOLUME);
    }

    public int amount() {
        return tank.getFluidAmount();
    }

    public int room() {
        return Math.max(0, tank.getCapacity() - tank.getFluidAmount());
    }

    /** Adds what the machine made, as far as it fits. */
    public void make(int mb) {
        if (mb > 0) tank.fill(new FluidStack(product.get(), mb), FluidAction.EXECUTE);
    }

    /** Fills whatever takes its liquid next to this block of the machine. */
    public void push(Level level, BlockPos pos) {
        for (Direction d : Direction.values()) {
            if (tank.isEmpty()) return;
            BlockPos next = pos.relative(d);
            IFluidHandler to = level.isLoaded(next) ? level.getCapability(Capabilities.FluidHandler.BLOCK, next, d.getOpposite()) : null;
            if (to == null) continue;
            int moved = to.fill(tank.getFluid().copy(), FluidAction.EXECUTE);
            if (moved > 0) tank.drain(moved, FluidAction.EXECUTE);
        }
    }

    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("tank", tank.writeToNBT(registries, new CompoundTag()));
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        tank.readFromNBT(registries, tag.getCompound("tank"));
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int i) {
        return tank.getFluid();
    }

    @Override
    public int getTankCapacity(int i) {
        return tank.getCapacity();
    }

    @Override
    public boolean isFluidValid(int i, FluidStack stack) {
        return false;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return 0;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return tank.drain(resource, action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        return tank.drain(maxDrain, action);
    }
}
