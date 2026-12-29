package net.scorchedskills.weapon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.SkillsConfig;

/** Fires soul bolts that hit at once, five per second. */
public class RepeaterBlockEntity extends WeaponBlockEntity {
    /** From the middle of its block to what the head turns around. */
    public static final double HEAD = 3 / 16.0;
    private static final double MUZZLE = 0.95;
    private static final int SHOT_TICKS = 4;
    /** How far it can look down past its mount. */
    private static final double DOWN = Math.toRadians(20);

    private int cooldown;

    public RepeaterBlockEntity(BlockPos pos, BlockState state) {
        super(WeaponContent.REPEATER_ENTITY.get(), pos, state);
    }

    private Direction up() {
        return getBlockState().getValue(RepeaterBlock.FACING);
    }

    @Override
    public Vec3 pivot() {
        return Vec3.atCenterOf(worldPosition).add(of(up()).scale(HEAD));
    }

    @Override
    protected Vec3 rest() {
        return of(up().getAxis().isHorizontal() ? up() : getBlockState().getValue(RepeaterBlock.FRONT));
    }

    @Override
    protected double muzzle() {
        return MUZZLE;
    }

    @Override
    protected double turnSpeed() {
        return Math.toRadians(14);
    }

    @Override
    protected Vec3 limit(Vec3 direction) {
        return within(direction, of(up()), Math.PI / 2 + DOWN);
    }

    @Override
    protected void work(Level level) {
        if (cooldown > 0) cooldown--;
        float cost = SkillsConfig.REPEATER_ARCANA.get().floatValue() * SHOT_TICKS / 20f;
        if (!isTriggered(level)) {
            if (level.getGameTime() % WORK_TICKS == 0 || status == Status.FIRING) status = power.canDraw(level, worldPosition, cost, SHOT_TICKS) ? Status.READY : Status.NO_ARCANA;
        } else if (cooldown == 0) {
            cooldown = SHOT_TICKS;
            status = power.drawAll(level, worldPosition, cost, SHOT_TICKS, core -> true) ? Status.FIRING : Status.NO_ARCANA;
            if (status == Status.FIRING) shoot(level);
        }
        BlockState state = getBlockState();
        if (state.getValue(RepeaterBlock.LIT) != isOn()) level.setBlock(worldPosition, state.setValue(RepeaterBlock.LIT, isOn()), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private void shoot(Level level) {
        Crew crew = crew(level);
        fired(level, WeaponShots.shoot(level, crew, worldMuzzle(level), worldAim(level), SkillsConfig.REPEATER_RANGE.get(),
                WeaponShots.source(level, WeaponShots.SOUL_REPEATER, null, crew), SkillsConfig.REPEATER_DAMAGE.get().floatValue(), false));
        sound(level, SoundEvents.SOUL_ESCAPE.value(), 1.5f, 1.3f + level.random.nextFloat() * 0.2f);
        sound(level, SoundEvents.AMETHYST_BLOCK_BREAK, 0.8f, 0.7f + level.random.nextFloat() * 0.1f);
    }
}
