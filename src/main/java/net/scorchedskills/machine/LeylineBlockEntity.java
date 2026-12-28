package net.scorchedskills.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** How much liquid Arcana is left in one block of a leyline. It never refills. */
public class LeylineBlockEntity extends BlockEntity {
    /** In mB, or -1 while nothing has been taken from its leyline. What a full leyline holds is up to Leylines. */
    private int left = -1;

    public LeylineBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.LEYLINE_ENTITY.get(), pos, state);
    }

    /** Whether anything was ever taken from its leyline. */
    public boolean isTapped() {
        return left >= 0;
    }

    /** Its leyline counts as tapped from now on, and this block holds this many mB of it. */
    void tap(int share) {
        set(share);
    }

    /** New blocks do not show up with a chunk. */
    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel s && !isTapped()) LeylineIndex.update(s, worldPosition);
    }

    /** 0 before its leyline is tapped. */
    int left() {
        return Math.max(0, left);
    }

    /** Takes up to this many mB and returns how much there was. */
    int take(int mb) {
        int taken = Math.min(mb, left());
        set(left() - taken);
        return taken;
    }

    private void set(int mb) {
        left = mb;
        setChanged();
        if (left == 0 && getBlockState().getValue(LeylineBlock.CHARGED)) {
            level.setBlockAndUpdate(worldPosition, getBlockState().setValue(LeylineBlock.CHARGED, false));
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("left", left);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("left")) left = tag.getInt("left");
    }
}
