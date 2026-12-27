package net.scorchedskills.compat.create;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;
import net.scorchedskills.machine.Extractor;
import net.scorchedskills.machine.MachineContent;

public class KineticExtractorBlockEntity extends KineticBlockEntity implements Extractor.Holder {
    private final Extractor extractor = new Extractor(this);

    public KineticExtractorBlockEntity(BlockPos pos, BlockState state) {
        super(MachineContent.EXTRACTOR_ENTITY.get(), pos, state);
    }

    @Override
    public Extractor extractor() {
        return extractor;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level.isClientSide) extractor.tick(level, worldPosition, getBlockState(), getSpeed());
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        extractor.save(tag, registries);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        extractor.load(tag, registries);
    }
}
