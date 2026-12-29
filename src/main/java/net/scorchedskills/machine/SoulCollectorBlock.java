package net.scorchedskills.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.scorchedskills.arcana.ArcanaParticles;
import org.jetbrains.annotations.Nullable;

/** Turns deaths nearby into liquid Arcana. */
public class SoulCollectorBlock extends BaseEntityBlock {
    public static final MapCodec<SoulCollectorBlock> CODEC = simpleCodec(SoulCollectorBlock::new);

    public SoulCollectorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return MachineContent.collectorEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, MachineContent.SOUL_COLLECTOR_ENTITY.get(), SoulCollectorBlockEntity::serverTick);
    }

    /** Motes that sink into its top. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = (random.nextDouble() - 0.5) * 1.4, z = (random.nextDouble() - 0.5) * 1.4;
        ArcanaParticles.mote(level, pos.getX() + 0.5 + x, pos.getY() + 1.7, pos.getZ() + 0.5 + z, -x * 0.04, -0.03, -z * 0.04);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (FluidUtil.getFluidHandler(stack).isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SoulCollectorBlockEntity collector) {
            FluidUtil.interactWithFluidHandler(player, hand, collector.output());
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!MachineContent.readsByHand(player)) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SoulCollectorBlockEntity collector) player.displayClientMessage(collector.report(), true);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
