package net.scorchedskills.compat.create;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.core.CoreUpgrade;
import net.scorchedskills.machine.ArcanaInput;
import net.scorchedskills.machine.Spin;

import java.util.List;

/** Its heat is in the block state, so nothing needs saving. */
public class ArcanaCombusterBlockEntity extends BlockEntity implements IHaveGoggleInformation {
    private static final int DRAW_TICKS = 10;

    private final ArcanaInput power = new ArcanaInput();
    private final Spin spin = new Spin();

    public ArcanaCombusterBlockEntity(BlockPos pos, BlockState state) {
        super(CreateContent.ARCANA_COMBUSTER_ENTITY.get(), pos, state);
    }

    /** Turns its burner, on clients. */
    Spin spin() {
        return spin;
    }

    void serverTick() {
        if (level.getGameTime() % DRAW_TICKS != 0) return;
        BlockState state = ArcanaCombusterBlock.join(getBlockState().setValue(ArcanaCombusterBlock.HEAT, burn()), level, worldPosition);
        if (state != getBlockState()) level.setBlockAndUpdate(worldPosition, state);
    }

    /** Pays for the next stretch of heat: superheat if a core with the upgrade can afford it, otherwise plain heat. */
    private HeatLevel burn() {
        if (level.hasNeighborSignal(worldPosition)) return HeatLevel.NONE;
        if (power.drawAll(level, worldPosition, cost(SkillsConfig.SUPERHEAT_SOURCE.get()), DRAW_TICKS, core -> core.count(CoreUpgrade.SUPERHEAT) > 0)) return HeatLevel.SEETHING;
        return power.drawAll(level, worldPosition, cost(SkillsConfig.COMBUSTER_SOURCE.get()), DRAW_TICKS, core -> true) ? HeatLevel.KINDLED : HeatLevel.NONE;
    }

    private static float cost(double perSecond) {
        return (float) perSecond * DRAW_TICKS / 20f;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        HeatLevel heat = getBlockState().getValue(ArcanaCombusterBlock.HEAT);
        String key = heat == HeatLevel.NONE ? "stopped" : heat == HeatLevel.SEETHING ? "superheated" : "heated";
        ChatFormatting color = heat == HeatLevel.NONE ? ChatFormatting.GOLD : heat == HeatLevel.SEETHING ? ChatFormatting.AQUA : ChatFormatting.LIGHT_PURPLE;
        // Create indents its own lines like this.
        tooltip.add(Component.literal("    ").append(Component.translatable("gui.scorched_skills.combuster." + key).withStyle(color)));
        return true;
    }
}
