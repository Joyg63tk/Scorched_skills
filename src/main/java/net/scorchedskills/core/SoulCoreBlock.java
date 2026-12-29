package net.scorchedskills.core;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.ArcanaParticles;
import net.scorchedskills.item.ModItems;
import net.scorchedskills.machine.ArcanaPort;
import org.jetbrains.annotations.Nullable;

public class SoulCoreBlock extends BaseEntityBlock implements ArcanaPort {
    public static final MapCodec<SoulCoreBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            CoreTier.CODEC.fieldOf("tier").forGetter(SoulCoreBlock::tier), propertiesCodec()).apply(i, SoulCoreBlock::new));
    /** On while the core works. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private final CoreTier tier;

    public SoulCoreBlock(CoreTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    public CoreTier tier() {
        return tier;
    }

    /** How many rings turn around the sphere, up to three. */
    public int rings() {
        return tier == CoreTier.MARK_1 ? 2 : 3;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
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
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return SoulCoreContent.soulCoreEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, SoulCoreContent.SOUL_CORE_ENTITY.get(),
                level.isClientSide ? (l, pos, s, core) -> core.spin().tick(s.getValue(LIT)) : SoulCoreBlockEntity::serverTick);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof Player player && level.getBlockEntity(pos) instanceof SoulCoreBlockEntity core) core.setOwner(player.getUUID());
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof SoulCoreBlockEntity core)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (stack.getItem() instanceof SoulLinkItem) {
            if (!level.isClientSide) {
                boolean bound = core.bind(player, stack);
                player.displayClientMessage(Component.translatable(bound
                        ? "message.scorched_skills.core_linked" : "message.scorched_skills.core_needs_link_upgrade"), true);
                if (bound) level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1f, 1.4f);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.is(ModItems.ARCANA_GEM.get())) {
            // Only the server knows the core's health. On a healthy core the gem opens the screen like anything else.
            if (level.isClientSide) return ItemInteractionResult.SUCCESS;
            if (core.repair(SkillsConfig.CORE_REPAIR_PER_GEM.get().floatValue()) > 0) {
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.BLOCKS, 1f, 1f);
                player.displayClientMessage(Component.translatable(core.isDisabled()
                                ? "message.scorched_skills.core_repaired_disabled" : "message.scorched_skills.core_repaired",
                        (int) Math.ceil(core.health()), (int) Math.ceil(core.maxHealth())), true);
            } else {
                open(core, player);
            }
            return ItemInteractionResult.SUCCESS;
        }
        if (FluidUtil.getFluidHandler(stack).isPresent()) {
            if (!level.isClientSide) FluidUtil.interactWithFluidHandler(player, hand, core.liquidInput());
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        // Items keep their own use, such as placing a block or shaft against the core. Whatever has none opens the screen.
        return stack.useOn(new UseOnContext(player, hand, hit)).consumesAction()
                ? ItemInteractionResult.sidedSuccess(level.isClientSide) : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SoulCoreBlockEntity core) open(core, player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void open(SoulCoreBlockEntity core, Player player) {
        if (player instanceof ServerPlayer p) p.openMenu(core);
    }

    /** Drops the slots. The tank and health stay with the dropped block, see its loot table. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof SoulCoreBlockEntity core) {
            for (int i = 0; i < core.items().getSlots(); i++) Block.popResource(level, pos, core.items().getStackInSlot(i));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        // Motes that the core draws in from all around.
        Vec3 center = Vec3.atCenterOf(pos);
        Vec3 off = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize().scale(1.2);
        ArcanaParticles.mote(level, center.x + off.x, center.y + off.y, center.z + off.z, -off.x * 0.03, -off.y * 0.03, -off.z * 0.03);
        if (random.nextInt(3) == 0) {
            level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + random.nextDouble(), pos.getY() + 1.05, pos.getZ() + random.nextDouble(), 0, 0.01, 0);
        }
    }
}
