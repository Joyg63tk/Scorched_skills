package net.scorchedskills.compat.create;

import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.arcana.ArcanaParticles;
import net.scorchedskills.machine.ArcanaPort;

/** Turns live Arcana into rotation. Its shaft is on the side it faces. A redstone signal stops it. */
public class ArcanaDynoBlock extends DirectionalKineticBlock implements IBE<ArcanaDynoBlockEntity>, ArcanaPort {
    /** On while it turns. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public ArcanaDynoBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(LIT));
    }

    /** Motes that stream along its sides toward the shaft. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        Vec3 out = Vec3.atLowerCornerOf(state.getValue(FACING).getNormal());
        // A random way off the shaft's axis.
        Vec3 aside = out.cross(new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian())).normalize();
        Vec3 from = Vec3.atCenterOf(pos).add(aside.scale(0.65)).add(out.scale(random.nextDouble() * 0.6 - 0.5));
        ArcanaParticles.mote(level, from.x, from.y, from.z, out.x * 0.04, out.y * 0.04, out.z * 0.04);
    }

    /** Lines its shaft up with one next to it, like Create's own motors. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction shaft = getPreferredFacing(context);
        if (shaft == null || (context.getPlayer() != null && context.getPlayer().isShiftKeyDown())) return super.getStateForPlacement(context);
        return defaultBlockState().setValue(FACING, shaft);
    }

    @Override
    public boolean hasArcanaPort(BlockState state, Direction side) {
        return side != state.getValue(FACING);
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hideStressImpact() {
        return true;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public Class<ArcanaDynoBlockEntity> getBlockEntityClass() {
        return ArcanaDynoBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ArcanaDynoBlockEntity> getBlockEntityType() {
        return CreateContent.ARCANA_DYNO_ENTITY.get();
    }
}
