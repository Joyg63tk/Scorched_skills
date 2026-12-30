package net.scorchedskills.core;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.api.source.ISourceTile;
import com.hollingsworth.arsnouveau.api.source.ISpecialSourceProvider;
import net.minecraft.core.BlockPos;

/**
 * A Soul Core as Ars Nouveau's own blocks see it: they take Source from it as from a jar nearby, relays move it either way, and
 * Sourcelinks fill it. They get what its fuel is worth without upgrades, or fuel could be made out of more fuel.
 */
public final class CoreSource implements ISpecialSourceProvider {
    private final SoulCoreBlockEntity core;
    private final ISourceTile tile = new Tile();
    private final ISourceCap cap = new Cap();

    CoreSource(SoulCoreBlockEntity core) {
        this.core = core;
    }

    @Override
    public ISourceTile getSource() {
        return tile;
    }

    /** For relays. */
    public ISourceCap cap() {
        return cap;
    }

    @Override
    public boolean isValid() {
        return !core.isRemoved() && core.getLevel() != null && core.getLevel().isLoaded(core.getBlockPos());
    }

    @Override
    public BlockPos getCurrentPos() {
        return core.getBlockPos();
    }

    private int capacity() {
        return Math.max(core.exportable(), core.tank().getCapacity());
    }

    private int change(int source) {
        int change = source - core.exportable();
        if (change > 0) core.addSource(change, false);
        else core.takeSource(-change, false);
        return core.exportable();
    }

    private final class Tile implements ISourceTile {
        /** What was taken in this tick. Ars Nouveau puts it back if all sources together turn out to hold too little. */
        private int taken;
        private long takenAt;

        @Override
        public int getTransferRate() {
            return core.tank().getCapacity();
        }

        @Override
        public boolean canAcceptSource() {
            return core.addSource(1, true) > 0;
        }

        @Override
        public int getSource() {
            return core.exportable();
        }

        @Override
        public int getMaxSource() {
            return capacity();
        }

        @Override
        public int setSource(int source) {
            return change(source);
        }

        @Override
        public int addSource(int source, boolean simulate) {
            return core.addSource(source, simulate);
        }

        /** As in Ars Nouveau's jars, this and removeSource return what is in there afterwards. */
        @Override
        public int addSource(int source) {
            int left = source - core.addSource(source, false);
            if (left > 0 && takenAt == now()) {
                // It came out of gems, and the tank has no room for it.
                int back = Math.min(left, taken);
                core.giveBack(back);
                taken -= back;
            }
            return core.exportable();
        }

        @Override
        public int removeSource(int source, boolean simulate) {
            return core.takeSource(source, simulate);
        }

        @Override
        public int removeSource(int source) {
            if (takenAt != now()) taken = 0;
            takenAt = now();
            taken += core.takeSource(source, false);
            return core.exportable();
        }

        private long now() {
            return core.getLevel() == null ? 0 : core.getLevel().getGameTime();
        }
    }

    private final class Cap implements ISourceCap {
        @Override
        public int receiveSource(int source, boolean simulate) {
            return core.addSource(source, simulate);
        }

        @Override
        public int extractSource(int source, boolean simulate) {
            return core.takeSource(source, simulate);
        }

        @Override
        public boolean canAcceptSource(int source) {
            return core.addSource(source, true) > 0;
        }

        @Override
        public boolean canProvideSource(int source) {
            return core.takeSource(source, true) > 0;
        }

        @Override
        public int getMaxExtract() {
            return core.exportable();
        }

        @Override
        public int getMaxReceive() {
            return core.addSource(Integer.MAX_VALUE, true);
        }

        @Override
        public int getSource() {
            return core.exportable();
        }

        @Override
        public int getSourceCapacity() {
            return capacity();
        }

        @Override
        public void setSource(int source) {
            change(source);
        }

        /** Upgrades set its size, not whoever is connected to it. */
        @Override
        public void setMaxSource(int max) {}
    }
}
