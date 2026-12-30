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
import net.scorchedskills.weapon.LanceBlock.Part;

import java.util.List;
import java.util.stream.IntStream;

/** Charges for as long as the trigger is held, then fires one beam. The muzzle does the work, and only its lens turns. */
public class LanceBlockEntity extends WeaponBlockEntity {
    public static final int LENGTH = 5;
    /** Ticks until it is charged. */
    public static final int CHARGE_TICKS = 60;
    private static final int COOLDOWN = 20;
    /** Ticks of power it takes at once. */
    private static final int STEP = 5;
    private static final double MUZZLE = 0.75;

    private int charge;
    /** Ticks of charging that are paid for. */
    private int paid;
    private int cooldown;

    public LanceBlockEntity(BlockPos pos, BlockState state) {
        super(WeaponContent.LANCE_ENTITY.get(), pos, state);
    }

    private Direction facing() {
        return getBlockState().getValue(LanceBlock.FACING);
    }

    private Part part() {
        return getBlockState().getValue(LanceBlock.PART);
    }

    /** From 0 to 1. */
    public float charge(float partialTick) {
        return Math.clamp((charge + (status == Status.CHARGING ? partialTick : 0)) / CHARGE_TICKS, 0, 1);
    }

    @Override
    protected boolean isWhole() {
        return part() != Part.NONE;
    }

    @Override
    protected WeaponBlockEntity main() {
        BlockPos muzzle = worldPosition.relative(facing(), Part.MUZZLE.place() - part().place());
        return level != null && isWhole() && level.getBlockEntity(muzzle) instanceof LanceBlockEntity lance ? lance : this;
    }

    /** From the muzzle back. */
    @Override
    protected List<BlockPos> blocks() {
        return IntStream.range(0, LENGTH).mapToObj(i -> worldPosition.relative(facing(), -i)).toList();
    }

    /** Joins itself at the front of five loose blocks in a row, and lets go when a neighbor is gone. */
    @Override
    protected boolean join(Level level) {
        Part part = part();
        if (part == Part.NONE) {
            for (BlockPos pos : blocks()) if (!level.isLoaded(pos) || !is(level, pos, Part.NONE)) return false;
            List<BlockPos> blocks = blocks();
            for (int i = 0; i < LENGTH; i++) {
                level.setBlockAndUpdate(blocks.get(i), level.getBlockState(blocks.get(i)).setValue(LanceBlock.PART, Part.at(LENGTH - i)));
            }
            return true;
        }
        BlockPos ahead = worldPosition.relative(facing()), behind = worldPosition.relative(facing(), -1);
        if (!level.isLoaded(ahead) || !level.isLoaded(behind)) return true;
        if ((part == Part.MUZZLE || is(level, ahead, Part.at(part.place() + 1))) && (part == Part.BREECH || is(level, behind, Part.at(part.place() - 1)))) return true;
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(LanceBlock.PART, Part.NONE));
        return false;
    }

    private boolean is(Level level, BlockPos pos, Part part) {
        BlockState there = level.getBlockState(pos);
        return there.getBlock() instanceof LanceBlock && there.getValue(LanceBlock.PART) == part && there.getValue(LanceBlock.FACING) == facing();
    }

    @Override
    public Vec3 pivot() {
        return Vec3.atCenterOf(worldPosition);
    }

    @Override
    protected Vec3 rest() {
        return of(facing());
    }

    @Override
    protected double muzzle() {
        return MUZZLE;
    }

    @Override
    protected double turnSpeed() {
        return Math.toRadians(4);
    }

    @Override
    protected Vec3 limit(Vec3 direction) {
        return within(direction, rest(), Math.toRadians(SkillsConfig.LANCE_CONE.get()));
    }

    @Override
    protected void work(Level level) {
        if (cooldown > 0) cooldown--;
        float cost = SkillsConfig.LANCE_SOURCE.get().floatValue() * STEP / 20f;
        if (cooldown > 0 || !isTriggered(level)) {
            charge = Math.max(0, charge - 2);
            if (cooldown == 0 && (status == Status.CHARGING || level.getGameTime() % WORK_TICKS == 0)) status = power.canDraw(level, worldPosition, cost, STEP) ? Status.READY : Status.NO_ARCANA;
            return;
        }
        if (paid > 0) paid--;
        else if (level.getGameTime() % STEP != 0) return;
        else if (power.drawAll(level, worldPosition, cost, STEP, core -> true)) paid = STEP - 1;
        else {
            status = Status.NO_ARCANA;
            charge = Math.max(0, charge - 2 * STEP);
            return;
        }
        if (charge == 0) sound(level, SoundEvents.BEACON_ACTIVATE, 1.5f, 1.4f);
        status = Status.CHARGING;
        charge++;
        if (charge % (CHARGE_TICKS / 3) == 0) sound(level, SoundEvents.RESPAWN_ANCHOR_CHARGE, 1.5f, 0.8f + 0.4f * charge / CHARGE_TICKS);
        if (charge >= CHARGE_TICKS) shoot(level);
    }

    private void shoot(Level level) {
        Crew crew = crew(level);
        fired(level, WeaponShots.shoot(level, crew, worldMuzzle(level), worldAim(level), SkillsConfig.LANCE_RANGE.get(),
                WeaponShots.source(level, WeaponShots.ARCANA_LANCE, null, crew), SkillsConfig.LANCE_DAMAGE.get().floatValue(), true));
        charge = 0;
        paid = 0;
        cooldown = COOLDOWN;
        status = Status.FIRING;
        sound(level, SoundEvents.WARDEN_SONIC_BOOM, 3f, 1.4f);
    }

    @Override
    protected void clientTick(Level level) {
        super.clientTick(level);
        charge = Math.clamp(charge + (status == Status.CHARGING ? 1 : -2), 0, CHARGE_TICKS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("charge", charge);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        charge = tag.getInt("charge");
    }
}
