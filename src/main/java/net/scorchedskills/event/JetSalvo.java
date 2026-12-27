package net.scorchedskills.event;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.skill.SkillEffect;

import java.util.ArrayList;
import java.util.List;

/** Small rockets that fly from the player's shoulder and turn toward their targets. They are only particles to look at. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class JetSalvo {
    private static final int TICKS_BETWEEN = 3, LONGEST_FLIGHT = 60;
    private static final double SPEED = 1.1;

    private static final class Jet {
        final ServerLevel level;
        final Player player;
        final LivingEntity target;
        final float damage;
        final double radius;
        /** Which way it leaves the shoulder: up and to one side, so that the jets fan out. */
        final double side;
        Vec3 at, way;
        /** Below 0 until it leaves. */
        int age;

        Jet(ServerLevel level, Player player, LivingEntity target, SkillEffect e, int rank, int number) {
            this.level = level;
            this.player = player;
            this.target = target;
            damage = (float) e.value() * rank;
            radius = e.radius();
            side = number % 2 == 0 ? 0.6 : -0.6;
            age = -number * TICKS_BETWEEN;
        }
    }

    /** Only touched on the server thread. */
    private static final List<Jet> FLYING = new ArrayList<>();

    private JetSalvo() {}

    static void launch(Player player, SkillEffect e, int rank) {
        List<LivingEntity> targets = Triggers.enemiesInView(player, e.range());
        if (targets.isEmpty() || !(player.level() instanceof ServerLevel level)) return;
        for (int i = 0; i < e.count(); i++) FLYING.add(new Jet(level, player, targets.get(i % targets.size()), e, rank, i));
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (FLYING.isEmpty() || !(event.getLevel() instanceof ServerLevel level)) return;
        List<Jet> landed = new ArrayList<>();
        for (Jet jet : List.copyOf(FLYING)) if (jet.level == level && !fly(jet)) landed.add(jet);
        FLYING.removeAll(landed);
    }

    /** One tick of flight. Returns false once it is gone. */
    private static boolean fly(Jet jet) {
        Player player = jet.player;
        if (player.isRemoved() || player.level() != jet.level) return false;
        if (jet.age++ < 0) return true;
        if (jet.at == null) {
            if (!player.isAlive()) return false;
            Vec3 look = player.getLookAngle(), side = Vec3.directionFromRotation(0, player.getYRot() + 90).scale(jet.side);
            jet.at = player.getEyePosition().add(side.scale(0.7));
            jet.way = look.add(side).add(0, 0.5, 0).normalize();
            jet.level.playSound(null, jet.at.x, jet.at.y, jet.at.z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 0.8f, 1.5f);
        }
        if (jet.target.isAlive()) {
            Vec3 to = jet.target.getBoundingBox().getCenter().subtract(jet.at);
            // Turns harder the longer it flies, so that it can't circle its target.
            jet.way = jet.way.lerp(to.normalize(), Math.min(1, 0.15 + jet.age * 0.05)).normalize();
            if (to.length() <= SPEED + 0.5) return explode(jet, jet.at.add(to));
        }
        Vec3 next = jet.at.add(jet.way.scale(SPEED));
        HitResult wall = jet.level.clip(new ClipContext(jet.at, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) return explode(jet, wall.getLocation());
        for (int i = 0; i < 3; i++) {
            Vec3 p = jet.at.lerp(next, i / 3.0);
            jet.level.sendParticles(i == 0 ? ParticleTypes.FLAME : ParticleTypes.SMOKE, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
        jet.at = next;
        return jet.age < LONGEST_FLIGHT || explode(jet, jet.at);
    }

    private static boolean explode(Jet jet, Vec3 at) {
        jet.level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
        jet.level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8f, 1.4f);
        Triggers.hitAround(jet.player, at, jet.radius, jet.damage, 0.3);
        return false;
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        FLYING.clear();
    }
}
