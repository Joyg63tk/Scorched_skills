package net.scorchedskills.compat.create;

import com.simibubi.create.api.contraption.transformable.TransformableBlock;
import com.simibubi.create.api.schematic.requirement.SpecialBlockItemRequirement;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.decoration.encasing.EncasedBlock;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlockRotation;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.scorchedskills.machine.ArcanaGlow;
import net.scorchedskills.machine.ArcanaPipeBlock;
import net.scorchedskills.machine.MachineContent;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * An Arcana Pipe inside a casing. It works like Create's encased pipes: it keeps the connections it had, its other sides
 * stay closed to pipes placed later, a wrench takes the casing off, and casings are not used up.
 */
public class EncasedArcanaPipeBlock extends ArcanaPipeBlock implements EncasedBlock, IWrenchable, SpecialBlockItemRequirement, TransformableBlock {
    private final Supplier<Block> casing;

    public EncasedArcanaPipeBlock(Properties properties, Supplier<Block> casing) {
        super(properties);
        this.casing = casing;
    }

    @Override
    public Block getCasing() {
        return casing.get();
    }

    @Override
    public void handleEncasing(BlockState state, Level level, BlockPos pos, ItemStack heldItem, Player player, InteractionHand hand, BlockHitResult ray) {
        level.setBlockAndUpdate(pos, withPropertiesOf(state));
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos pos = context.getClickedPos();
        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, getId(state));
        level.setBlockAndUpdate(pos, updateFromNeighbourShapes(MachineContent.ARCANA_PIPE.get().withPropertiesOf(state), level, pos));
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hasArcanaPort(BlockState state, Direction side) {
        return state.getValue(PROPERTY_BY_DIRECTION.get(side));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        ArcanaGlow.check(level, pos);
        return state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.block();
    }

    /** The casing hides them. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {}

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        return new ItemStack(MachineContent.ARCANA_PIPE.get());
    }

    @Override
    public ItemRequirement getRequiredItems(BlockState state, @Nullable BlockEntity entity) {
        return ItemRequirement.of(MachineContent.ARCANA_PIPE.get().defaultBlockState(), entity);
    }

    @Override
    public BlockState transform(BlockState state, StructureTransform transform) {
        return FluidPipeBlockRotation.transform(state, transform);
    }
}
