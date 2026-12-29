package net.scorchedskills.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.scorchedskills.arcana.ArcanaParticles;
import org.jetbrains.annotations.Nullable;

/** Turns deaths nearby into liquid Arcana. Four pylons around it widen its reach, see PylonBlock. */
public class SoulCollectorBlock extends BaseEntityBlock {
    public static final MapCodec<SoulCollectorBlock> CODEC = simpleCodec(SoulCollectorBlock::new);

    /** While it has all its pylons. */
    public static final BooleanProperty FORMED = Extractor.FORMED;

    public SoulCollectorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FORMED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FORMED);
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
        if (level.isClientSide) return (l, pos, s, entity) -> drift(l, pos, s);
        return createTickerHelper(type, MachineContent.SOUL_COLLECTOR_ENTITY.get(), SoulCollectorBlockEntity::serverTick);
    }

    /** Pylons stand too far away to notice by themselves that it is gone. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);
        if (state.getValue(FORMED) && !newState.is(this)) PylonBlock.around(pos).keySet().forEach(at -> level.scheduleTick(at, MachineContent.PYLON.get(), 1));
    }

    /** Motes that sink into its top. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = (random.nextDouble() - 0.5) * 1.4, z = (random.nextDouble() - 0.5) * 1.4;
        ArcanaParticles.mote(level, pos.getX() + 0.5 + x, pos.getY() + 1.7, pos.getZ() + 0.5 + z, -x * 0.04, -0.03, -z * 0.04);
    }

    /** Souls that stream from pylon to pylon, and some of them into the Collector. */
    private static void drift(Level level, BlockPos pos, BlockState state) {
        if (!state.getValue(FORMED) || level.getGameTime() % 2 != 0) return;
        RandomSource random = level.random;
        int corner = random.nextInt(4);
        Vec3 from = pylonTop(pos, corner), to = random.nextInt(3) > 0 ? pylonTop(pos, corner + 1) : Vec3.atCenterOf(pos).add(0, 0.2, 0);
        // About what a mote travels in its life, as a multiple of its first speed.
        Vec3 speed = to.subtract(from).scale(1 / 20.0);
        from = from.offsetRandom(random, 0.3f);
        ArcanaParticles.mote(level, from.x, from.y, from.z, speed.x, speed.y, speed.z);
    }

    /** The crystal on one of the pylons, counted around the Collector. */
    private static Vec3 pylonTop(BlockPos pos, int corner) {
        int d = PylonBlock.DISTANCE;
        boolean east = (corner & 2) != 0, south = (corner + 1 & 2) != 0;
        return Vec3.atCenterOf(pos).add(east ? d : -d, 1.2, south ? d : -d);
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
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SoulCollectorBlockEntity collector) {
            MutableComponent message = Component.empty();
            for (Component line : collector.describe()) message.append(message.getSiblings().isEmpty() ? "" : " ").append(line);
            player.displayClientMessage(message, true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
