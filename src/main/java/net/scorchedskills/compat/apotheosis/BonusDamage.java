package net.scorchedskills.compat.apotheosis;

import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import dev.shadowsoffire.apothic_attributes.util.AuxDmgTracker;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.scorchedskills.event.Triggers;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Fire damage, cold damage, current health damage and life steal for gun hits. Apothic Attributes only
 * applies these to melee attacks. As there, each kind of damage hurts the same target at most twice a second,
 * so fast guns gain no more from it than slow ones.
 */
final class BonusDamage {
    /** Dealt at the end of the tick: a kill inside the hit that caused it would make the target die twice. */
    private static final List<Hit> PENDING = new ArrayList<>();

    private record Hit(ServerPlayer shooter, LivingEntity target, @Nullable Entity bullet, float fire, float cold, float health) {}

    private BonusDamage() {}

    static void lifeSteal(ServerPlayer shooter, float damage) {
        float share = (float) shooter.getAttributeValue(ALObjects.Attributes.LIFE_STEAL);
        if (share > 0 && damage > 0) shooter.heal(damage * share);
    }

    static void queue(ServerPlayer shooter, LivingEntity target, @Nullable Entity bullet) {
        float fire = (float) shooter.getAttributeValue(ALObjects.Attributes.FIRE_DAMAGE);
        float cold = (float) shooter.getAttributeValue(ALObjects.Attributes.COLD_DAMAGE);
        float health = (float) shooter.getAttributeValue(ALObjects.Attributes.CURRENT_HP_DAMAGE);
        if (fire > 0 || cold > 0 || health > 0) PENDING.add(new Hit(shooter, target, bullet, fire, cold, health));
    }

    static void afterTick(ServerTickEvent.Post event) {
        if (PENDING.isEmpty()) return;
        List<Hit> hits = List.copyOf(PENDING);
        PENDING.clear();
        Triggers.asSecondary(() -> hits.forEach(BonusDamage::deal));
    }

    private static void deal(Hit hit) {
        LivingEntity target = hit.target();
        if (target.isRemoved()) return;
        AuxDmgTracker.executeWith(target, tracker -> {
            hurt(tracker, hit, ALObjects.DamageTypes.CURRENT_HP_DAMAGE, hit.health() * target.getHealth());
            if (hurt(tracker, hit, ALObjects.DamageTypes.FIRE_DAMAGE, hit.fire())) {
                target.setRemainingFireTicks(target.getRemainingFireTicks() + (int) (10 * hit.fire()));
            }
            if (hurt(tracker, hit, ALObjects.DamageTypes.COLD_DAMAGE, hit.cold())) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, (int) Math.min(150, 15 * hit.cold())), hit.shooter());
            }
        });
    }

    /** AuxDmgTracker.attackWith scales damage by the player's melee charge, which means nothing for a gun. */
    private static boolean hurt(AuxDmgTracker tracker, Hit hit, ResourceKey<DamageType> type, float damage) {
        LivingEntity target = hit.target();
        if (damage <= 0.001f || target.isDeadOrDying()) return false;
        tracker.setup(target, type);
        // The bullet stays the direct cause, so that this is neither taken for a melee attack nor loses the gun behind a kill.
        var source = new DamageSource(target.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type),
                hit.bullet(), hit.shooter());
        if (!target.hurt(source, damage)) return false;
        tracker.record(target, type);
        return true;
    }
}
