package net.scorchedskills.event;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.arcana.ArcanaEvents;
import net.scorchedskills.skill.SkillEffect;

import java.util.List;

/** Pulls the enemies around a spot together and slows them. */
public final class SoulTether {
    /** Speed per block of distance that carries a creature about that far, with a small hop. */
    private static final double PULL = 0.28;

    private SoulTether() {}

    /** The enemies that using it now would pull. */
    public static List<LivingEntity> targets(Player player, SkillEffect e) {
        Vec3 at = Strikes.aimedAt(player, e.range());
        return at == null ? List.of() : Triggers.enemiesNear(player, at, e.radius(), null);
    }

    static void pull(Player player, SkillEffect e) {
        Vec3 at = Strikes.aimedAt(player, e.range());
        if (at == null || !(player.level() instanceof ServerLevel level)) return;
        for (LivingEntity enemy : targets(player, e)) {
            Vec3 way = at.subtract(enemy.position()).multiply(1, 0, 1);
            double give = 1 - Math.min(1, enemy.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            // Without the ground to slow it down at first, it flies about twice as far.
            if (!enemy.onGround()) way = way.scale(0.5);
            enemy.setDeltaMovement(way.x * PULL * give, 0.3 * give, way.z * PULL * give);
            enemy.hurtMarked = true;
            if (enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, e.duration(), e.amplifier()), player)) {
                Triggers.markAppliedBy(enemy, MobEffects.MOVEMENT_SLOWDOWN.getRegisteredName(), player);
            }
            ArcanaEvents.trail(level, enemy.getBoundingBox().getCenter(), at.add(0, 0.5, 0));
        }
        level.playSound(null, at.x, at.y, at.z, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.5f, 0.6f);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.5f, 0.8f);
    }
}
