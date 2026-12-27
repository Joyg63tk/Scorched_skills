package net.scorchedskills.event;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.skill.SkillEffect;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Explosions called down on a spot, which land after a warning that everyone can see. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class Strikes {
    private record Strike(ServerLevel level, Player player, Vec3 at, float damage, double radius, long lands) {}

    /** Only touched on the server thread. */
    private static final List<Strike> COMING = new ArrayList<>();

    private Strikes() {}

    /** The block or creature the player aims at, or null if there is none in range. */
    @Nullable
    public static Vec3 aimedAt(Player player, double range) {
        Vec3 from = player.getEyePosition(), to = from.add(player.getLookAngle().scale(range));
        HitResult block = player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
        boolean hitBlock = block.getType() != HitResult.Type.MISS;
        if (hitBlock) to = block.getLocation();
        EntityHitResult creature = ProjectileUtil.getEntityHitResult(player.level(), player, from, to,
                new AABB(from, to).inflate(1), e -> !e.isSpectator() && e.isPickable(), 0.3f);
        return creature != null ? creature.getEntity().position() : hitBlock ? to : null;
    }

    static void call(Player player, SkillEffect e, int rank) {
        Vec3 at = aimedAt(player, e.range());
        if (at == null || !(player.level() instanceof ServerLevel level)) return;
        COMING.add(new Strike(level, player, at, (float) e.value() * rank, e.radius(), level.getGameTime() + e.duration()));
        level.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 2f, 0.5f);
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (COMING.isEmpty() || !(event.getLevel() instanceof ServerLevel level)) return;
        List<Strike> landing = new ArrayList<>();
        for (Strike s : COMING) {
            if (s.level() != level) continue;
            if (level.getGameTime() >= s.lands()) landing.add(s);
            else warn(s);
        }
        COMING.removeAll(landing);
        landing.forEach(Strikes::land);
    }

    /** A flare on the spot, and a ring as wide as the explosion will be. */
    private static void warn(Strike s) {
        Vec3 at = s.at();
        s.level().sendParticles(ParticleTypes.FLAME, at.x, at.y + 0.2, at.z, 3, 0.05, 0.1, 0.05, 0.02);
        s.level().sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, at.x, at.y + 0.3, at.z, 1, 0, 0, 0, 0.01);
        for (int i = 0; i < 16; i++) {
            double angle = Math.PI * 2 * i / 16;
            s.level().sendParticles(ParticleTypes.SMALL_FLAME, at.x + Math.cos(angle) * s.radius(), at.y + 0.1,
                    at.z + Math.sin(angle) * s.radius(), 1, 0, 0, 0, 0);
        }
    }

    private static void land(Strike s) {
        Vec3 at = s.at();
        s.level().sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.5, at.z, 1, 0, 0, 0, 0);
        s.level().playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 3f, 0.8f);
        // Nobody to answer for the damage once the player has left the world.
        if (s.player().isRemoved() || s.player().level() != s.level()) return;
        Triggers.hitAround(s.player(), at, s.radius(), s.damage(), 1.0);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        COMING.clear();
    }
}
