package net.scorchedskills.compat.create;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.scorchedskills.arcana.ArcanaParticles;
import net.scorchedskills.machine.ArcanaPort;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/** Turns live Arcana into heat for what is on top of it, in place of a Blaze Burner. A redstone signal stops it. Those under one boiler look like a single bed of coals, but each still works on its own. */
public class ArcanaCombusterBlock extends Block implements IBE<ArcanaCombusterBlockEntity>, IWrenchable, ArcanaPort {
    /** Create's own property: basins and fans read the heat of any block that has it. */
    public static final EnumProperty<HeatLevel> HEAT = BlazeBurnerBlock.HEAT_LEVEL;

    /** The sides where it is one with the Combuster next to it. */
    public static final Map<Direction, BooleanProperty> JOINED = PipeBlock.PROPERTY_BY_DIRECTION;

    public ArcanaCombusterBlock(Properties properties) {
        super(properties);
        BlockState state = defaultBlockState().setValue(HEAT, HeatLevel.NONE);
        for (Direction side : Direction.Plane.HORIZONTAL) state = state.setValue(JOINED.get(side), false);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(HEAT, PipeBlock.NORTH, PipeBlock.EAST, PipeBlock.SOUTH, PipeBlock.WEST));
    }

    /** The state with the sides that belong to the same bed: a Combuster is there, and one tank is above both. */
    static BlockState join(BlockState state, Level level, BlockPos pos) {
        BlockPos tank = tank(level, pos);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = pos.relative(side);
            boolean joined = tank != null && level.isLoaded(next) && level.getBlockState(next).getBlock() instanceof ArcanaCombusterBlock && tank.equals(tank(level, next));
            state = state.setValue(JOINED.get(side), joined);
        }
        return state;
    }

    /** Where the tank on top of it is controlled from, which is the same for all blocks of one tank. */
    @Nullable
    private static BlockPos tank(Level level, BlockPos pos) {
        return level.getBlockEntity(pos.above()) instanceof FluidTankBlockEntity tank ? tank.getController() : null;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state;
        for (Direction side : Direction.Plane.HORIZONTAL) turned = turned.setValue(JOINED.get(rotation.rotate(side)), state.getValue(JOINED.get(side)));
        return turned;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState turned = state;
        for (Direction side : Direction.Plane.HORIZONTAL) turned = turned.setValue(JOINED.get(mirror.mirror(side)), state.getValue(JOINED.get(side)));
        return turned;
    }

    /** Everything but the top, where the heat comes out. */
    @Override
    public boolean hasArcanaPort(BlockState state, Direction side) {
        return side != Direction.UP;
    }

    /** Tells a basin that its heat changed, which may let a recipe start. Boilers notice by themselves. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        boolean sameHeat = oldState.is(this) && oldState.getValue(HEAT) == state.getValue(HEAT);
        if (!level.isClientSide && !sameHeat && level.getBlockEntity(pos.above()) instanceof BasinBlockEntity basin) basin.notifyChangeOfContents();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        HeatLevel heat = state.getValue(HEAT);
        if (heat == HeatLevel.NONE) return;
        double x = pos.getX() + 0.5, y = pos.getY() + 0.8, z = pos.getZ() + 0.5;
        level.addParticle(heat == HeatLevel.SEETHING ? ParticleTypes.SOUL_FIRE_FLAME : ArcanaParticles.MOTE.get(),
                x + (random.nextDouble() - 0.5) * 0.6, y, z + (random.nextDouble() - 0.5) * 0.6, 0, 0.02, 0);
        if (random.nextInt(12) == 0) {
            level.playLocalSound(x, y, z, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.6f, heat == HeatLevel.SEETHING ? 1.4f : 1f, false);
        }
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public Class<ArcanaCombusterBlockEntity> getBlockEntityClass() {
        return ArcanaCombusterBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ArcanaCombusterBlockEntity> getBlockEntityType() {
        return CreateContent.ARCANA_COMBUSTER_ENTITY.get();
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (type != CreateContent.ARCANA_COMBUSTER_ENTITY.get()) return null;
        if (level.isClientSide) return (l, pos, s, entity) -> ((ArcanaCombusterBlockEntity) entity).spin().tick(s.getValue(HEAT) != HeatLevel.NONE);
        return (l, pos, s, entity) -> ((ArcanaCombusterBlockEntity) entity).serverTick();
    }
}
