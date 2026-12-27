package net.scorchedskills.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class ExtractorBlockEntity extends BlockEntity implements Extractor.Holder {
    private final Extractor extractor = new Extractor(this);

    public ExtractorBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.EXTRACTOR_ENTITY.get(), pos, state);
    }

    @Override
    public Extractor extractor() {
        return extractor;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        extractor.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        extractor.load(tag, registries);
    }
}
