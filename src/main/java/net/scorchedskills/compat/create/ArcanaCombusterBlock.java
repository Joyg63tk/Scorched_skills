package net.scorchedskills.compat.create;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.scorchedskills.arcana.ArcanaParticles;
import net.scorchedskills.machine.ArcanaPort;

/** Turns live Arcana into heat for what is on top of it, in place of a Blaze Burner. A redstone signal stops it. */
public class ArcanaCombusterBlock extends Block implements IBE<ArcanaCombusterBlockEntity>, IWrenchable, ArcanaPort {
    /** Create's own property: basins and fans read the heat of any block that has it. */
    public static final EnumProperty<HeatLevel> HEAT = BlazeBurnerBlock.HEAT_LEVEL;

    public ArcanaCombusterBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(HEAT, HeatLevel.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(HEAT));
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
        if (!level.isClientSide && level.getBlockEntity(pos.above()) instanceof BasinBlockEntity basin) basin.notifyChangeOfContents();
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
        if (level.isClientSide || type != CreateContent.ARCANA_COMBUSTER_ENTITY.get()) return null;
        return (l, pos, s, entity) -> ((ArcanaCombusterBlockEntity) entity).serverTick();
    }
}
