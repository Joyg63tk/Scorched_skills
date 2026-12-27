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
    /** A share this close to all counts as all, to allow for rounding. */
    private static final float ENOUGH = 0.99f;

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
        float wanted = drawPower() ? SkillsConfig.DYNO_SPEED.get().floatValue() : 0f;
        if (wanted == rpm) return;
        rpm = wanted;
        updateGeneratedRotation();
        BlockState state = getBlockState();
        if (state.getValue(ArcanaDynoBlock.LIT) != rpm > 0) switchToBlockState(level, worldPosition, state.setValue(ArcanaDynoBlock.LIT, rpm > 0));
    }

    /** Pays for the next stretch of turning. */
    private boolean drawPower() {
        if (level.hasNeighborSignal(worldPosition)) return false;
        float cost = SkillsConfig.DYNO_ARCANA.get().floatValue() * DRAW_TICKS / 20f;
        return cost <= 0 || power.draw(level, worldPosition, cost) >= cost * ENOUGH;
    }

    @Override
    public float getGeneratedSpeed() {
        return getBlockState().getBlock() instanceof ArcanaDynoBlock ? convertToDirection(rpm, getBlockState().getValue(ArcanaDynoBlock.FACING)) : 0f;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        boolean added = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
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
