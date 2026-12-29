package net.scorchedskills.compat.create;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.defense.BarrierBlockEntity;
import net.scorchedskills.defense.InterceptorBlockEntity;
import net.scorchedskills.defense.VeilBlockEntity;
import net.scorchedskills.fuel.RefinerBlock;
import net.scorchedskills.fuel.RefinerBlockEntity;
import net.scorchedskills.fuel.RefineryBlockEntity;
import net.scorchedskills.fuel.RefineryPartBlock;
import net.scorchedskills.lift.KeelBlockEntity;
import net.scorchedskills.lift.SkidBlockEntity;
import net.scorchedskills.machine.LeylineCompassBlockEntity;
import net.scorchedskills.machine.RigPartBlock;
import net.scorchedskills.machine.SoulCollectorBlockEntity;
import net.scorchedskills.weapon.FireControlBlockEntity;
import net.scorchedskills.weapon.LanceBlockEntity;
import net.scorchedskills.weapon.MortarBlockEntity;
import net.scorchedskills.weapon.RepeaterBlockEntity;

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
            return show(tooltip, describe());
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

    static class Refiner extends RefinerBlockEntity implements IHaveGoggleInformation {
        Refiner(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            return show(tooltip, describe());
        }
    }

    static class Refinery extends RefineryBlockEntity implements IHaveGoggleInformation {
        Refinery(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            return show(tooltip, describe());
        }
    }

    /** Goggles read the upper half off the lower one. */
    static class TallRefiner extends RefinerBlock implements IProxyHoveringInformation {
        TallRefiner(Properties properties) {
            super(properties);
        }

        @Override
        public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
            return RefinerBlock.lower(state, pos);
        }
    }

    /** Goggles read every part of a Refinery off its middle. */
    static class RefineryPart extends RefineryPartBlock implements IProxyHoveringInformation {
        RefineryPart(Properties properties) {
            super(properties);
        }

        @Override
        public BlockPos getInformationSource(Level level, BlockPos pos, BlockState state) {
            return RefineryPartBlock.middle(state, pos);
        }
    }

    static class Keel extends KeelBlockEntity implements IHaveGoggleInformation {
        Keel(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            return show(tooltip, describe());
        }
    }

    static class Skid extends SkidBlockEntity implements IHaveGoggleInformation {
        Skid(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            return show(tooltip, describe());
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

    static class Barrier extends BarrierBlockEntity implements IHaveGoggleInformation {
        Barrier(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            return show(tooltip, describe());
        }
    }

    static class Interceptor extends InterceptorBlockEntity implements IHaveGoggleInformation {
        Interceptor(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            return show(tooltip, describe());
        }
    }

    static class Veil extends VeilBlockEntity implements IHaveGoggleInformation {
        Veil(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            return show(tooltip, describe());
        }
    }

    static class Repeater extends RepeaterBlockEntity implements IHaveGoggleInformation {
        Repeater(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            return show(tooltip, describe());
        }
    }

    static class Lance extends LanceBlockEntity implements IHaveGoggleInformation {
        Lance(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            return show(tooltip, describe());
        }
    }

    static class Mortar extends MortarBlockEntity implements IHaveGoggleInformation {
        Mortar(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            return show(tooltip, describe());
        }
    }

    static class FireControl extends FireControlBlockEntity implements IHaveGoggleInformation {
        FireControl(BlockPos pos, BlockState state) {
            super(pos, state);
        }

        @Override
        public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
            return show(tooltip, describe());
        }
    }
}
