package net.scorchedskills.keyword;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.element.Element;
import net.scorchedskills.element.StatusEffects;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.EffectType;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import net.minecraft.world.effect.MobEffects;
import net.scorchedskills.compat.Headshots;
import net.scorchedskills.dualwield.DualWield;
import net.scorchedskills.skill.SkillTrees;
import net.scorchedskills.status.Statuses;
import net.scorchedskills.weapon.WeaponShots;
import java.util.Set;

/**
 * Builds the keyword set for a hit or a held weapon. Keywords come from four places:
 * <ol>
 *   <li>the gun (weapon type, gun id, ammo, advantage) and data-driven keyword_mappings;</li>
 *   <li>the damage itself (bullet, projectile, explosive, melee, and its element: fire, cold, holy, toxic, laceration, plasma, lightning, concussion or magic);</li>
 *   <li>the situation (aiming or hip_fire, close_range, long_range, target_burning, target_undead, low_health);</li>
 *   <li>the player's own grant_keywords skills, applied until nothing new is added.</li>
 * </ol>
 * Skills then match on the final set, so a skill that gives shotguns "fire" makes every fire skill
 * apply to shotguns too.
 */
public final class Keywords {
    private Keywords() {}

    /** Keywords for a gun the player is holding (used for attribute bonuses). */
    public static Set<String> forHeld(Player player, ItemStack stack, List<PlayerSkills.ActiveEffect> effects) {
        Set<String> out = new HashSet<>();
        ScorchedGunsCompat.addWeaponKeywords(stack, out);
        out.add(ScorchedGunsCompat.isAiming(player) ? "aiming" : "hip_fire");
        if (player.getHealth() <= player.getMaxHealth() * 0.35f) out.add("low_health");
        addPlayerKeywords(player, stack, Statuses.of(player), out);
        applyGrants(out, effects);
        return out;
    }

    /** Keywords for a hit dealt by a player with a gun, or an empty set if it was not gun damage. */
    public static Set<String> forAttack(Player attacker, LivingEntity target, DamageSource source, List<PlayerSkills.ActiveEffect> effects) {
        Set<String> out = new HashSet<>();
        ItemStack weapon = ScorchedGunsCompat.weaponFor(source, attacker);
        if (weapon.isEmpty()) {
            // The gunner of a mounted weapon holds no gun, so only what the shot itself does counts.
            if (!source.is(WeaponShots.MOUNTED)) return out;
            addDamageKeywords(source, out);
            addTargetKeywords(attacker, target, out);
            applyGrants(out, effects);
            return out;
        }
        ScorchedGunsCompat.addWeaponKeywords(weapon, out);
        addDamageKeywords(source, out);
        if (ScorchedGunsCompat.isProjectile(source)) out.add("projectile");
        if (ScorchedGunsCompat.isGunMelee(source, attacker)) {
            out.add("melee");
        } else {
            out.add(ScorchedGunsCompat.wasAimed(source, attacker) ? "aiming" : "hip_fire");
        }

        addTargetKeywords(attacker, target, out);
        if (Headshots.isHeadshot(source.getDirectEntity())) out.add("headshot");
        ItemStack held = attacker.getMainHandItem();
        addPlayerKeywords(attacker, held.getItem() == weapon.getItem() ? held : weapon, Statuses.forHit(attacker, source.getDirectEntity()), out);

        applyGrants(out, effects);
        return out;
    }

    /** Keywords from how far away the target is, and how it and the attacker are doing. */
    private static void addTargetKeywords(Player attacker, LivingEntity target, Set<String> out) {
        double dist = attacker.distanceTo(target);
        if (dist <= 6.0) out.add("close_range");
        if (dist >= 30.0) out.add("long_range");
        if (target.isOnFire()) out.add("target_burning");
        if (target.getType().is(EntityTypeTags.UNDEAD)) out.add("target_undead");
        if (attacker.getHealth() <= attacker.getMaxHealth() * 0.35f) out.add("low_health");
        if (target.hasEffect(MobEffects.BLINDNESS)) out.add("target_blinded");
        if (target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)) out.add("target_slowed");
        if (target.hasEffect(MobEffects.GLOWING)) out.add("target_glowing");
        if (target.hasEffect(StatusEffects.CONCUSSED)) out.add("target_concussed");
    }

    /** Guards against dual wield checks, which need the held keywords themselves. */
    private static final ThreadLocal<Boolean> IN_DUAL_WIELD_CHECK = ThreadLocal.withInitial(() -> false);

    /** Keywords from how the player holds and uses the gun, and from their statuses. */
    private static void addPlayerKeywords(Player player, ItemStack gun, Map<String, Integer> statuses, Set<String> out) {
        if (ScorchedGunsCompat.isFullAuto(gun)) out.add("full_auto");
        if (ScorchedGunsCompat.isOneHanded(gun)) out.add("one_handed");
        if (ScorchedGunsCompat.heat(player, gun) >= 0.6f) out.add("high_heat");
        out.addAll(statuses.keySet());
        if (!IN_DUAL_WIELD_CHECK.get() && !player.level().isClientSide) {
            IN_DUAL_WIELD_CHECK.set(true);
            try {
                if (DualWield.canDualWield(player, PlayerSkills.get(player), SkillTrees.SERVER)) out.add("dual_wielding");
            } finally {
                IN_DUAL_WIELD_CHECK.set(false);
            }
        }
    }

    /** Keywords describing incoming damage to a player, for damage_reduction skills. */
    public static Set<String> forIncoming(DamageSource source) {
        Set<String> out = new HashSet<>();
        out.add("any");
        addDamageKeywords(source, out);
        if (source.is(DamageTypeTags.IS_PROJECTILE) || ScorchedGunsCompat.isProjectile(source)) out.add("projectile");
        if (source.is(DamageTypeTags.IS_FALL)) out.add("fall");
        if (source.getDirectEntity() instanceof LivingEntity && source.getDirectEntity() == source.getEntity()) out.add("melee");
        return out;
    }

    private static void addDamageKeywords(DamageSource source, Set<String> out) {
        if (source.is(ScorchedGunsCompat.BULLET)) out.add("bullet");
        if (source.is(ScorchedGunsCompat.MELEE)) out.add("melee");
        if (source.is(DamageTypeTags.IS_EXPLOSION)) out.add("explosive");
        Element element = Element.ofType(source);
        if (element != null) out.add(element.id());
    }

    private static void applyGrants(Set<String> keywords, List<PlayerSkills.ActiveEffect> effects) {
        // Repeat so grants can chain (shotgun -> fire -> burning bonus), bounded to avoid loops.
        for (int pass = 0; pass < 4; pass++) {
            boolean changed = false;
            for (PlayerSkills.ActiveEffect a : effects) {
                if (a.effect().type() == EffectType.GRANT_KEYWORDS && a.effect().condition().test(keywords)) {
                    changed |= keywords.addAll(a.effect().grant());
                }
            }
            if (!changed) return;
        }
    }
}
