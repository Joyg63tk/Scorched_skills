package net.scorchedskills.compat.create;

import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.arcana.ArcanaParticles;
import net.scorchedskills.machine.ArcanaPort;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Turns live Arcana into rotation. Its shaft is on the side it faces. A redstone signal stops it. Up to three that
 * face the same way, one behind the other, join into a turbine: each still gives its own share, on one shaft.
 */
public class ArcanaDynoBlock extends DirectionalKineticBlock implements IBE<ArcanaDynoBlockEntity>, ArcanaPort {
    /** On while it turns. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    /** Dynos in a turbine. */
    public static final int LONGEST = 3;
    /** How far to look for the front of a line of Dynos. */
    private static final int LOOK = 64;

    /** Its place in a turbine. The shaft comes out of the front. */
    public enum Part implements StringRepresentable {
        SINGLE(false, false), FRONT(false, true), MIDDLE(true, true), BACK(true, false);

        /** Whether it is joined to the Dyno its shaft points at, and to the one behind it. */
        final boolean ahead, behind;

        Part(boolean ahead, boolean behind) {
            this.ahead = ahead;
            this.behind = behind;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public ArcanaDynoBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(LIT, false).setValue(PART, Part.SINGLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder.add(LIT, PART));
    }

    /** The place it should have now. Turbines are counted from the front of a line. */
    static Part place(Level level, BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        int ahead = 0;
        BlockPos.MutableBlockPos at = pos.mutable();
        while (ahead < LOOK) {
            at.move(facing);
            if (!level.isLoaded(at)) return state.getValue(PART);
            if (!inLine(level.getBlockState(at), facing)) break;
            ahead++;
        }
        BlockPos back = pos.relative(facing.getOpposite());
        if (!level.isLoaded(back)) return state.getValue(PART);
        int place = ahead % LONGEST;
        boolean behind = place < LONGEST - 1 && inLine(level.getBlockState(back), facing);
        return place > 0 ? behind ? Part.MIDDLE : Part.BACK : behind ? Part.FRONT : Part.SINGLE;
    }

    private static boolean inLine(BlockState state, Direction facing) {
        return state.getBlock() instanceof ArcanaDynoBlock && state.getValue(FACING) == facing;
    }

    /** All Dynos of the turbine that this one is in, or just this one. */
    static List<BlockPos> turbine(Level level, BlockPos pos, BlockState state) {
        List<BlockPos> all = new ArrayList<>(List.of(pos));
        Direction facing = state.getValue(FACING);
        for (boolean forward : new boolean[]{true, false}) {
            BlockState at = state;
            BlockPos next = pos;
            while (all.size() < LONGEST && (forward ? at.getValue(PART).ahead : at.getValue(PART).behind)) {
                next = next.relative(forward ? facing : facing.getOpposite());
                if (!level.isLoaded(next) || !inLine(at = level.getBlockState(next), facing)) break;
                all.add(next);
            }
        }
        return all;
    }

    /** Create reconnects a block whose shafts change. */
    @Override
    protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
        return super.areStatesKineticallyEquivalent(oldState, newState) && oldState.getValue(PART) == newState.getValue(PART);
    }

    /** Motes that stream along its sides toward the shaft. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        Vec3 out = Vec3.atLowerCornerOf(state.getValue(FACING).getNormal());
        // A random way off the shaft's axis.
        Vec3 aside = out.cross(new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian())).normalize();
        Vec3 from = Vec3.atCenterOf(pos).add(aside.scale(0.65)).add(out.scale(random.nextDouble() * 0.6 - 0.5));
        ArcanaParticles.mote(level, from.x, from.y, from.z, out.x * 0.04, out.y * 0.04, out.z * 0.04);
    }

    /** Lines its shaft up with one next to it, like Create's own motors. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction shaft = getPreferredFacing(context);
        if (shaft == null || (context.getPlayer() != null && context.getPlayer().isShiftKeyDown())) return super.getStateForPlacement(context);
        return defaultBlockState().setValue(FACING, shaft);
    }

    @Override
    public boolean hasArcanaPort(BlockState state, Direction side) {
        return side != state.getValue(FACING) || state.getValue(PART).ahead;
    }

    @Override
    public boolean sharesArcana(BlockState state, Direction side) {
        Direction facing = state.getValue(FACING);
        return side == facing ? state.getValue(PART).ahead : side == facing.getOpposite() && state.getValue(PART).behind;
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING) || state.getValue(PART).behind && face == state.getValue(FACING).getOpposite();
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hideStressImpact() {
        return true;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    public Class<ArcanaDynoBlockEntity> getBlockEntityClass() {
        return ArcanaDynoBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ArcanaDynoBlockEntity> getBlockEntityType() {
        return CreateContent.ARCANA_DYNO_ENTITY.get();
    }
}
