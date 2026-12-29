package net.scorchedskills.fuel;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.scorchedskills.machine.ArcanaInput;
import net.scorchedskills.machine.LiquidOutput;
import net.scorchedskills.machine.MachineContent;
import net.scorchedskills.machine.Spin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** What the Arcana Refiner and the Arcanojet Refinery share: live Arcana goes in, fuel comes out. Its block has LIT. */
public abstract class FuelMachineBlockEntity extends BlockEntity {
    protected static final int WORK_TICKS = 10;
    /** A multiple of WORK_TICKS. */
    private static final int SYNC_TICKS = 20;
    /** Progress this close to a batch counts as one, to allow for rounding. */
    private static final float DONE = 0.999f;

    public enum Status { WORKING, NO_ARCANA, STOPPED, FULL, NO_FUEL, INCOMPLETE }

    protected final LiquidOutput output;
    private final ArcanaInput power = new ArcanaInput();
    private final Spin spin = new Spin();
    private Status status = Status.NO_ARCANA;
    /** How much of the next batch is paid for. */
    private float progress;
    /** What clients were told last. */
    private int sent;

    protected FuelMachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int buckets, FuelContent.Fuel product) {
        super(type, pos, state);
        output = new LiquidOutput(buckets, this::setChanged, product.still());
    }

    /** Arcana per second at full pace. */
    protected abstract float arcana();

    /** The fuel it makes, in mB per second at full pace. */
    protected abstract double rate();

    /** Whether a redstone signal stops it. */
    protected abstract boolean stopped(Level level);

    /** Fills what touches it. */
    protected abstract void push(Level level);

    /** What pipes and buckets reach. */
    public abstract IFluidHandler tanks();

    protected boolean complete() {
        return true;
    }

    /** mB of what goes in that is there. */
    protected int stock() {
        return 0;
    }

    /** What goes in, in mB per second at full pace. */
    protected double intake() {
        return 0;
    }

    protected void use(int mb) {}

    public LiquidOutput output() {
        return output;
    }

    public Status status() {
        return status;
    }

    public Spin spin() {
        return spin;
    }

    /** Runs every tick, on the server and on clients. */
    public void tick(Level level, BlockState state) {
        if (level.isClientSide) {
            spin.tick(state.getValue(BlockStateProperties.LIT));
            return;
        }
        if (level.getGameTime() % WORK_TICKS != 0) return;
        push(level);
        status = work(level);
        boolean lit = status == Status.WORKING;
        light(level, lit);
        if (level.getGameTime() % SYNC_TICKS != 0) return;
        int now = Objects.hash(status.ordinal(), output.amount(), stock());
        if (now == sent) return;
        sent = now;
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Nothing around it depends on the glow, so only clients hear of it. */
    protected void light(Level level, boolean lit) {
        BlockState state = getBlockState();
        if (state.getValue(BlockStateProperties.LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(BlockStateProperties.LIT, lit), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static int batch(double perSecond) {
        return (int) Math.round(perSecond * WORK_TICKS / 20);
    }

    /** Fuel is made in whole batches. With too little Arcana each one takes longer. */
    private Status work(Level level) {
        if (!complete()) return Status.INCOMPLETE;
        if (stopped(level)) return Status.STOPPED;
        int made = batch(rate()), used = batch(intake());
        if (output.room() < made) return Status.FULL;
        if (stock() < used) return Status.NO_FUEL;
        float cost = arcana() * WORK_TICKS / 20f;
        float paid = cost <= 0 ? 1f : power.draw(level, worldPosition, cost, WORK_TICKS) / cost;
        if (paid <= 0) return Status.NO_ARCANA;
        progress += paid;
        setChanged();
        if (progress < DONE) return Status.WORKING;
        progress = Math.max(0f, progress - 1f);
        use(used);
        output.make(made);
        return Status.WORKING;
    }

    protected static Component amount(FuelContent.Fuel fuel, int mb, int capacity) {
        return Component.translatable("gui.scorched_skills.fuel.tank", fuel.type().get().getDescription(), mb, capacity);
    }

    /** What a player can read off it, line by line. */
    public List<Component> describe() {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("gui.scorched_skills.fuel." + status.name().toLowerCase(Locale.ROOT)));
        return lines;
    }

    /** Fills or empties a bucket that is used on it. */
    static ItemInteractionResult useBucket(ItemStack stack, Level level, BlockPos machine, Player player, InteractionHand hand) {
        if (FluidUtil.getFluidHandler(stack).isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide && level.getBlockEntity(machine) instanceof FuelMachineBlockEntity m) {
            FluidUtil.interactWithFluidHandler(player, hand, m.tanks());
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Tells a player who uses it with empty hands, for games without Create and its goggles. */
    static InteractionResult read(Level level, BlockPos machine, Player player) {
        if (!MachineContent.readsByHand(player)) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(machine) instanceof FuelMachineBlockEntity m) {
            MutableComponent all = Component.empty();
            List<Component> lines = m.describe();
            for (int i = 0; i < lines.size(); i++) all.append(i == 0 ? "" : " | ").append(lines.get(i));
            player.displayClientMessage(all, true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        output.save(tag, registries);
        tag.putFloat("progress", progress);
        tag.putInt("status", status.ordinal());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        output.load(tag, registries);
        progress = tag.getFloat("progress");
        int saved = tag.getInt("status");
        status = saved >= 0 && saved < Status.values().length ? Status.values()[saved] : Status.NO_ARCANA;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
