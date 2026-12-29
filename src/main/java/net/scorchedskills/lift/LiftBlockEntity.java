package net.scorchedskills.lift;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.machine.ArcanaInput;
import net.scorchedskills.machine.PowerPriority;
import net.scorchedskills.machine.MachineContent;
import net.scorchedskills.machine.Spin;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * What the Lift Keel and the Hover Skid share. Each carries a part of its vehicle's weight for live Arcana. They only
 * decide here how much they can do. SablePhysics does the pushing.
 */
public abstract class LiftBlockEntity extends BlockEntity {
    protected static final int WORK_TICKS = 10;
    /** A multiple of WORK_TICKS. */
    private static final int SYNC_TICKS = 20;

    public enum Status { WORKING, SINKING, NO_GROUND, TOO_HEAVY, NO_ARCANA, NO_SIGNAL, NO_VEHICLE, INCOMPLETE }

    /** Lifts that tick, on the server. */
    private static final Set<LiftBlockEntity> LIFTS = new HashSet<>();

    protected final ArcanaInput power = new ArcanaInput(PowerPriority.LIFT);
    private final Spin spin = new Spin();
    protected Status status = Status.NO_VEHICLE;
    /** The weight it has to carry. */
    protected float load;
    private boolean started;
    /** What clients were told last. */
    private int sent;

    protected LiftBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** The most weight it can carry. */
    public abstract float capacity();

    /** Looks at its vehicle and its power, every WORK_TICKS on the server. */
    protected abstract void work(Level level);

    /** Whether it pushes its vehicle now. */
    public abstract boolean isPushing();

    /** Whether it takes a share of the weight, as far as it is up to the player. */
    protected abstract boolean isInUse();

    /** A number for clients that changes with anything describe() shows apart from status and load. */
    protected abstract int extra();

    public abstract List<Component> describe();

    public Status status() {
        return status;
    }

    public float load() {
        return load;
    }

    public Spin spin() {
        return spin;
    }

    /** Runs every tick, on the server and on clients. */
    public void tick(Level level) {
        if (level.isClientSide) {
            spin.tick(status == Status.WORKING || status == Status.TOO_HEAVY || status == Status.SINKING || status == Status.NO_GROUND);
            return;
        }
        LIFTS.add(this);
        // At once when it was just built into a vehicle, so that the vehicle does not fall first.
        if (started && level.getGameTime() % WORK_TICKS != 0) return;
        started = true;
        work(level);
        if (level.getGameTime() % SYNC_TICKS != 0) return;
        int now = 31 * (31 * status.ordinal() + Math.round(load)) + extra();
        if (now == sent) return;
        sent = now;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /** Its part of the vehicle's weight, shared evenly with the others of its kind that are in use. Without a vehicle 0. */
    protected float share(Level level) {
        float weight = VehiclePhysics.weight(level, worldPosition);
        if (weight <= 0) return 0f;
        int sharing = 0;
        for (LiftBlockEntity lift : aboard(level)) if (lift == this || lift.isInUse()) sharing++;
        return weight / Math.max(1, sharing);
    }

    /** Itself and the others of its kind on the same vehicle. */
    protected List<LiftBlockEntity> aboard(Level level) {
        List<LiftBlockEntity> found = new ArrayList<>(List.of(this));
        UUID vehicle = Vehicles.at(level, worldPosition);
        if (vehicle == null) return found;
        for (LiftBlockEntity lift : LIFTS) {
            if (lift != this && lift.getClass() == getClass() && lift.level == level && vehicle.equals(Vehicles.at(level, lift.worldPosition))) found.add(lift);
        }
        return found;
    }

    /** The lifts in this level that push now. */
    public static List<LiftBlockEntity> pushing(Level level) {
        List<LiftBlockEntity> found = new ArrayList<>();
        for (LiftBlockEntity lift : LIFTS) if (lift.level == level && lift.isPushing()) found.add(lift);
        return found;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        LIFTS.remove(this);
    }

    public static void forgetAll() {
        LIFTS.clear();
    }

    protected Component statusLine() {
        return Component.translatable("gui.scorched_skills.lift." + status.name().toLowerCase(Locale.ROOT));
    }

    protected Component loadLine() {
        return Component.translatable("gui.scorched_skills.lift.load", Math.round(load), Math.round(capacity()));
    }

    protected static String tenths(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    /** Tells a player who uses it with empty hands, for games without Create and its goggles. */
    static InteractionResult read(Level level, BlockPos pos, Player player) {
        if (!MachineContent.readsByHand(player)) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof LiftBlockEntity lift) {
            MutableComponent all = Component.empty();
            List<Component> lines = lift.describe();
            for (int i = 0; i < lines.size(); i++) all.append(i == 0 ? "" : " | ").append(lines.get(i));
            player.displayClientMessage(all, true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Nullable
    private static Status status(int ordinal) {
        return ordinal >= 0 && ordinal < Status.values().length ? Status.values()[ordinal] : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("status", status.ordinal());
        tag.putFloat("load", load);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        Status saved = status(tag.getInt("status"));
        status = saved == null ? Status.NO_VEHICLE : saved;
        load = tag.getFloat("load");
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
