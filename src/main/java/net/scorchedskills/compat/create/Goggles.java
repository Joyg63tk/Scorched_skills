package net.scorchedskills.compat.create;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.machine.LeylineCompassBlockEntity;
import net.scorchedskills.machine.RigPartBlock;
import net.scorchedskills.machine.SoulCollectorBlockEntity;

import java.util.List;

/** The addon's own block entities as they are with Create installed: goggles can read them. */
public final class Goggles {
    private Goggles() {}

    /** Adds lines the way Create indents its own. */
    static boolean show(List<Component> tooltip, List<Component> lines) {
        for (Component line : lines) tooltip.add(Component.literal("    ").append(line));
        return !lines.isEmpty();
    }

    static class Core extends SoulCoreBlockEntity implements IHaveGoggleInformation {
        Core(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            return show(tooltip, describe());
        }
    }

    static class Collector extends SoulCollectorBlockEntity implements IHaveGoggleInformation {
        Collector(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            return show(tooltip, List.of(report()));
        }
    }

    static class Compass extends LeylineCompassBlockEntity implements IHaveGoggleInformation {
        Compass(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            return show(tooltip, List.of(report()));
        }
    }

    /** Goggles read every part of a rig's frame off its Extractor. */
    static class RigPart extends RigPartBlock implements IProxyHoveringInformation {
        RigPart(Properties properties) {
            super(properties);
        }

        @Override
        public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
            return RigPartBlock.middle(state, pos);
        }
    }
}
