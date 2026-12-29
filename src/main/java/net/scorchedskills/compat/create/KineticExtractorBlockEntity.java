package net.scorchedskills.compat.create;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.machine.Extractor;
import net.scorchedskills.machine.MachineContent;

import java.util.List;

public class KineticExtractorBlockEntity extends KineticBlockEntity implements Extractor.Holder {
    private static final int READOUT_TICKS = 20;

    private final Extractor extractor = new Extractor(this);
    /** On the client what the server last sent, for goggles. */
    private Extractor.Readout readout = Extractor.Readout.NONE;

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
        if (level.isClientSide) {
            extractor.spin().tick(getBlockState().getValue(Extractor.LIT));
            return;
        }
        extractor.tick(level, worldPosition, getBlockState(), getSpeed());
        if (isRemoved() || level.getGameTime() % READOUT_TICKS != 0) return;
        Extractor.Readout now = extractor.readout();
        if (now.equals(readout)) return;
        readout = now;
        sendData();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        if (super.addToGoggleTooltip(tooltip, isPlayerSneaking)) tooltip.add(Component.empty());
        return Goggles.show(tooltip, describe());
    }

    /** The addon's own lines, below Create's about stress. */
    public List<Component> describe() {
        boolean working = readout.status() == Extractor.Status.WORKING;
        return List.of(
                Component.translatable("gui.scorched_skills.extractor." + readout.key()).withStyle(working ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GOLD),
                Component.translatable("gui.scorched_skills.extractor.tank", readout.tank(), extractor.output().getTankCapacity(0)).withStyle(ChatFormatting.GRAY),
                Component.translatable("gui.scorched_skills.extractor.leyline", readout.leyline()).withStyle(ChatFormatting.GRAY),
                Component.translatable("gui.scorched_skills.machine_health", readout.health(), SkillsConfig.EXTRACTOR_HEALTH.get().intValue()).withStyle(ChatFormatting.GRAY));
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        extractor.save(tag, registries);
        if (clientPacket) readout.save(tag);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        extractor.load(tag, registries);
        if (clientPacket) readout = Extractor.Readout.load(tag);
    }
}
