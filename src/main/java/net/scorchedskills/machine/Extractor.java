package net.scorchedskills.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.ArcanaParticles;
import net.scorchedskills.core.AttackTarget;
import net.scorchedskills.core.CoreShield;
import net.scorchedskills.core.SoulCoreBlockEntity;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.material.MagitekContent;
import org.jetbrains.annotations.Nullable;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * How an Arcana Extractor works, apart from what block it is: with Create installed it is a kinetic block that
 * rotation can drive, without Create a plain one. Both run on live Arcana.
 */
public final class Extractor implements AttackTarget.Owner {
    /** On while it works. Both kinds of block have it. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** On while a complete frame makes it a rig, see RigShape. Both kinds of block have it. */
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");
    /** The rotation speed at which it works at its normal rate. */
    public static final float NORMAL_RPM = 64f;
    private static final int TANK_BUCKETS = 8;
    /** Blocks in front of it that it reaches, so that a vehicle can hover over a leyline. */
    private static final int REACH = 5;
    /** The frame of a rig takes up one of these. */
    private static final int RIG_REACH = 6;
    private static final int WORK_TICKS = 10;
    /** A multiple of WORK_TICKS. */
    private static final int FRENZY_TICKS = 20;
    /** Time without a blow before it starts to mend, one health per second. */
    private static final int MEND_AFTER_TICKS = 200;

    public enum Status { WORKING, NO_LEYLINE, NO_POWER, FULL }

    /** The block entity of either kind. */
    public interface Holder {
        Extractor extractor();

        /** Called after it became a rig, or stopped being one. */
        default void resized() {}
    }

    private final BlockEntity entity;
    private final LiquidOutput output;
    private final ArcanaInput power = new ArcanaInput();
    private final Spin spin = new Spin();
    private Status status = Status.NO_LEYLINE;
    /** What is left of work worth less than a whole mB. */
    private float rest;
    /** mB drawn since the last Leyline Shard. */
    private int towardShard;
    /** Damage taken by monsters. */
    private float wounds;
    private long lastStruck;
    @Nullable
    private AttackTarget target;

    public Extractor(BlockEntity entity) {
        this.entity = entity;
        output = new LiquidOutput(TANK_BUCKETS, entity::setChanged);
    }

    public LiquidOutput output() {
        return output;
    }

    /** How far its claw has turned, on the client. */
    public Spin spin() {
        return spin;
    }

    public Status status() {
        return status;
    }

    /** Runs every tick on the server. Rotation comes first; without any it takes live Arcana. */
    public void tick(Level level, BlockPos pos, BlockState state, float rpm) {
        if (target != null) target.follow();
        if (level.getGameTime() % WORK_TICKS != 0) return;
        state = checkFrame(level, pos, state);
        output.push(level, pos);
        if (isRig()) RigShape.forEach(pos, RigShape.facing(state), (at, part) -> output.push(level, at));
        status = work(level, pos, state, Math.abs(rpm));
        boolean lit = status == Status.WORKING;
        // Nothing around it depends on the glow, so only clients hear of it.
        if (state.getValue(LIT) != lit) level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        if (level.getGameTime() % FRENZY_TICKS == 0) frenzy(level);
    }

    public boolean isRig() {
        return RigShape.isRig(entity.getBlockState());
    }

    /** How many Extractors it is worth, in work, power, tank and health. */
    public float size() {
        return isRig() ? SkillsConfig.RIG_SIZE.get().floatValue() : 1f;
    }

    /** Joins the frame around it once it is complete, and lets go of it when a block of it is gone. Returns its state after that. */
    private BlockState checkFrame(Level level, BlockPos pos, BlockState state) {
        // Half of the frame may be in a chunk that is not there.
        if (!RigShape.isLoaded(level, pos)) return state;
        Direction facing = RigShape.facing(state);
        if (isRig()) {
            if (RigShape.isWhole(level, pos, facing)) return state;
            state = setFormed(level, pos, state, false);
            RigShape.comeApart(level, pos);
            return state;
        }
        if (!RigShape.missing(level, pos, facing).isEmpty()) return state;
        // The parts look for this, so it comes first.
        state = setFormed(level, pos, state, true);
        RigShape.join(level, pos, facing);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.8f, 1.2f);
        if (level instanceof ServerLevel s) {
            s.sendParticles(ArcanaParticles.MOTE.get(), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 80, 0.9, 0.9, 0.9, 0.02);
        }
        return state;
    }

    private BlockState setFormed(Level level, BlockPos pos, BlockState state, boolean formed) {
        float before = size();
        level.setBlock(pos, state.setValue(FORMED, formed), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        // As worn as it was.
        wounds *= size() / before;
        fitTank();
        entity.setChanged();
        if (entity instanceof Holder h) h.resized();
        return level.getBlockState(pos);
    }

    /** What is over the size of a smaller tank stays in it until something takes it. */
    private void fitTank() {
        output.resize(Math.round(TANK_BUCKETS * size()));
    }

    public int tankCapacity() {
        fitTank();
        return output.getTankCapacity(0);
    }

    /** While it taps a leyline, monsters nearby come for it. */
    private void frenzy(Level level) {
        if (wounds > 0 && level.getGameTime() - lastStruck > MEND_AFTER_TICKS) {
            wounds = Math.max(0f, wounds - 1f);
            entity.setChanged();
        }
        if (status != Status.WORKING || SkillsConfig.FRENZY_RADIUS.get() <= 0) {
            dropTarget();
            return;
        }
        if ((target == null || target.isRemoved()) && level instanceof ServerLevel s) target = AttackTarget.spawn(s, this);
        if (target != null) FrenzyEffect.stir(level, target);
    }

    private void dropTarget() {
        if (target != null) target.discard();
        target = null;
    }

    @Nullable
    public AttackTarget target() {
        return target;
    }

    @Override
    public BlockPos getBlockPos() {
        return entity.getBlockPos();
    }

    @Override
    public boolean isRemoved() {
        return entity.isRemoved();
    }

    /** Mobs can strike a rig at any part of its frame. */
    @Override
    public boolean covers(BlockPos pos) {
        Level level = entity.getLevel();
        if (pos.equals(getBlockPos())) return true;
        BlockState state = level == null ? null : level.getBlockState(pos);
        return state != null && state.getBlock() instanceof RigPartBlock && RigPartBlock.middle(state, pos).equals(getBlockPos());
    }

    @Override
    public AABB body() {
        AABB block = new AABB(getBlockPos());
        return isRig() ? block.inflate(1) : block;
    }

    /** On a vehicle with a working Soul Core, the core takes the blow. */
    @Override
    public float struck(LivingEntity attacker, float damage, BlockPos where) {
        Level level = entity.getLevel();
        SoulCoreBlockEntity core = CoreShield.coreOn(level, Vehicles.at(level, getBlockPos()));
        if (core != null) return CoreShield.hit(core, attacker, damage, where);
        damage(damage);
        return damage;
    }

    public float maxHealth() {
        return SkillsConfig.EXTRACTOR_HEALTH.get().floatValue() * size();
    }

    public float health() {
        return Math.max(0f, maxHealth() - wounds);
    }

    /** Wears it down. At no health it breaks and drops itself, but what was in its tank is lost. */
    public void damage(float amount) {
        Level level = entity.getLevel();
        if (amount <= 0 || level == null || isRemoved()) return;
        wounds += amount;
        lastStruck = level.getGameTime();
        entity.setChanged();
        if (health() > 0) {
            level.playSound(null, getBlockPos(), SoundEvents.NETHERITE_BLOCK_HIT, SoundSource.BLOCKS, 1f, 0.8f);
        } else {
            dropTarget();
            level.destroyBlock(getBlockPos(), true);
        }
    }

    private Status work(Level level, BlockPos pos, BlockState state, float rpm) {
        BlockPos leyline = findLeyline(level, pos, state.getValue(BlockStateProperties.FACING));
        if (leyline == null || Leylines.left(level, leyline) <= 0) return Status.NO_LEYLINE;
        if (output.room() <= 0) return Status.FULL;
        float pace = rpm / NORMAL_RPM;
        if (rpm <= 0) {
            float cost = SkillsConfig.EXTRACTOR_SOURCE.get().floatValue() * size() * WORK_TICKS / 20f;
            pace = cost <= 0 ? 1f : power.draw(level, pos, cost, WORK_TICKS) / cost;
        }
        if (pace <= 0) return Status.NO_POWER;
        rest += SkillsConfig.EXTRACTOR_RATE.get().floatValue() * size() * WORK_TICKS / 20f * pace;
        int whole = (int) rest;
        rest -= whole;
        int drawn = Leylines.drain(level, leyline, Math.min(whole, output.room()));
        output.make(drawn);
        shards(level, pos, state, drawn);
        if (level instanceof ServerLevel s) {
            Vec3 at = Vec3.atCenterOf(leyline);
            s.sendParticles(ArcanaParticles.MOTE.get(), at.x, at.y, at.z, 6, 0.4, 0.4, 0.4, 0.03);
            if (level.getGameTime() % (WORK_TICKS * 4) == 0) level.playSound(null, leyline, SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, 0.3f, 0.6f);
        }
        return Status.WORKING;
    }

    /** Gives a Leyline Shard for every so much drawn: into a container that touches it, or else out of its back. */
    private void shards(Level level, BlockPos pos, BlockState state, int drawn) {
        int every = SkillsConfig.LEYLINE_SHARD_EVERY.get();
        if (every <= 0) return;
        towardShard += drawn;
        entity.setChanged();
        if (towardShard < every) return;
        ItemStack made = new ItemStack(MagitekContent.LEYLINE_SHARD.get(), towardShard / every);
        towardShard %= every;
        List<BlockPos> blocks = new ArrayList<>(List.of(pos));
        if (isRig()) RigShape.forEach(pos, RigShape.facing(state), (part, s) -> blocks.add(part));
        for (BlockPos block : blocks) {
            for (Direction d : Direction.values()) {
                if (made.isEmpty()) return;
                BlockPos next = block.relative(d);
                IItemHandler to = level.isLoaded(next) ? level.getCapability(Capabilities.ItemHandler.BLOCK, next, d.getOpposite()) : null;
                if (to != null) made = ItemHandlerHelper.insertItem(to, made, false);
            }
        }
        if (made.isEmpty()) return;
        Vec3 at = Vehicles.toWorld(level, Vec3.atCenterOf(pos.relative(RigShape.facing(state).getOpposite(), isRig() ? 2 : 1)));
        ItemEntity item = new ItemEntity(level, at.x, at.y, at.z, made, 0, 0, 0);
        // Extractors run unattended for hours.
        item.setUnlimitedLifetime();
        level.addFreshEntity(item);
    }

    /** The first block in front of it, if that is a leyline. On a vehicle it looks out into the world. */
    @Nullable
    public static BlockPos findLeyline(Level level, BlockPos pos, Direction facing) {
        int reach = RigShape.isRig(level.getBlockState(pos)) ? RIG_REACH : REACH;
        for (int i = 1; i <= reach; i++) {
            BlockPos at = BlockPos.containing(Vehicles.toWorld(level, Vec3.atCenterOf(pos.relative(facing, i))));
            if (!level.isLoaded(at)) return null;
            BlockState state = level.getBlockState(at);
            if (state.getBlock() instanceof LeylineBlock) return at;
            if (state.blocksMotion()) return null;
        }
        return null;
    }

    /** Motes that the drill pulls in while it works. */
    public static void animate(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        Vec3 out = Vec3.atLowerCornerOf(state.getValue(BlockStateProperties.FACING).getNormal());
        boolean rig = RigShape.isRig(state);
        for (int i = 0; i < (rig ? 5 : 1); i++) {
            Vec3 from = Vec3.atCenterOf(pos).add(out.scale(rig ? 2.2 : 1.1)).offsetRandom(random, rig ? 1.8f : 0.8f);
            Vec3 pull = out.scale(rig ? -0.07 : -0.04);
            ArcanaParticles.mote(level, from.x, from.y, from.z, pull.x, pull.y, pull.z);
        }
    }

    /** The Extractor here, or the one whose frame this block is in. */
    @Nullable
    public static Extractor at(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        BlockPos middle = state.getBlock() instanceof RigPartBlock ? RigPartBlock.middle(state, pos) : pos;
        return level.isLoaded(middle) && level.getBlockEntity(middle) instanceof Holder h ? h.extractor() : null;
    }

    /** Fills a bucket from its tank, for a player who uses one on it. */
    public static ItemInteractionResult useBucket(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand) {
        if (FluidUtil.getFluidHandler(stack).isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        Extractor extractor = level.isClientSide ? null : at(level, pos);
        if (extractor != null) FluidUtil.interactWithFluidHandler(player, hand, extractor.output);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** What a player can read off it. Amounts are in mB. */
    public record Readout(Status status, int tank, int leyline, int health) {
        public static final Readout NONE = new Readout(Status.NO_LEYLINE, 0, 0, 0);

        public String key() {
            return status.name().toLowerCase(Locale.ROOT);
        }

        public void save(CompoundTag tag) {
            tag.putIntArray("readout", new int[]{status.ordinal(), tank, leyline, health});
        }

        public static Readout load(CompoundTag tag) {
            int[] values = tag.getIntArray("readout");
            return values.length == 4 ? new Readout(Status.values()[values[0]], values[1], values[2], values[3]) : NONE;
        }
    }

    /** Only the server knows this. */
    public Readout readout() {
        Level level = entity.getLevel();
        if (level == null) return Readout.NONE;
        BlockPos leyline = findLeyline(level, getBlockPos(), entity.getBlockState().getValue(BlockStateProperties.FACING));
        return new Readout(status, output.amount(), leyline == null ? 0 : Leylines.left(level, leyline), (int) Math.ceil(health()));
    }

    /** Tells a player who uses it with an empty hand, for games without Create and its goggles. */
    public static void report(Level level, BlockPos pos, Player player) {
        Extractor extractor = level.isClientSide ? null : at(level, pos);
        if (extractor == null) return;
        Readout r = extractor.readout();
        MutableComponent message = Component.translatable("message.scorched_skills.extractor." + r.key(),
                r.tank(), r.leyline(), r.health(), (int) extractor.maxHealth());
        Component frame = extractor.describeFrame();
        player.displayClientMessage(frame == null ? message : message.append(" ").append(frame), true);
    }

    /** What it is worth as a rig, or how far its frame is. Nothing if it has none. Clients know this too. */
    @Nullable
    public Component describeFrame() {
        if (isRig()) return Component.translatable("gui.scorched_skills.extractor.rig", new DecimalFormat("0.#").format(size()));
        Level level = entity.getLevel();
        if (level == null) return null;
        Map<Block, Integer> missing = RigShape.missing(level, getBlockPos(), RigShape.facing(entity.getBlockState()));
        if (missing.values().stream().mapToInt(i -> i).sum() == RigShape.BLOCKS) return null;
        MutableComponent list = Component.empty();
        missing.forEach((block, count) -> {
            if (!list.getSiblings().isEmpty()) list.append(", ");
            list.append(Component.translatable("gui.scorched_skills.extractor.rig_block", count, block.getName()));
        });
        return Component.translatable("gui.scorched_skills.extractor.rig_missing", list);
    }

    public void save(CompoundTag tag, HolderLookup.Provider registries) {
        output.save(tag, registries);
        tag.putFloat("rest", rest);
        tag.putInt("toward_shard", towardShard);
        tag.putFloat("wounds", wounds);
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        fitTank();
        output.load(tag, registries);
        rest = tag.getFloat("rest");
        towardShard = tag.getInt("toward_shard");
        wounds = tag.getFloat("wounds");
    }
}
