package net.scorchedskills.machine;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.scorchedskills.core.SoulCoreContent;

/** A tank of liquid Source as Ars Nouveau's relays see it. 1 mB is 1 Source. It takes and gives what the tank itself does. */
public record SourceTank(IFluidHandler tank) implements ISourceCap {
    @Override
    public int receiveSource(int source, boolean simulate) {
        return source <= 0 ? 0 : tank.fill(liquid(source), action(simulate));
    }

    @Override
    public int extractSource(int source, boolean simulate) {
        return source <= 0 ? 0 : tank.drain(liquid(source), action(simulate)).getAmount();
    }

    private static FluidStack liquid(int source) {
        return new FluidStack(SoulCoreContent.LIQUID_SOURCE, source);
    }

    private static IFluidHandler.FluidAction action(boolean simulate) {
        return simulate ? IFluidHandler.FluidAction.SIMULATE : IFluidHandler.FluidAction.EXECUTE;
    }

    @Override
    public boolean canAcceptSource(int source) {
        return receiveSource(source, true) > 0;
    }

    @Override
    public boolean canProvideSource(int source) {
        return extractSource(source, true) > 0;
    }

    @Override
    public int getMaxExtract() {
        return extractSource(getSourceCapacity(), true);
    }

    @Override
    public int getMaxReceive() {
        return receiveSource(getSourceCapacity(), true);
    }

    @Override
    public int getSource() {
        return tank.getFluidInTank(0).getAmount();
    }

    @Override
    public int getSourceCapacity() {
        return tank.getTankCapacity(0);
    }

    @Override
    public void setSource(int source) {
        int change = source - getSource();
        if (change > 0) receiveSource(change, false);
        else extractSource(-change, false);
    }

    /** The machine sets its size, not whoever is connected to it. */
    @Override
    public void setMaxSource(int max) {}
}
