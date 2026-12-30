package net.scorchedskills.weapon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.weapon.MortarBlock.Part;

import java.util.List;

/** Loads a shell, keeps it, and lobs it in a high arc. The back left block does the work. */
public class MortarBlockEntity extends WeaponBlockEntity {
    /** Ticks until a shell is loaded. */
    public static final int LOAD_TICKS = 60;
    /** Ticks of power it takes at once. */
    private static final int STEP = 5;
    private static final double MUZZLE = 1.5;
    private static final double LOWEST = Math.toRadians(40), REST = Math.toRadians(70);

    private int load;
    /** Ticks of loading that are paid for. */
    private int paid;

    public MortarBlockEntity(BlockPos pos, BlockState state) {
        super(WeaponContent.MORTAR_ENTITY.get(), pos, state);
    }

    private Direction front() {
        return getBlockState().getValue(MortarBlock.FACING);
    }

    private Part part() {
        return getBlockState().getValue(MortarBlock.PART);
    }

    /** From 0 to 1. */
    public float load(float partialTick) {
        return Math.clamp((load + (status == Status.CHARGING ? partialTick : 0)) / LOAD_TICKS, 0, 1);
    }

    @Override
    protected boolean isWhole() {
        return part() != Part.NONE;
    }

    @Override
    protected WeaponBlockEntity main() {
        return level != null && isWhole() && level.getBlockEntity(MortarBlock.corner(getBlockState(), worldPosition)) instanceof MortarBlockEntity mortar ? mortar : this;
    }

    /** With this one at the back left. */
    @Override
    protected List<BlockPos> blocks() {
        BlockPos right = worldPosition.relative(front().getClockWise());
        return List.of(worldPosition, right, worldPosition.relative(front()), right.relative(front()));
    }

    /** Joins itself at the back left of four loose blocks, and lets go when one of the four is gone. */
    @Override
    protected boolean join(Level level) {
        BlockPos corner = MortarBlock.corner(getBlockState(), worldPosition);
        boolean loose = part() == Part.NONE;
        Part[] parts = {Part.BACK_LEFT, Part.BACK_RIGHT, Part.FRONT_LEFT, Part.FRONT_RIGHT};
        BlockPos right = corner.relative(front().getClockWise());
        List<BlockPos> blocks = List.of(corner, right, corner.relative(front()), right.relative(front()));
        boolean all = true;
        for (int i = 0; i < parts.length; i++) {
            if (!level.isLoaded(blocks.get(i))) return !loose;
            BlockState there = level.getBlockState(blocks.get(i));
            all &= there.getBlock() instanceof MortarBlock && there.getValue(MortarBlock.FACING) == front() && there.getValue(MortarBlock.PART) == (loose ? Part.NONE : parts[i]);
        }
        if (all && loose) {
            for (int i = 0; i < parts.length; i++) level.setBlockAndUpdate(blocks.get(i), level.getBlockState(blocks.get(i)).setValue(MortarBlock.PART, parts[i]));
        } else if (!all && !loose) level.setBlockAndUpdate(worldPosition, getBlockState().setValue(MortarBlock.PART, Part.NONE));
        return all;
    }

    /** Above the middle of the four. */
    @Override
    public Vec3 pivot() {
        return Vec3.atCenterOf(worldPosition).add(of(front()).add(of(front().getClockWise())).scale(0.5)).add(0, 0.125, 0);
    }

    @Override
    protected Vec3 rest() {
        return of(front()).scale(Math.cos(REST)).add(0, Math.sin(REST), 0);
    }

    @Override
    protected double muzzle() {
        return MUZZLE;
    }

    @Override
    protected double turnSpeed() {
        return Math.toRadians(5);
    }

    @Override
    protected Vec3 limit(Vec3 direction) {
        return within(direction, new Vec3(0, 1, 0), Math.PI / 2 - LOWEST);
    }

    @Override
    protected Vec3 directionTo(Level level, Vec3 target) {
        Vec3 pivot = worldPivot(level), way = new Vec3(0, 1, 0);
        // The shell starts at the end of the barrel, which is somewhere else for each direction.
        for (int i = 0; i < 3; i++) way = MortarShell.arc(target.subtract(pivot.add(way.scale(MUZZLE))));
        return Vehicles.toVehicle(level, worldPosition, pivot.add(way)).subtract(pivot()).normalize();
    }

    @Override
    protected void work(Level level) {
        if (load < LOAD_TICKS) {
            if (paid > 0) paid--;
            else if (level.getGameTime() % STEP != 0) return;
            else if (power.drawAll(level, worldPosition, SkillsConfig.MORTAR_SOURCE.get().floatValue() * STEP / 20f, STEP, core -> true)) paid = STEP - 1;
            else {
                status = Status.NO_ARCANA;
                return;
            }
            status = Status.CHARGING;
            if (++load < LOAD_TICKS) return;
            status = Status.READY;
            sound(level, SoundEvents.IRON_TRAPDOOR_CLOSE, 1.2f, 0.7f);
        }
        status = Status.READY;
        if (!isTriggered(level)) return;
        Vec3 from = worldMuzzle(level);
        MortarShell shell = new MortarShell(WeaponContent.MORTAR_SHELL.get(), level);
        shell.launch(crew(level), from, worldAim(level));
        level.addFreshEntity(shell);
        fired(level, from);
        load = 0;
        paid = 0;
        status = Status.CHARGING;
        sound(level, SoundEvents.GENERIC_EXPLODE.value(), 1.5f, 1.6f);
        sound(level, SoundEvents.WARDEN_HEARTBEAT, 2f, 1.5f);
    }

    @Override
    protected void clientTick(Level level) {
        super.clientTick(level);
        if (status == Status.CHARGING) load = Math.min(LOAD_TICKS, load + 1);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("load", load);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        load = tag.getInt("load");
    }
}
