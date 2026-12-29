package net.scorchedskills.material;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.scorchedskills.machine.ArcanaGlow;
import net.scorchedskills.machine.ArcanaPort;

/** A hull block with an Arcana Pipe inside, which carries live Arcana to all sides. */
public class ConduitPlateBlock extends Block implements ArcanaPort {
    public static final MapCodec<ConduitPlateBlock> CODEC = simpleCodec(ConduitPlateBlock::new);
    /** On while a working Soul Core feeds it. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public ConduitPlateBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    public boolean hasArcanaPort(BlockState state, Direction side) {
        return true;
    }

    @Override
    public boolean carriesArcana() {
        return true;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this)) ArcanaGlow.check(level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        ArcanaGlow.check(level, pos);
        return state;
    }
}
