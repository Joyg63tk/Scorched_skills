package net.scorchedskills.compat.create;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.machine.ArcanaInput;

import java.util.List;

public class ArcanaDynoBlockEntity extends GeneratingKineticBlockEntity {
    private static final int DRAW_TICKS = 10;

    private final ArcanaInput power = new ArcanaInput();
    /** How fast it turns, or 0 while it has no power. */
    private float rpm;

    public ArcanaDynoBlockEntity(BlockPos pos, BlockState state) {
        super(CreateContent.ARCANA_DYNO_ENTITY.get(), pos, state);
    }

    @Override
    public void initialize() {
        super.initialize();
        if (!hasSource() || getGeneratedSpeed() > getTheoreticalSpeed()) updateGeneratedRotation();
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide || level.getGameTime() % DRAW_TICKS != 0) return;
        ArcanaDynoBlock.Part place = ArcanaDynoBlock.place(level, worldPosition, getBlockState());
        if (place != getBlockState().getValue(ArcanaDynoBlock.PART)) {
            switchToBlockState(level, worldPosition, getBlockState().setValue(ArcanaDynoBlock.PART, place));
            // It turns again on its new shafts from the next tick on.
            return;
        }
        float wanted = drawPower() ? SkillsConfig.DYNO_SPEED.get().floatValue() : 0f;
        if (wanted == rpm) return;
        rpm = wanted;
        updateGeneratedRotation();
        BlockState state = getBlockState();
        if (state.getValue(ArcanaDynoBlock.LIT) != rpm > 0) switchToBlockState(level, worldPosition, state.setValue(ArcanaDynoBlock.LIT, rpm > 0));
    }

    /** Pays for the next stretch of turning. */
    private boolean drawPower() {
        // A signal at any part stops the whole turbine.
        for (BlockPos pos : ArcanaDynoBlock.turbine(level, worldPosition, getBlockState())) if (level.hasNeighborSignal(pos)) return false;
        float cost = SkillsConfig.DYNO_ARCANA.get().floatValue() * DRAW_TICKS / 20f;
        return cost <= 0 || power.drawAll(level, worldPosition, cost, DRAW_TICKS, core -> true);
    }

    @Override
    public float getGeneratedSpeed() {
        return getBlockState().getBlock() instanceof ArcanaDynoBlock ? convertToDirection(rpm, getBlockState().getValue(ArcanaDynoBlock.FACING)) : 0f;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        boolean added = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        int dynos = level == null ? 1 : ArcanaDynoBlock.turbine(level, worldPosition, getBlockState()).size();
        if (dynos > 1) {
            tooltip.add(Component.literal("    ").append(Component.translatable("gui.scorched_skills.dyno_turbine", dynos).withStyle(ChatFormatting.LIGHT_PURPLE)));
            added = true;
        }
        if (rpm > 0) return added;
        // Create indents its own lines like this.
        tooltip.add(Component.literal("    ").append(Component.translatable("gui.scorched_skills.dyno_stopped").withStyle(ChatFormatting.GOLD)));
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putFloat("rpm", rpm);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        rpm = tag.getFloat("rpm");
    }
}
