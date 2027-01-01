package net.scorchedskills.compat.apotheosis;

import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import dev.shadowsoffire.apothic_attributes.util.AuxDmgTracker;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.scorchedskills.element.HolyDamage;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.gem.Leech;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Fire damage, cold damage, current health damage and life steal for gun hits. Apothic Attributes only
 * applies these to melee attacks, where each kind of damage hurts the same target at most twice a second. Here
 * that limit is only kept for current health damage, of which fast guns would deal too much.
 */
final class BonusDamage {
    /** Dealt at the end of the tick: a kill inside the hit that caused it would make the target die twice. */
    private static final List<Hit> PENDING = new ArrayList<>();

    private record Hit(ServerPlayer shooter, LivingEntity target, @Nullable Entity bullet, float fire, float cold, float health) {}

    private BonusDamage() {}

    static void lifeSteal(ServerPlayer shooter, float damage) {
        float share = (float) shooter.getAttributeValue(ALObjects.Attributes.LIFE_STEAL);
        if (share > 0 && damage > 0) Leech.heal(shooter, damage * share);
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
        });
        // Whether the target burns or slows down is up to StatusBuildup, as with any fire or cold damage.
        hurt(hit, ALObjects.DamageTypes.FIRE_DAMAGE, hit.fire());
        hurt(hit, ALObjects.DamageTypes.COLD_DAMAGE, hit.cold());
    }

    /** AuxDmgTracker.attackWith scales damage by the player's melee charge, which means nothing for a gun. */
    private static void hurt(AuxDmgTracker tracker, Hit hit, ResourceKey<DamageType> type, float damage) {
        LivingEntity target = hit.target();
        if (damage <= 0.001f || target.isDeadOrDying()) return;
        tracker.setup(target, type);
        if (target.hurt(source(hit, type), damage)) tracker.record(target, type);
    }

    /** Dealt with every shot. */
    private static void hurt(Hit hit, ResourceKey<DamageType> type, float damage) {
        if (damage > 0.001f && !hit.target().isDeadOrDying()) HolyDamage.hurtBesides(hit.target(), source(hit, type), damage);
    }

    /** The bullet stays the direct cause, so that this is neither taken for a melee attack nor loses the gun behind a kill. */
    private static DamageSource source(Hit hit, ResourceKey<DamageType> type) {
        return new DamageSource(hit.target().level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type),
                hit.bullet(), hit.shooter());
    }
}
