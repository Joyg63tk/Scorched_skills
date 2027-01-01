package net.scorchedskills.element;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.armor.FrostWitch;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.gem.GemEffect;
import net.scorchedskills.worldtier.MobTraits;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

/** Elemental damage leaves a status once it is a large enough share of the target's max health (see Buildup). */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class StatusBuildup {
    private StatusBuildup() {}

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        DamageSource source = event.getSource();
        float damage = event.getNewDamage() + MobTraits.shielded(event);
        if (target.level().isClientSide || damage <= 0 || target.isDeadOrDying() || source.is(Element.NO_BUILDUP)) return;
        if (target instanceof Player && !SkillsConfig.STATUS_ON_PLAYERS.get()) return;
        LivingEntity attacker = source.getEntity() instanceof LivingEntity living ? living : null;
        Set<Element> elements = Element.of(source, target);
        for (Element element : elements) add(target, attacker, element, damage);
        if (attacker != null && attacker != target && elements.contains(Element.LIGHTNING) && !elements.contains(Element.COLD)) {
            float cold = GemEffect.CONDUCTOR.worn(attacker);
            if (cold > 0) add(target, attacker, Element.COLD, damage * cold);
        }
        if (!elements.isEmpty()) BuildupSync.changed(target);
    }

    private static void add(LivingEntity target, @Nullable LivingEntity attacker, Element element, float damage) {
        double needed = target.getMaxHealth() * SkillsConfig.STATUS_HEALTH_SHARE.get() * ElementAttributes.threshold(attacker, element);
        double share = damage / Math.max(0.01, needed);
        Buildup buildup = Buildup.get(target);
        if (element == Element.FIRE) {
            if (target.fireImmune()) return;
            if (target.getRandom().nextDouble() < buildup.addFlammability(target, share)) ignite(target, attacker, buildup, damage);
            return;
        }
        double potency = ElementAttributes.potency(attacker, element);
        if (element == Element.LIGHTNING) {
            // Lightning from the sky has nobody whose enemies it could strike, and is a strike already.
            if (attacker == null || attacker == target) return;
            double dealt = fill(buildup, target, element, share, damage);
            if (dealt <= 0) return;
            // Counted as if the bar had its full size: a lower threshold must not make the strike weaker.
            double whole = dealt / ElementAttributes.threshold(attacker, element);
            double strike = Math.max(damage * SkillsConfig.STRIKE_SHARE.get(), whole * ElementAttributes.strikeBuildupShare(attacker));
            strike = Math.max(strike, SkillsConfig.STRIKE_MIN_DAMAGE.get()) * potency;
            if (strike <= 0) return;
            LightningStrike.call(attacker, target, (float) strike);
            show(target, element);
            return;
        }
        if (element == Element.LACERATION) {
            lacerate(target, attacker, buildup, share, damage, potency);
            return;
        }
        leave(target, attacker, element, share, damage, potency, SkillsConfig.STATUS_RESISTANCE_SECONDS.get());
    }

    /** For the elements that leave a mob effect. */
    private static void leave(LivingEntity target, @Nullable LivingEntity attacker, Element element, double share, float damage, double potency, double resistanceSeconds) {
        if (element == Element.COLD && FrostWitch.isWarm(target)) return;
        // Nothing builds up during a concussion: explosives would never let a mob act again.
        if (element == Element.CONCUSSION && target.hasEffect(StatusEffects.CONCUSSED)) return;
        int ticks = (int) (20 * SkillsConfig.STATUS_SECONDS.get(element).get() * potency);
        // Every 100% more potency is one more level. A concussion only lasts longer.
        int amplifier = element == Element.CONCUSSION ? 0 : element.amplifier() + Math.max(0, (int) Math.floor(potency + 1e-6) - 1);
        MobEffectInstance status = new MobEffectInstance(element.effect(), ticks, amplifier);
        if (ticks <= 0 || !target.canBeAffected(status)) return;
        if (Buildup.get(target).fill(target, element, share, damage, SkillsConfig.STATUS_RESISTANCE.get(), 20 * resistanceSeconds) <= 0) return;
        if (target.addEffect(status, attacker) && attacker instanceof Player player && player != target) {
            Triggers.markAppliedBy(target, element.effect().getRegisteredName(), player);
            if (element == Element.PLASMA) spreadMeltdown(target, player, status);
        }
        if (element == Element.CONCUSSION) StatusEffects.interrupt(target);
        show(target, element);
    }

    /** Fills a creature's bar by this share without a hit, whatever its health. The attacker's threshold and the target's resistance count as usual. */
    public static void addShare(LivingEntity target, Player attacker, Element element, double share) {
        leave(target, attacker, element, share / ElementAttributes.threshold(attacker, element), 1, ElementAttributes.potency(attacker, element), SkillsConfig.STATUS_RESISTANCE_SECONDS.get());
        BuildupSync.changed(target);
    }

    /** The same for something that always fills just this share. */
    public static void fillBar(LivingEntity target, Player attacker, Element element, double share) {
        leave(target, attacker, element, share, 1, ElementAttributes.potency(attacker, element), 0);
        BuildupSync.changed(target);
    }

    /** Gives another creature the statuses of this one for a part of the time they have left. */
    public static void spread(LivingEntity from, LivingEntity to, Player player, double part) {
        int bleeds = 0;
        for (Element element : Element.values()) {
            MobEffectInstance status = element.effect() == null ? null : from.getEffect(element.effect());
            if (status == null || status.isInfiniteDuration()) continue;
            int ticks = (int) (status.getDuration() * part);
            if (element == Element.LACERATION && to.getType().is(LaceratedEffect.CANNOT_BLEED)) continue;
            if (ticks <= 0 || !to.addEffect(new MobEffectInstance(element.effect(), ticks, status.getAmplifier()), player)) continue;
            Triggers.markAppliedBy(to, element.effect().getRegisteredName(), player);
            if (element == Element.CONCUSSION) StatusEffects.interrupt(to);
            if (element == Element.LACERATION) bleeds = ticks;
            show(to, element);
        }
        int fire = to.fireImmune() ? 0 : (int) (from.getRemainingFireTicks() * part);
        Buildup.get(from).spreadTo(from, to, fire, bleeds);
        if (fire <= 0) return;
        keepBurning(to, fire);
        show(to, Element.FIRE);
    }

    /** With the meltdown_radius attribute, enemies around the target melt along with it. */
    private static void spreadMeltdown(LivingEntity target, Player player, MobEffectInstance status) {
        double radius = player.getAttributeValue(ElementAttributes.MELTDOWN_RADIUS);
        if (radius <= 0) return;
        for (LivingEntity enemy : Triggers.enemiesNear(player, target.position(), radius, target)) {
            if (HolyDamage.isAlly(player, enemy) || enemy instanceof Player && !SkillsConfig.STATUS_ON_PLAYERS.get()) continue;
            if (!enemy.addEffect(new MobEffectInstance(status), player)) continue;
            Triggers.markAppliedBy(enemy, StatusEffects.MELTDOWN.getRegisteredName(), player);
            show(enemy, Element.PLASMA);
        }
    }

    private static void lacerate(LivingEntity target, @Nullable LivingEntity attacker, Buildup buildup, double share, float damage, double potency) {
        // As with fire, the 19 put the first damage a second from now.
        int ticks = (int) (20 * SkillsConfig.STATUS_SECONDS.get(Element.LACERATION).get()) + 19;
        MobEffectInstance status = new MobEffectInstance(StatusEffects.LACERATED, ticks);
        if (ticks < 20 || target.getType().is(LaceratedEffect.CANNOT_BLEED) || !target.canBeAffected(status)) return;
        double dealt = fill(buildup, target, Element.LACERATION, share, damage);
        if (dealt <= 0) return;
        // From the whole bar, because the pellets that fill it are weak by themselves. A lower threshold must not weaken it.
        double still = Math.max(1, dealt / ElementAttributes.threshold(attacker, Element.LACERATION) * SkillsConfig.BLEED_SHARE.get()) * potency;
        double moving = still * SkillsConfig.BLEED_MOVING.get();
        still += (moving - still) * ElementAttributes.bleedWhileStill(attacker);
        if (!buildup.bleed(target, (float) still, (float) moving, ticks)) return;
        if (target.addEffect(status, attacker) && attacker instanceof Player player && player != target) {
            Triggers.markAppliedBy(target, StatusEffects.LACERATED.getRegisteredName(), player);
        }
        show(target, Element.LACERATION);
    }

    private static double fill(Buildup buildup, LivingEntity target, Element element, double share, float damage) {
        return buildup.fill(target, element, share, damage, SkillsConfig.STATUS_RESISTANCE.get(), 20 * SkillsConfig.STATUS_RESISTANCE_SECONDS.get());
    }

    /** Sets a target on fire as a fire hit of this much damage does. */
    public static void ignite(LivingEntity target, @Nullable LivingEntity attacker, Buildup buildup, float damage) {
        double seconds = SkillsConfig.STATUS_SECONDS.get(Element.FIRE).get();
        // Never weaker than ordinary fire, which deals 1 damage per second.
        float burn = (float) (Math.max(1, damage * SkillsConfig.BURN_SHARE.get()) * ElementAttributes.potency(attacker, Element.FIRE));
        // Fire hurts whenever its remaining ticks are a multiple of 20: this puts the first time a second from now.
        int ticks = (int) (20 * seconds) + 19;
        if (seconds <= 0 || !buildup.burn(target, burn, ticks)) return;
        keepBurning(target, ticks);
        show(target, Element.FIRE);
    }

    /** Longer fire that still hurts at the same moment of each second, so that fast guns do not put its damage off forever. */
    private static void keepBurning(LivingEntity target, int ticks) {
        int left = target.getRemainingFireTicks();
        if (left <= 0) {
            target.igniteForTicks(ticks);
            return;
        }
        int full = Mth.ceil(ticks * target.getAttributeValue(Attributes.BURNING_TIME));
        if (left < full) target.setRemainingFireTicks(full - (full - left) % 20);
    }

    private static void show(LivingEntity target, Element element) {
        if (target.level() instanceof ServerLevel level) {
            level.sendParticles(element.particle(), target.getX(), target.getY(0.6), target.getZ(), 16, target.getBbWidth() * 0.4, target.getBbHeight() * 0.3, target.getBbWidth() * 0.4, 0.05);
        }
    }

    /** Many mobs of Scorched Guns time their shots outside of their AI, so a stagger has to take the shot itself. */
    @SubscribeEvent
    public static void onShot(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || event.loadedFromDisk()) return;
        if (ScorchedGunsCompat.shooterOf(event.getEntity()) instanceof LivingEntity living && StatusEffects.isStaggered(living)) event.setCanceled(true);
    }

    /** Nor do staggered mobs hurt anyone with their body, as slimes would. One that was already bound to blow up still does. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onMelee(LivingIncomingDamageEvent event) {
        if (!event.getEntity().level().isClientSide && event.getSource().getDirectEntity() instanceof LivingEntity attacker
                && !event.getSource().is(DamageTypeTags.IS_EXPLOSION) && StatusEffects.isStaggered(attacker)) event.setCanceled(true);
    }

    private static boolean dealingBurn, hastened;

    /** Burning hurts now, although a second may not have passed yet. */
    public static void burnNow(LivingEntity target) {
        hastened = true;
        try {
            target.hurt(target.damageSources().onFire(), 1);
        } finally {
            hastened = false;
        }
    }

    /**
     * Burning hurts as much as the hit that caused it says, once a second. It leaves the invulnerability after
     * hits alone; otherwise each burn would take its damage off the next shot of a fast gun.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onBurn(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || !event.getSource().is(DamageTypes.ON_FIRE) || dealingBurn) return;
        Buildup buildup = Buildup.get(target);
        float burn = buildup.burnDamage(target);
        if (burn <= 0) return;
        event.setCanceled(true);
        if (!buildup.burnReady(target, hastened ? 10 : 20)) return;
        dealingBurn = true;
        try {
            HolyDamage.hurtBesides(target, event.getSource(), burn);
        } finally {
            dealingBurn = false;
        }
    }
}
