package net.scorchedskills.element;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Creeper;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import org.jetbrains.annotations.Nullable;

/** The mob effects of elements whose status the game has no effect for. */
public final class StatusEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ScorchedSkills.MODID);

    /** Bleeding. Some guns of Scorched Guns name an effect scguns:lacerated, which it does not have. */
    public static final DeferredHolder<MobEffect, LaceratedEffect> LACERATED = EFFECTS.register("lacerated", LaceratedEffect::new);
    /** Half the armor gone per level, and more damage from everything (see meltdownMultiplier). */
    public static final DeferredHolder<MobEffect, MobEffect> MELTDOWN = EFFECTS.register("meltdown", () -> new MobEffect(MobEffectCategory.HARMFUL, 0xFF7A1A) {}
            .addAttributeModifier(Attributes.ARMOR, ScorchedSkills.id("meltdown_armor"), -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.ARMOR_TOUGHNESS, ScorchedSkills.id("meltdown_toughness"), -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    /** Mobs can neither move nor attack (see LivingEntityMixin). Players and bosses are slower instead, and all deal less damage. */
    public static final DeferredHolder<MobEffect, MobEffect> CONCUSSED = EFFECTS.register("concussed", () -> new MobEffect(MobEffectCategory.HARMFUL, 0xD9C27A) {}
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, ScorchedSkills.id("concussed_speed"), -0.4, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.FLYING_SPEED, ScorchedSkills.id("concussed_flying"), -0.4, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    /** By the whole Frost Witch set. Works like a concussion, but slows bosses more and weakens nobody. */
    public static final DeferredHolder<MobEffect, MobEffect> FROZEN_SOLID = EFFECTS.register("frozen_solid", () -> new MobEffect(MobEffectCategory.HARMFUL, 0x9FD8E8, ParticleTypes.SNOWFLAKE) {}
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, ScorchedSkills.id("frozen_speed"), -0.7, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.FLYING_SPEED, ScorchedSkills.id("frozen_flying"), -0.7, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    /** Bosses and others that a concussion slows but does not stop. */
    public static final TagKey<EntityType<?>> RESISTS_STAGGER = TagKey.create(Registries.ENTITY_TYPE, ScorchedSkills.id("resists_stagger"));

    private StatusEffects() {}

    /** Whether a concussion or ice keeps this creature from doing anything. */
    public static boolean isStaggered(LivingEntity target) {
        return target instanceof Mob && (target.hasEffect(CONCUSSED) || target.hasEffect(FROZEN_SOLID)) && !target.getType().is(RESISTS_STAGGER);
    }

    /** Breaks off what a mob was doing when it was staggered. */
    public static void interrupt(LivingEntity target) {
        if (!isStaggered(target)) return;
        ((Mob) target).getNavigation().stop();
        target.stopUsingItem();
        // Its fuse burns on without its AI.
        if (target instanceof Creeper creeper && !creeper.isIgnited()) creeper.setSwellDir(-1);
    }

    /** What damage dealt by this creature is multiplied by. */
    public static double concussionMultiplier(@Nullable Entity attacker) {
        return attacker instanceof LivingEntity living && living.hasEffect(CONCUSSED) ? 1 - SkillsConfig.CONCUSSION_WEAKENS.get() : 1;
    }

    /** What damage to this creature is multiplied by. Most monsters have little armor to lose, so this is what they feel. */
    public static double meltdownMultiplier(LivingEntity target) {
        MobEffectInstance meltdown = target.getEffect(MELTDOWN);
        return meltdown == null ? 1 : 1 + SkillsConfig.MELTDOWN_DAMAGE.get() * (meltdown.getAmplifier() + 1);
    }
}
