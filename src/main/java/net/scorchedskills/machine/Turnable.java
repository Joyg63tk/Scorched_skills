package net.scorchedskills.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * A block with a direction, which a wrench turns: a quarter around the side that was clicked, as with Create's own blocks.
 * Create itself only knows blocks that are made for it, which ours can't be, since they work without it too.
 */
public interface Turnable {
    TagKey<Item> WRENCHES = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "tools/wrench"));
    ResourceLocation CREATE_WRENCH = ResourceLocation.fromNamespaceAndPath("create", "wrench");
    /** Create's sound for it. */
    ResourceLocation TURN_SOUND = ResourceLocation.fromNamespaceAndPath("create", "wrench_rotate");

    /**
     * Turns the block, along with those it is joined to where that is the only way that makes sense.
     * Only called on the server. Returns whether anything changed.
     */
    boolean turn(Level level, BlockPos pos, BlockState state, Direction clicked);

    /** This direction after a quarter turn around the clicked side. The same if it points along that. */
    static Direction turned(Direction direction, Direction clicked) {
        return direction.getAxis() == clicked.getAxis() ? direction : direction.getClockWise(clicked.getAxis());
    }

    /** Before the block's own use, which would tell what it does. Sneaking is left to the wrench, which picks blocks up then. */
    static void onUse(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockState state = level.getBlockState(event.getPos());
        if (!(state.getBlock() instanceof Turnable block) || event.getFace() == null || event.getEntity().isSecondaryUseActive() || !event.getEntity().mayBuild()) return;
        if (!event.getItemStack().is(WRENCHES) && !BuiltInRegistries.ITEM.getKey(event.getItemStack().getItem()).equals(CREATE_WRENCH)) return;
        if (!level.isClientSide && block.turn(level, event.getPos(), state, event.getFace())) {
            SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getOptional(TURN_SOUND).orElse(SoundEvents.ITEM_FRAME_ROTATE_ITEM);
            level.playSound(null, event.getPos(), sound, SoundSource.BLOCKS, 1, level.random.nextFloat() + 0.5f);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        event.setCanceled(true);
    }
}
