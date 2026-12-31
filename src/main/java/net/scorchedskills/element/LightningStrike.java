package net.scorchedskills.element;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.gadget.Gadgets;
import net.scorchedskills.gadget.StrikeBolt;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * What enough lightning damage calls down: a bolt that hurts the target and the attacker's enemies around it
 * and sets them on fire. It is not a real lightning bolt, so it spares allies, blocks, creepers and villagers,
 * and it strikes under a roof too.
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class LightningStrike {
    public static final ResourceKey<DamageType> STRIKE = ResourceKey.create(Registries.DAMAGE_TYPE, ScorchedSkills.id("lightning_strike"));

    /** Dealt at the end of the tick, like extra holy damage. */
    private static final List<Strike> PENDING = new ArrayList<>();

    private record Strike(LivingEntity attacker, @Nullable LivingEntity target, ServerLevel level, Vec3 at, float damage) {
        boolean covers(Strike other) {
            return other.attacker == attacker && other.level == level && (target != null && other.target == target || other.at.distanceTo(at) <= SkillsConfig.STRIKE_RADIUS.get());
        }
    }

    private LightningStrike() {}

    static void call(LivingEntity attacker, LivingEntity target, float damage) {
        if (target.level() instanceof ServerLevel level) PENDING.add(new Strike(attacker, target, level, target.position(), damage));
    }

    /** Strikes a place, and the attacker's enemies around it. */
    public static void callAt(LivingEntity attacker, Vec3 at, float damage) {
        if (attacker.level() instanceof ServerLevel level) PENDING.add(new Strike(attacker, null, level, at, damage));
    }

    @SubscribeEvent
    public static void afterTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) return;
        List<Strike> strikes = new ArrayList<>();
        // Shock guns hit several enemies at once: a strike covers those near it, so they call no more of their own.
        PENDING.sort(Comparator.comparingDouble(Strike::damage).reversed());
        for (Strike strike : PENDING) if (strikes.stream().noneMatch(s -> s.covers(strike))) strikes.add(strike);
        PENDING.clear();
        Triggers.asSecondary(() -> strikes.forEach(LightningStrike::land));
    }

    private static void land(Strike strike) {
        ServerLevel level = strike.level();
        Vec3 at = strike.at();
        StrikeBolt bolt = new StrikeBolt(Gadgets.STRIKE_BOLT.get(), level);
        bolt.moveTo(at);
        level.addFreshEntity(bolt);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y + 0.3, at.z, 40, 1, 0.3, 1, 0.3);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 1.5f, 1.2f);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1f, 1.5f);

        DamageSource source = new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(STRIKE), null, strike.attacker());
        for (LivingEntity victim : victims(strike)) {
            if (HolyDamage.hurtBesides(victim, source, strike.damage()) && victim.isAlive() && !victim.fireImmune()) {
                StatusBuildup.ignite(victim, strike.attacker(), Buildup.get(victim), strike.damage());
            }
        }
    }

    private static List<LivingEntity> victims(Strike strike) {
        List<LivingEntity> out = new ArrayList<>();
        LivingEntity target = strike.target(), attacker = strike.attacker();
        if (target != null && target.isAlive() && target.level() == strike.level()) out.add(target);
        double radius = SkillsConfig.STRIKE_RADIUS.get();
        if (radius <= 0 || attacker.level() != strike.level()) return out;
        if (attacker instanceof Player player) {
            for (LivingEntity enemy : Triggers.enemiesNear(player, strike.at(), radius, target)) {
                if (!HolyDamage.isAlly(player, enemy) && (!(enemy instanceof Player) || SkillsConfig.STATUS_ON_PLAYERS.get())) out.add(enemy);
            }
        } else if (SkillsConfig.STATUS_ON_PLAYERS.get()) {
            // Mobs with shock weapons are after players.
            out.addAll(strike.level().getEntitiesOfClass(Player.class, new AABB(strike.at(), strike.at()).inflate(radius),
                    p -> p != target && p.isAlive() && p.position().distanceTo(strike.at()) <= radius && !attacker.isAlliedTo(p)));
        }
        return out;
    }
}
