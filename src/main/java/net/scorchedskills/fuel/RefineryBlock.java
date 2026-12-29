package net.scorchedskills.fuel;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.scorchedskills.arcana.ArcanaParticles;
import net.scorchedskills.machine.ArcanaPort;
import org.jetbrains.annotations.Nullable;

/** The middle of the bottom layer of an Arcanojet Refinery. It joins the blocks around it once they are all there, see RefineryShape. */
public class RefineryBlock extends BaseEntityBlock implements ArcanaPort {
    public static final MapCodec<RefineryBlock> CODEC = simpleCodec(RefineryBlock::new);
    /** Whether the blocks around it are joined to it. */
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");
    /** While it works. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public RefineryBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FORMED, false).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FORMED, LIT);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public boolean hasArcanaPort(BlockState state, Direction side) {
        return state.getValue(FORMED) && RefineryShape.takesArcana(0, side);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return FuelContent.refineryEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, FuelContent.REFINERY_ENTITY.get(), (l, pos, s, refinery) -> refinery.tick(l, s));
    }

    /** Motes that climb the column and escape at the top. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        for (int i = 0; i < 3; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            ArcanaParticles.mote(level, pos.getX() + 0.5 + Math.cos(angle) * 0.6, pos.getY() + 1 + random.nextDouble() * 1.5,
                    pos.getZ() + 0.5 + Math.sin(angle) * 0.6, 0, 0.05, 0);
        }
        ArcanaParticles.mote(level, pos.getX() + 0.5, pos.getY() + 4.05, pos.getZ() + 0.5, (random.nextDouble() - 0.5) * 0.02, 0.05, (random.nextDouble() - 0.5) * 0.02);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return FuelMachineBlockEntity.useBucket(stack, level, pos, player, hand);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return FuelMachineBlockEntity.read(level, pos, player);
    }
}
