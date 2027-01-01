package net.scorchedskills.compat.apotheosis;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.scorchedskills.arcana.SkillSlots;
import net.scorchedskills.element.StatusBuildup;
import net.scorchedskills.event.Triggers;

/** Carries out the Blooded affixes that are not part of a gun hit (see ApotheosisCompat for those). */
final class BloodedEffects {
    private static final String SECOND_WIND = "blooded_second_wind";
    private static final double CONTAGION_RANGE = 6;
    private static final int SAFE_TICKS = 40;

    private BloodedEffects() {}

    /** The best value among what the player wears. */
    private static float worn(Player player, BloodedAffix.Effect effect, boolean least) {
        float best = 0;
        for (ItemStack armor : player.getArmorSlots()) {
            float value = BloodedAffix.of(armor, effect);
            if (value > 0 && (best == 0 || (least ? value < best : value > best))) best = value;
        }
        return best;
    }

    static void secondWind(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        float seconds = worn(player, BloodedAffix.Effect.SECOND_WIND, true);
        long now = player.level().getGameTime();
        SkillSlots cooldowns = SkillSlots.get(player);
        if (seconds <= 0 || cooldowns.onCooldown(SECOND_WIND, now)) return;
        cooldowns.startCooldown(SECOND_WIND, now, Math.round(seconds * 20));
        event.setCanceled(true);
        player.setHealth(1);
        // Or the next bullet of the same burst would finish the job.
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, SAFE_TICKS, 4, false, false, true));
        player.serverLevel().sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY(0.5), player.getZ(), 20, 0.4, 0.6, 0.4, 0.2);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2f, 1f);
    }

    static void reloaded(Player player) {
        float seconds = worn(player, BloodedAffix.Effect.RELOAD_RUSH, false);
        if (seconds > 0) player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, Math.round(seconds * 20), 1, false, false, true));
    }

    static void spread(ServerPlayer killer, LivingEntity dead, ItemStack weapon) {
        float share = BloodedAffix.of(weapon, BloodedAffix.Effect.CONTAGION);
        if (share <= 0) return;
        for (LivingEntity enemy : Triggers.enemiesNear(killer, dead.position(), CONTAGION_RANGE, dead)) StatusBuildup.spread(dead, enemy, killer, share);
        ((ServerLevel) dead.level()).sendParticles(ParticleTypes.CRIMSON_SPORE, dead.getX(), dead.getY(0.5), dead.getZ(), 40, 2, 0.5, 2, 0);
    }
}
