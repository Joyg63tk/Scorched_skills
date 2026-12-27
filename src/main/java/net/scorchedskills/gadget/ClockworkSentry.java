package net.scorchedskills.gadget;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.skill.SkillEffect;
import org.jetbrains.annotations.Nullable;

/** A small turret that shoots at enemies by itself until its spring runs down. */
public class ClockworkSentry extends Gadget {
    private static final int TICKS_PER_SHOT = 10;
    private static final double REACH = 5;
    /** Height of the barrel above the ground. */
    public static final double BARREL = 0.75;

    private float damage;
    private double range;

    public ClockworkSentry(EntityType<?> type, Level level) {
        super(type, level);
    }

    /** Where the player looks if that is ground close by, otherwise at their feet. */
    @Nullable
    public static Spot spot(Player player) {
        Spot spot = aimedAt(player, REACH, true);
        return spot != null ? spot : below(player, player.position().add(0, 0.5, 0), 2);
    }

    public static void setUp(Player player, SkillEffect e, int rank) {
        Spot spot = spot(player);
        if (spot == null || !(player.level() instanceof ServerLevel level)) return;
        ClockworkSentry sentry = new ClockworkSentry(Gadgets.CLOCKWORK_SENTRY.get(), level);
        sentry.damage = (float) e.value() * rank;
        sentry.range = e.range();
        sentry.setYRot(player.getYRot());
        sentry.place(level, player, spot, Direction.NORTH, e.duration());
        level.playSound(null, sentry.getX(), sentry.getY(), sentry.getZ(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.PLAYERS, 1f, 1.5f);
    }

    @Override
    protected void work(ServerLevel level) {
        Vec3 barrel = position().add(0, BARREL, 0);
        LivingEntity target = null;
        for (LivingEntity enemy : Triggers.enemiesNear(owner, position(), range, null)) {
            if (level.clip(new ClipContext(barrel, enemy.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) continue;
            target = enemy;
            break;
        }
        if (target == null) return;
        Vec3 to = target.getBoundingBox().getCenter().subtract(barrel);
        setYRot((float) (Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG));
        setXRot((float) (-Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG));
        if (life % TICKS_PER_SHOT != 0) return;
        Vec3 muzzle = barrel.add(to.normalize().scale(0.6));
        level.sendParticles(ParticleTypes.SMALL_FLAME, muzzle.x, muzzle.y, muzzle.z, 2, 0.02, 0.02, 0.02, 0.01);
        for (double d = 0.15; d < 1; d += 0.15) {
            Vec3 p = barrel.add(to.scale(d));
            level.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.7f, 1.7f);
        // Its shots would soon push the target out of its own range.
        Vec3 motion = target.getDeltaMovement();
        Triggers.secondaryHit(owner, target, damage, false);
        target.setDeltaMovement(motion);
    }

    @Override
    protected void expire(ServerLevel level) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.5, getZ(), 8, 0.2, 0.3, 0.2, 0.01);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1f, 0.8f);
    }
}
