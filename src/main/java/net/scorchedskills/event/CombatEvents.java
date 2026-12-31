package net.scorchedskills.event;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.armor.SetHits;
import net.scorchedskills.compat.Headshots;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.element.StatusEffects;
import net.scorchedskills.gun.GunAttributes;
import net.scorchedskills.gun.GunSpells;
import net.scorchedskills.keyword.Keywords;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.SkillEffect;
import net.scorchedskills.skill.SkillTrees;
import net.scorchedskills.skill.Trigger;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.scorchedskills.skill.EffectType;
import net.scorchedskills.status.Statuses;
import net.scorchedskills.weapon.WeaponShots;
import top.ribs.scguns.event.GunFireEvent;
import java.util.Set;

/** Applies skill effects to gun hits, reduces incoming damage, and awards skill XP for gun kills. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class CombatEvents {
    private CombatEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) return;
        DamageSource source = event.getSource();

        if (source.getEntity() instanceof Player attacker && attacker != target && !Triggers.isSecondary()) {
            applyGunAttributes(event, attacker, source);
            applyOffense(event, attacker, target, source);
        }
        applyVulnerability(event, target);
        double melting = StatusEffects.meltdownMultiplier(target);
        if (melting > 1) event.setAmount(event.getAmount() * (float) melting);
        double concussed = StatusEffects.concussionMultiplier(source.getEntity());
        if (concussed != 1) event.setAmount(event.getAmount() * (float) concussed);
        double marked = Marks.bonus(target);
        if (marked > 0) event.setAmount(event.getAmount() * (float) (1.0 + marked));
        // /kill deals the most damage there is. More than that is infinite and would leave the target with broken health.
        if (Float.isInfinite(event.getAmount())) event.setAmount(Float.MAX_VALUE);
        if (target instanceof Player victim) {
            applyDefense(event, victim, source);
        }
    }

    private static void applyGunAttributes(LivingIncomingDamageEvent event, Player attacker, DamageSource source) {
        double multiplier = ScorchedGunsCompat.beamDamageMultiplier(source, attacker);
        if (Headshots.isHeadshot(source.getDirectEntity())) multiplier *= attacker.getAttributeValue(GunAttributes.HEADSHOT_DAMAGE);
        if (multiplier != 1) event.setAmount((float) (event.getAmount() * multiplier));
    }

    private static void applyOffense(LivingIncomingDamageEvent event, Player attacker, LivingEntity target, DamageSource source) {
        List<PlayerSkills.ActiveEffect> effects = PlayerSkills.get(attacker).activeEffects(SkillTrees.SERVER);
        Set<String> keywords = effects.isEmpty() ? Set.of() : Keywords.forAttack(attacker, target, source, effects);
        double percent = SetHits.damageBonus(attacker, target, source);
        if (keywords.isEmpty()) {
            if (percent > 0) event.setAmount((float) (event.getAmount() * (1 + percent)));
            SetHits.onHit(attacker, target, source, event.getAmount());
            return;
        }

        RandomSource random = attacker.getRandom();
        Map<String, Integer> statuses = Statuses.forHit(attacker, source.getDirectEntity());
        double flat = 0, lifesteal = 0, critChance = 0, critMult = 1, knockback = 0;
        for (PlayerSkills.ActiveEffect a : effects) {
            SkillEffect e = a.effect();
            if (!e.condition().test(keywords)) continue;
            // per_stack effects scale with the stacks of a status, and do nothing without it.
            int rank = a.rank() * (e.perStack().isEmpty() ? 1 : statuses.getOrDefault(e.perStack(), 0));
            switch (e.type()) {
                case DAMAGE_PERCENT -> percent += e.value() * rank;
                case DAMAGE_FLAT -> flat += e.value() * rank;
                case LIFESTEAL -> lifesteal += e.value() * rank;
                case KNOCKBACK -> knockback += e.value() * rank;
                case CRIT -> {
                    critChance += e.chance() * rank;
                    critMult = Math.max(critMult, e.multiplier());
                }
                default -> {}
            }
        }

        float amount = (float) ((event.getAmount() + flat) * Math.max(0.0, 1.0 + percent));
        if (critChance > 0 && random.nextDouble() < critChance) amount *= (float) critMult;
        event.setAmount(amount);
        SetHits.onHit(attacker, target, source, amount);

        Triggers.fire(Trigger.ON_HIT, attacker, keywords, target, ScorchedGunsCompat.weaponFor(source, attacker), effects, random, amount);

        if (knockback > 0) {
            double dx = attacker.getX() - target.getX();
            double dz = attacker.getZ() - target.getZ();
            target.knockback(knockback, dx, dz);
        }
        if (lifesteal > 0) {
            attacker.heal(amount * (float) Math.min(lifesteal, SkillsConfig.MAX_LIFESTEAL.get()));
        }
    }

    /**
     * Vulnerability talents: the target takes more damage from every source for each tracked effect
     * on it that the talent's owner applied (and that is still on it).
     */
    private static void applyVulnerability(LivingIncomingDamageEvent event, LivingEntity target) {
        if (!target.getPersistentData().contains(Triggers.APPLIED_TAG) || !(target.level() instanceof ServerLevel level)) return;
        CompoundTag applied = target.getPersistentData().getCompound(Triggers.APPLIED_TAG);
        Map<UUID, List<String>> byPlayer = new HashMap<>();
        for (String effectId : applied.getAllKeys()) {
            byPlayer.computeIfAbsent(applied.getUUID(effectId), u -> new ArrayList<>()).add(effectId);
        }
        double bonus = 0;
        for (Map.Entry<UUID, List<String>> entry : byPlayer.entrySet()) {
            Player owner = Triggers.applier(level, entry.getKey());
            if (owner == null) continue;
            for (PlayerSkills.ActiveEffect a : PlayerSkills.get(owner).activeEffects(SkillTrees.SERVER)) {
                if (a.effect().type() != EffectType.VULNERABILITY) continue;
                int active = 0;
                for (String effectId : entry.getValue()) {
                    if (!a.effect().effects().contains(effectId)) continue;
                    var holder = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(effectId));
                    if (holder.isPresent() && target.hasEffect(holder.get())) active++;
                }
                bonus += a.effect().value() * a.rank() * active;
            }
        }
        if (bonus > 0) event.setAmount(event.getAmount() * (float) (1.0 + bonus));
    }

    private static void applyDefense(LivingIncomingDamageEvent event, Player victim, DamageSource source) {
        List<PlayerSkills.ActiveEffect> effects = PlayerSkills.get(victim).activeEffects(SkillTrees.SERVER);
        if (effects.isEmpty()) return;
        Set<String> keywords = Keywords.forIncoming(source);
        double reduction = 0;
        for (PlayerSkills.ActiveEffect a : effects) {
            if (a.effect().type() == net.scorchedskills.skill.EffectType.DAMAGE_REDUCTION && a.effect().condition().test(keywords)) {
                reduction += a.effect().value() * a.rank();
            }
        }
        if (reduction > 0) {
            reduction = Math.min(reduction, SkillsConfig.MAX_DAMAGE_REDUCTION.get());
            event.setAmount(event.getAmount() * (float) (1.0 - reduction));
        }
    }

    /** Arcana Shield: after armor and everything else, what is left of the damage costs Arcana before it costs health. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDamage(LivingDamageEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getNewDamage() <= 0
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Set<String> statuses = Statuses.of(player).keySet();
        if (statuses.isEmpty()) return;
        for (PlayerSkills.ActiveEffect a : PlayerSkills.get(player).activeEffects(SkillTrees.SERVER)) {
            SkillEffect e = a.effect();
            if (e.type() != EffectType.ARCANA_SHIELD || !statuses.contains(e.status())) continue;
            float price = (float) Math.max(0.01, e.value());
            float blocked = Math.min(event.getNewDamage(), Mana.amount(player) / price);
            if (blocked <= 0) return;
            Mana.set(player, Mana.amount(player) - blocked * price);
            event.setNewDamage(event.getNewDamage() - blocked);
            player.serverLevel().sendParticles(ParticleTypes.ENCHANTED_HIT, player.getX(), player.getY(0.6), player.getZ(), 12, 0.4, 0.6, 0.4, 0.1);
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.PLAYERS, 1.2f, 0.7f);
            return;
        }
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && !event.loadedFromDisk()) {
            ScorchedGunsCompat.recordShotOnSpawn(event.getEntity());
        }
    }

    /** Statuses that last until the next shot end once a shot is fired (its bullets already carry them). */
    @SubscribeEvent
    public static void onShot(GunFireEvent.Post event) {
        if (!event.getEntity().level().isClientSide) Statuses.consume(event.getEntity(), "shot");
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || player == dead) return;
        ItemStack weapon = ScorchedGunsCompat.weaponFor(event.getSource(), player);
        // A gun's spell gives skill XP for its kills, but sets off no talents.
        boolean spell = weapon.isEmpty() && GunSpells.isCasting();
        if (weapon.isEmpty() && !spell && !event.getSource().is(WeaponShots.MOUNTED)) return;

        List<PlayerSkills.ActiveEffect> effects = PlayerSkills.get(player).activeEffects(SkillTrees.SERVER);
        if (!spell && !effects.isEmpty()) {
            Set<String> keywords = Keywords.forAttack(player, dead, event.getSource(), effects);
            if (!keywords.isEmpty()) Triggers.fire(Trigger.ON_KILL, player, keywords, dead, weapon, effects, player.getRandom());
        }
        if (dead instanceof Player) return;

        int xp = (int) Math.round(dead.getMaxHealth() * SkillsConfig.XP_PER_MAX_HEALTH.get());
        if (xp <= 0) return;
        PlayerSkills skills = PlayerSkills.get(player);
        int levels = skills.addXp(xp);
        if (levels > 0) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "message.scorched_skills.level_up", skills.level(), skills.unspentPoints()), true);
        }
        ModNetwork.syncSkills(player);
    }
}
