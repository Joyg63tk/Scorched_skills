package net.scorchedskills.machine;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidType;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.ArcanaEvents;
import net.scorchedskills.arcana.PlayerArcana;
import net.scorchedskills.network.ModNetwork;

/** Part of an Arcane Leyline. Breaking it gives nothing; Arcana comes out by hand or with an Arcana Extractor. */
public class LeylineBlock extends BaseEntityBlock {
    public static final MapCodec<LeylineBlock> CODEC = simpleCodec(LeylineBlock::new);
    /** Off once it has run dry, for good. */
    public static final BooleanProperty CHARGED = BooleanProperty.create("charged");

    public LeylineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(CHARGED, true));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CHARGED);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LeylineBlockEntity(pos, state);
    }

    /** Draws some Arcana into the player. Holding the button keeps drawing. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(player instanceof ServerPlayer p)) return InteractionResult.sidedSuccess(level.isClientSide);
        float perMb = SkillsConfig.ARCANA_PER_BUCKET.get() / (float) FluidType.BUCKET_VOLUME;
        PlayerArcana arcana = PlayerArcana.get(p);
        float room = PlayerArcana.max(p) - arcana.amount(p);
        // Less than one mB would round to nothing.
        if (room < perMb) {
            p.displayClientMessage(Component.translatable("message.scorched_skills.arcana_full"), true);
            return InteractionResult.CONSUME;
        }
        // The bit on top keeps 49.9999 from becoming 49.
        int mb = Leylines.drain(level, pos, Math.max(1, (int) (Math.min(room, SkillsConfig.LEYLINE_BY_HAND.get()) / perMb + 0.01)));
        if (mb <= 0) {
            p.displayClientMessage(Component.translatable("message.scorched_skills.leyline_empty"), true);
            return InteractionResult.CONSUME;
        }
        arcana.add(p, mb * perMb);
        ModNetwork.syncArcana(p);
        ArcanaEvents.trail((ServerLevel) level, Vec3.atCenterOf(pos), p.getBoundingBox().getCenter());
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1f, 1.2f);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(CHARGED) && random.nextInt(2) == 0 && level.getBlockState(pos.above()).isAir()) {
            level.addParticle(ParticleTypes.WITCH, pos.getX() + random.nextDouble(), pos.getY() + 1.05, pos.getZ() + random.nextDouble(), 0, 0.15, 0);
        }
    }
}
