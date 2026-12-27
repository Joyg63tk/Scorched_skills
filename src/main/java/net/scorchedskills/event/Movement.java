package net.scorchedskills.event;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.skill.SkillEffect;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Active talents that move the player. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class Movement {
    /** The longest a launch protects from fall damage, if the player does not land before. */
    private static final int SAFE_TICKS = 200;
    /** Game time until which a launched player's next landing does not hurt. */
    private static final Map<UUID, Long> SAFE_LANDING = new ConcurrentHashMap<>();

    private Movement() {}

    /** Whether the player moves by themselves, and not in a seat, a bed or on a mount. */
    public static boolean isFree(Player player) {
        return !player.isPassenger() && !player.isSleeping();
    }

    /** Throws the player forward and up. The landing does not hurt. */
    static void launch(Player player, SkillEffect e, int rank) {
        if (!isFree(player)) return;
        Vec3 ahead = Vec3.directionFromRotation(0, player.getYRot()).scale(e.value() * rank);
        player.setDeltaMovement(ahead.x, e.lift(), ahead.z);
        // Tells the player's own client too.
        player.hurtMarked = true;
        player.resetFallDistance();
        SAFE_LANDING.put(player.getUUID(), player.level().getGameTime() + SAFE_TICKS);
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY(), player.getZ(), 25, 0.2, 0.05, 0.2, 0.08);
            level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY(), player.getZ(), 8, 0.2, 0.05, 0.2, 0.02);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.2f, 0.8f);
        }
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
    }
}
