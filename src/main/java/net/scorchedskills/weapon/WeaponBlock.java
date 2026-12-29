package net.scorchedskills.weapon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.scorchedskills.machine.ArcanaGlow;
import net.scorchedskills.machine.ArcanaPort;
import net.scorchedskills.machine.DeviceBlockEntity;
import org.jetbrains.annotations.Nullable;

/** A block of a mounted weapon. It remembers who placed it, whose allies and Soul Cores it leaves alone. */
public abstract class WeaponBlock extends BaseEntityBlock implements ArcanaPort {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    protected WeaponBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (placer instanceof Player player && level.getBlockEntity(pos) instanceof WeaponBlockEntity weapon) weapon.setOwner(player.getUUID());
    }

    /** Those made of several blocks pass Arcana on among them, and glow like pipes do. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (carriesArcana() && !oldState.is(this)) ArcanaGlow.check(level, pos);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (carriesArcana()) ArcanaGlow.check(level, pos);
        return state;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (l, pos, s, weapon) -> {
            if (weapon instanceof WeaponBlockEntity w) w.tick(l);
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return DeviceBlockEntity.read(level, pos, player);
    }
}
