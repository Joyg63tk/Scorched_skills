package net.scorchedskills.gadget;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.skill.SkillEffect;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** A steel wall that stops enemy shots. Its owner's shots pass through and hit harder. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public class BoilerPlate extends Gadget {
    public static final double WIDTH = 3, HEIGHT = 2.25, THICKNESS = 0.25;
    /** How far in front of the player it lands. */
    private static final double AHEAD = 1.8;

    /** Every wall on the server. Only touched on the server thread. */
    private static final List<BoilerPlate> STANDING = new ArrayList<>();

    private double bonus;

    public BoilerPlate(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Nullable
    public static Spot spot(Player player) {
        return below(player, player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(AHEAD)).add(0, 1.2, 0), 3.5);
    }

    public static void setUp(Player player, SkillEffect e, int rank) {
        Spot spot = spot(player);
        if (spot == null || !(player.level() instanceof ServerLevel level)) return;
        BoilerPlate plate = new BoilerPlate(Gadgets.BOILER_PLATE.get(), level);
        plate.bonus = e.value() * rank;
        plate.place(level, player, spot, facingOn(level, spot, Vec3.directionFromRotation(0, player.getYRot())), e.duration());
        STANDING.add(plate);
        level.sendParticles(ParticleTypes.CLOUD, plate.getX(), plate.getY() + 0.1, plate.getZ(), 15, 0.8, 0.1, 0.8, 0.03);
        level.playSound(null, plate.getX(), plate.getY(), plate.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.8f, 0.7f);
    }

    /** Whether the way between two points leads through it. */
    boolean isBetween(Vec3 from, Vec3 to) {
        Vec3 normal = worldFacing(), at = position();
        double before = from.subtract(at).dot(normal), after = to.subtract(at).dot(normal);
        if (before * after >= 0) return false;
        Vec3 crossing = from.lerp(to, before / (before - after)).subtract(at);
        Vec3 side = new Vec3(-normal.z, 0, normal.x).normalize();
        return Math.abs(crossing.dot(side)) <= WIDTH / 2 && crossing.y >= 0 && crossing.y <= HEIGHT;
    }

    /** Whether it stops shots by this creature. Other players only count if they can fight its owner. */
    private boolean stops(@Nullable Entity shooter) {
        if (owner == null || shooter == null || shooter == owner || owner.isAlliedTo(shooter)) return false;
        return shooter instanceof Mob || shooter instanceof Player other && owner.canHarmPlayer(other);
    }

    @Override
    protected void work(ServerLevel level) {
        for (Entity shot : level.getEntities(this, getBoundingBox().inflate(4), e -> stops(ScorchedGunsCompat.shooterOf(e)))) {
            if (isBetween(shot.position(), shot.position().add(shot.getDeltaMovement())) || isBetween(new Vec3(shot.xo, shot.yo, shot.zo), shot.position())) {
                clang(level, shot.position());
                shot.discard();
            }
        }
    }

    private static void clang(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 6, 0.1, 0.1, 0.1, 0.2);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.8f, 0.8f);
    }

    /**
     * Fast shots can pass the wall within one tick, so the hit itself is checked too: a shot that came through a wall
     * does nothing, or more if it is the owner's.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onHit(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        if (STANDING.isEmpty() || !(target.level() instanceof ServerLevel level) || !(source.getEntity() instanceof LivingEntity attacker) || !isShot(source)) return;
        Vec3 from = attacker.getEyePosition(), to = target.getBoundingBox().getCenter();
        for (BoilerPlate plate : STANDING) {
            if (plate.level() != level || !plate.isBetween(from, to)) continue;
            if (plate.stops(attacker)) {
                clang(level, plate.position().add(0, 1.2, 0));
                event.setCanceled(true);
                return;
            }
            if (attacker == plate.owner) {
                event.setAmount(event.getAmount() * (float) (1 + plate.bonus));
                return;
            }
        }
    }

    private static boolean isShot(DamageSource source) {
        if (source.is(DamageTypeTags.IS_EXPLOSION)) return false;
        return source.is(ScorchedGunsCompat.BULLET) || ScorchedGunsCompat.shooterOf(source.getDirectEntity()) != null;
    }

    @Override
    protected void expire(ServerLevel level) {
        level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 20, 0.7, 0.6, 0.7, 0.01);
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1f, 0.5f);
    }

    @Override
    public void onRemovedFromLevel() {
        super.onRemovedFromLevel();
        if (!level().isClientSide) STANDING.remove(this);
    }

    /** Solid on the ground. On a vehicle it only stops shots, because it would push the vehicle's crew around. */
    @Override
    public boolean canBeCollidedWith() {
        return !onVehicle();
    }

    @Override
    protected AABB makeBoundingBox() {
        boolean alongX = facing().getAxis() == Direction.Axis.Z;
        double x = (alongX ? WIDTH : THICKNESS) / 2, z = (alongX ? THICKNESS : WIDTH) / 2;
        return new AABB(getX() - x, getY(), getZ() - z, getX() + x, getY() + HEIGHT, getZ() + z);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        STANDING.clear();
    }
}
