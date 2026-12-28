package net.scorchedskills.compat.create;

import com.simibubi.create.content.decoration.encasing.EncasableBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.scorchedskills.machine.ArcanaPipeBlock;

/** The Arcana Pipe with Create: using a casing on it encases it, as with Create's own pipes. Other clicks do nothing here. */
public class EncasableArcanaPipeBlock extends ArcanaPipeBlock implements EncasableBlock {
    public EncasableArcanaPipeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return tryEncase(state, level, pos, stack, player, hand, hit);
    }
}
