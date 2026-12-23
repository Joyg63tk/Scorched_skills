package net.scorchedskills.event;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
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
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.keyword.Keywords;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.SkillEffect;
import net.scorchedskills.skill.SkillTrees;
import net.scorchedskills.skill.Trigger;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;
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

        if (source.getEntity() instanceof Player attacker && attacker != target) {
            applyOffense(event, attacker, target, source);
        }
        if (target instanceof Player victim) {
            applyDefense(event, victim, source);
        }
    }

    private static void applyOffense(LivingIncomingDamageEvent event, Player attacker, LivingEntity target, DamageSource source) {
        List<PlayerSkills.ActiveEffect> effects = PlayerSkills.get(attacker).activeEffects(SkillTrees.SERVER);
        if (effects.isEmpty()) return;
        Set<String> keywords = Keywords.forAttack(attacker, target, source, effects);
        if (keywords.isEmpty()) return;

        RandomSource random = attacker.getRandom();
        double percent = 0, flat = 0, lifesteal = 0, critChance = 0, critMult = 1, knockback = 0;
        for (PlayerSkills.ActiveEffect a : effects) {
            SkillEffect e = a.effect();
            if (!e.condition().test(keywords)) continue;
            int rank = a.rank();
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

        Triggers.fire(Trigger.ON_HIT, attacker, keywords, target, ScorchedGunsCompat.weaponFor(source, attacker), effects, random);

        float amount = (float) ((event.getAmount() + flat) * Math.max(0.0, 1.0 + percent));
        if (critChance > 0 && random.nextDouble() < critChance) amount *= (float) critMult;
        event.setAmount(amount);

        if (knockback > 0) {
            double dx = attacker.getX() - target.getX();
            double dz = attacker.getZ() - target.getZ();
            target.knockback(knockback, dx, dz);
        }
        if (lifesteal > 0) {
            attacker.heal(amount * (float) Math.min(lifesteal, SkillsConfig.MAX_LIFESTEAL.get()));
        }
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

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && !event.loadedFromDisk()) {
            ScorchedGunsCompat.recordShotOnSpawn(event.getEntity());
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        if (dead.level().isClientSide) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || player == dead) return;
        ItemStack weapon = ScorchedGunsCompat.weaponFor(event.getSource(), player);
        if (weapon.isEmpty()) return;

        List<PlayerSkills.ActiveEffect> effects = PlayerSkills.get(player).activeEffects(SkillTrees.SERVER);
        if (!effects.isEmpty()) {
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
