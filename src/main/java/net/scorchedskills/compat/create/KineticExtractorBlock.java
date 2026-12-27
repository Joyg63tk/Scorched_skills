package net.scorchedskills.compat.create;

import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.scorchedskills.machine.ArcanaPort;
import net.scorchedskills.machine.Extractor;
import net.scorchedskills.machine.MachineContent;

/** The Arcana Extractor with Create: a shaft on its back drives it. See Extractor. */
public class KineticExtractorBlock extends DirectionalKineticBlock implements IBE<KineticExtractorBlockEntity>, ArcanaPort {
    public KineticExtractorBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.DOWN));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection());
    }

    @Override
    public boolean hasArcanaPort(BlockState state, Direction side) {
        return side != state.getValue(FACING);
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING).getOpposite();
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return Extractor.useBucket(stack, level, pos, player, hand);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        Extractor.report(level, pos, state, player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public Class<KineticExtractorBlockEntity> getBlockEntityClass() {
        return KineticExtractorBlockEntity.class;
    }

    @Override
    @SuppressWarnings("unchecked")
    public BlockEntityType<? extends KineticExtractorBlockEntity> getBlockEntityType() {
        return (BlockEntityType<? extends KineticExtractorBlockEntity>) (BlockEntityType<?>) MachineContent.EXTRACTOR_ENTITY.get();
    }
}
