package net.scorchedskills.machine;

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

import java.util.List;
import java.util.Locale;

/** What defenses, mounted weapons and the Fire Control share: power, a status, and telling clients about both. */
public abstract class DeviceBlockEntity extends BlockEntity {
    protected static final int WORK_TICKS = 10;

    public enum Status { WORKING, RECHARGING, READY, BROKEN, REVEALED, NO_ARCANA, STOPPED, NO_VEHICLE, INCOMPLETE, CHARGING, FIRING }

    protected final ArcanaInput power;
    private final Spin spin = new Spin();
    private long clock;
    protected Status status = Status.NO_ARCANA;
    /** What clients were told last. */
    private int sent;

    protected DeviceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, PowerPriority priority) {
        super(type, pos, state);
        power = new ArcanaInput(priority);
    }

    public Status status() {
        return status;
    }

    /** Whether it does its job now, or could at any moment. */
    public boolean isOn() {
        return status == Status.WORKING || status == Status.RECHARGING || status == Status.READY || status == Status.CHARGING || status == Status.FIRING;
    }

    public Spin spin() {
        return spin;
    }

    /** On clients: ticks it was seen for. The level's own time stands still in a ponder, which pauses the game. */
    public long clock() {
        return clock;
    }

    /** Whether its moving parts turn. */
    protected boolean isTurning() {
        return isOn();
    }

    protected abstract void serverTick(Level level);

    protected void clientTick(Level level) {
        clock++;
        spin.tick(isTurning());
    }

    /** A number that changes with everything clients are told, apart from the status. */
    protected abstract int extra();

    public abstract List<Component> describe();

    /** Runs every tick, on the server and on clients. */
    public void tick(Level level) {
        if (level.isClientSide) {
            clientTick(level);
            return;
        }
        serverTick(level);
        int now = 31 * (status.ordinal() + 1) + extra();
        if (now == sent) return;
        sent = now;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    protected Component statusLine() {
        return Component.translatable("gui.scorched_skills.defense." + status.name().toLowerCase(Locale.ROOT));
    }

    /** Tells a player who uses it with empty hands, for games without Create and its goggles. */
    public static InteractionResult read(Level level, BlockPos pos, Player player) {
        if (!MachineContent.readsByHand(player)) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof DeviceBlockEntity block) {
            MutableComponent all = Component.empty();
            List<Component> lines = block.describe();
            for (int i = 0; i < lines.size(); i++) all.append(i == 0 ? "" : " | ").append(lines.get(i));
            player.displayClientMessage(all, true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("status", status.ordinal());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int saved = tag.getInt("status");
        status = tag.contains("status") && saved >= 0 && saved < Status.values().length ? Status.values()[saved] : Status.NO_ARCANA;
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
