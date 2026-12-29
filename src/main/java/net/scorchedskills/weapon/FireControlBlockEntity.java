package net.scorchedskills.weapon;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.machine.DeviceBlockEntity;
import net.scorchedskills.machine.PowerPriority;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Lets the player who sits at it aim and fire every weapon of its vehicle, or in a base the ones nearby. */
public class FireControlBlockEntity extends DeviceBlockEntity {
    /** Stations that tick, on the server. */
    private static final Set<FireControlBlockEntity> STATIONS = new HashSet<>();
    /** The game first tells new riders how to get off. */
    private static final int REPORT_AFTER = 50;
    /** Weapons that fit on one line. */
    private static final int REPORTED = 4;

    /** On the server. */
    @Nullable
    private GunnerSeat seat;
    private int linked;

    public FireControlBlockEntity(BlockPos pos, BlockState state) {
        super(WeaponContent.FIRE_CONTROL_ENTITY.get(), pos, state, PowerPriority.WEAPONS);
    }

    /** Call when the server stops. */
    public static void forgetAll() {
        STATIONS.clear();
        WeaponBlockEntity.forgetAll();
    }

    /** The seat of the closest gunner who controls this weapon now, or null. */
    @Nullable
    static GunnerSeat seatFor(WeaponBlockEntity weapon) {
        FireControlBlockEntity closest = null;
        for (FireControlBlockEntity station : STATIONS) {
            if (!station.isManned() || station.status != Status.WORKING || !station.reaches(weapon)) continue;
            if (closest == null || station.distanceTo(weapon) < closest.distanceTo(weapon)) closest = station;
        }
        return closest == null ? null : closest.seat;
    }

    private double distanceTo(WeaponBlockEntity weapon) {
        return worldPosition.distSqr(weapon.getBlockPos());
    }

    boolean reaches(WeaponBlockEntity weapon) {
        if (level == null || weapon.getLevel() != level) return false;
        UUID vehicle = Vehicles.at(level, worldPosition);
        double range = SkillsConfig.FIRE_CONTROL_RANGE.get();
        return Objects.equals(vehicle, Vehicles.at(level, weapon.getBlockPos())) && (vehicle != null || distanceTo(weapon) <= range * range);
    }

    private boolean isManned() {
        return seat != null && !seat.isRemoved() && seat.gunner() != null;
    }

    /** Returns whether there was room. */
    boolean sit(Player player) {
        if (level == null || isManned()) return false;
        GunnerSeat seat = new GunnerSeat(WeaponContent.GUNNER_SEAT.get(), level);
        Vec3 at = Vec3.atBottomCenterOf(worldPosition).add(0, GunnerSeat.HEIGHT, 0);
        seat.moveTo(at.x, at.y, at.z, getBlockState().getValue(FireControlBlock.FACING).toYRot(), 0);
        level.addFreshEntity(seat);
        if (!player.startRiding(seat, true)) {
            seat.discard();
            return false;
        }
        this.seat = seat;
        work(level);
        return true;
    }

    @Override
    protected void serverTick(Level level) {
        STATIONS.add(this);
        if (level.getGameTime() % WORK_TICKS == 0) work(level);
    }

    private void work(Level level) {
        float cost = SkillsConfig.FIRE_CONTROL_ARCANA.get().floatValue() * WORK_TICKS / 20f;
        List<WeaponBlockEntity> weapons = WeaponBlockEntity.reachedBy(this);
        linked = weapons.size();
        if (isManned()) {
            status = power.drawAll(level, worldPosition, cost, WORK_TICKS, core -> true) ? Status.WORKING : Status.NO_ARCANA;
            if (seat.tickCount > REPORT_AFTER) seat.gunner().displayClientMessage(report(weapons), true);
        } else {
            seat = null;
            status = power.canDraw(level, worldPosition, cost, WORK_TICKS) ? Status.READY : Status.NO_ARCANA;
        }
        BlockState state = getBlockState();
        if (state.getValue(FireControlBlock.LIT) != isOn()) level.setBlock(worldPosition, state.setValue(FireControlBlock.LIT, isOn()), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** What the gunner reads while seated. */
    private Component report(List<WeaponBlockEntity> weapons) {
        if (status != Status.WORKING) return statusLine();
        if (weapons.isEmpty()) return Component.translatable("gui.scorched_skills.fire_control.no_weapons");
        MutableComponent all = Component.empty();
        for (int i = 0; i < Math.min(weapons.size(), REPORTED); i++) all.append(i == 0 ? "" : "  |  ").append(weapons.get(i).report());
        if (weapons.size() > REPORTED) all.append("  |  ").append(Component.translatable("gui.scorched_skills.fire_control.more", weapons.size() - REPORTED));
        return all.withStyle(ChatFormatting.LIGHT_PURPLE);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        STATIONS.remove(this);
    }

    @Override
    protected int extra() {
        return linked;
    }

    @Override
    public List<Component> describe() {
        return List.of(statusLine(), Component.translatable("gui.scorched_skills.fire_control.linked", linked));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("linked", linked);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        linked = tag.getInt("linked");
    }
}
