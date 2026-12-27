package net.scorchedskills.event;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.ArcanaEvents;
import net.scorchedskills.skill.SkillEffect;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Active talents that move the player. The client moves its own player, so the server sends it a speed or a place. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class Movement {
    /** The longest a launch protects from fall damage, if the player does not land before. */
    private static final int SAFE_TICKS = 200;
    /** Game time until which a launched player's next landing does not hurt. */
    private static final Map<UUID, Long> SAFE_LANDING = new ConcurrentHashMap<>();

    /** A charge under way: where it goes, how long it still lasts and who it has already hit. */
    private static final class Charge {
        final Vec3 ahead;
        final float damage;
        final double reach;
        final Set<Integer> hit = new HashSet<>();
        int ticks;

        Charge(Vec3 ahead, float damage, double reach, int ticks) {
            this.ahead = ahead;
            this.damage = damage;
            this.reach = reach;
            this.ticks = ticks;
        }
    }

    private static final Map<UUID, Charge> CHARGES = new ConcurrentHashMap<>();

    private Movement() {}

    /** Whether the player moves by themselves, and not in a seat, a bed or on a mount. */
    public static boolean isFree(Player player) {
        return !player.isPassenger() && !player.isSleeping();
    }

    private static Vec3 ahead(Player player) {
        return Vec3.directionFromRotation(0, player.getYRot());
    }

    /** The way the player walks, or backwards if they stand still. */
    private static Vec3 walking(Player player) {
        Vec3 way = player.getKnownMovement().multiply(1, 0, 1);
        return way.lengthSqr() < 0.0025 ? ahead(player).reverse() : way.normalize();
    }

    /** Throws the player ahead, or the way they walk, and up. The landing does not hurt. */
    static void launch(Player player, SkillEffect e, int rank) {
        if (!isFree(player)) return;
        boolean roll = e.mode().equals("move");
        // The first tick still has the ground's friction, so a start from the ground needs more to get as far.
        double speed = e.value() * rank / (player.onGround() ? player.getBlockStateOn().getFriction(player.level(), player.getOnPos(), player) : 1);
        Vec3 ahead = (roll ? walking(player) : ahead(player)).scale(speed);
        player.setDeltaMovement(ahead.x, e.lift(), ahead.z);
        // Tells the player's own client too.
        player.hurtMarked = true;
        player.resetFallDistance();
        SAFE_LANDING.put(player.getUUID(), player.level().getGameTime() + SAFE_TICKS);
        if (!(player.level() instanceof ServerLevel level)) return;
        if (roll) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState()),
                    player.getX(), player.getY(0.5), player.getZ(), 80, 0.8, 0.5, 0.8, 0.2);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SAND_BREAK, SoundSource.PLAYERS, 1.5f, 0.7f);
        } else {
            level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(), player.getZ(), 25, 0.2, 0.05, 0.2, 0.08);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY(), player.getZ(), 8, 0.2, 0.05, 0.2, 0.02);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.2f, 0.8f);
        }
    }

    /** Runs one block per tick. What is left of the speed carries the player the last block. */
    static void charge(Player player, SkillEffect e, int rank) {
        if (!isFree(player)) return;
        CHARGES.put(player.getUUID(), new Charge(ahead(player), (float) e.value() * rank, e.radius(), Math.max(1, (int) Math.round(e.range()) - 1)));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.7f, 1.4f);
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!event.getEntity().level().isClientSide) tick(event.getEntity());
    }

    /** One tick, and one block, of a charge. */
    public static void tick(Player player) {
        Charge charge = CHARGES.get(player.getUUID());
        if (charge == null) return;
        if (!player.isAlive() || !isFree(player) || charge.ticks-- <= 0) {
            CHARGES.remove(player.getUUID());
            return;
        }
        // A little downward, so that it follows slopes and stairs.
        player.setDeltaMovement(charge.ahead.x, -0.1, charge.ahead.z);
        player.hurtMarked = true;
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.1, player.getZ(), 4, 0.2, 0.05, 0.2, 0.02);
        }
        for (LivingEntity victim : Triggers.enemiesNear(player, player.position(), charge.reach, null)) {
            if (!charge.hit.add(victim.getId())) continue;
            Triggers.asSecondary(() -> {
                victim.invulnerableTime = 0;
                victim.hurt(player.damageSources().playerAttack(player), charge.damage);
            });
            // Off to the side it already stands on, out of the way.
            Vec3 to = victim.position().subtract(player.position());
            double side = charge.ahead.x * to.z - charge.ahead.z * to.x >= 0 ? 1 : -1;
            victim.knockback(1.2, charge.ahead.z * side, -charge.ahead.x * side);
            player.level().playSound(null, victim.getX(), victim.getY(), victim.getZ(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1f, 0.8f);
        }
    }

    /** The farthest place along the player's view where they fit, or null if there is none. */
    @Nullable
    public static Vec3 blinkSpot(Player player, double range) {
        Vec3 eyes = player.getEyePosition(), look = player.getLookAngle();
        BlockHitResult wall = clip(player, eyes, eyes.add(look.scale(range)));
        // Someone who looks at the ground wants to stand there.
        if (wall.getType() != HitResult.Type.MISS && wall.getDirection() == Direction.UP
                && wall.getLocation().distanceToSqr(player.position()) > 1 && fits(player, wall.getLocation())) return wall.getLocation();
        double most = wall.getType() == HitResult.Type.MISS ? range : wall.getLocation().distanceTo(eyes);
        for (double far = most; far >= 1.5; far -= 0.25) {
            Vec3 seen = eyes.add(look.scale(far));
            // Up to a block higher, for a view along the ground or down at it.
            for (double up = 0; up <= 1; up += 0.25) {
                Vec3 at = player.position().add(look.scale(far)).add(0, up, 0);
                if (fits(player, at) && clip(player, seen, seen.add(0, up, 0)).getType() == HitResult.Type.MISS) return at;
            }
        }
        return null;
    }

    private static boolean fits(Player player, Vec3 at) {
        AABB box = player.getBoundingBox().move(at.subtract(player.position()));
        return player.level().getWorldBorder().isWithinBounds(box) && player.level().noCollision(player, box);
    }

    private static BlockHitResult clip(Player player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }

    static void blink(Player player, SkillEffect e) {
        Vec3 to = isFree(player) ? blinkSpot(player, e.range()) : null;
        if (to == null || !(player.level() instanceof ServerLevel level)) return;
        Vec3 middle = new Vec3(0, player.getBbHeight() / 2, 0);
        ArcanaEvents.trail(level, player.position().add(middle), to.add(middle));
        player.teleportTo(to.x, to.y, to.z);
        player.resetFallDistance();
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y + middle.y, to.z, 25, 0.3, 0.6, 0.3, 0.1);
        level.playSound(null, to.x, to.y, to.z, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.2f, 0.6f);
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide) return;
        Long until = SAFE_LANDING.remove(player.getUUID());
        if (until != null && until >= player.level().getGameTime()) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SAFE_LANDING.remove(event.getEntity().getUUID());
        CHARGES.remove(event.getEntity().getUUID());
    }
}
