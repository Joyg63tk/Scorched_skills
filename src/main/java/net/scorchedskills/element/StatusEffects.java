package net.scorchedskills.element;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;

/** The mob effects of elements whose status the game has no effect for. */
public final class StatusEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ScorchedSkills.MODID);

    /** Bleeding. Some guns of Scorched Guns name an effect scguns:lacerated, which it does not have. */
    public static final DeferredHolder<MobEffect, LaceratedEffect> LACERATED = EFFECTS.register("lacerated", LaceratedEffect::new);
    /** Half the armor gone per level, and more damage from everything (see meltdownMultiplier). */
    public static final DeferredHolder<MobEffect, MobEffect> MELTDOWN = EFFECTS.register("meltdown", () -> new MobEffect(MobEffectCategory.HARMFUL, 0xFF7A1A) {}
            .addAttributeModifier(Attributes.ARMOR, ScorchedSkills.id("meltdown_armor"), -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.ARMOR_TOUGHNESS, ScorchedSkills.id("meltdown_toughness"), -0.5, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    private StatusEffects() {}

    /** What damage to this creature is multiplied by. Most monsters have little armor to lose, so this is what they feel. */
    public static double meltdownMultiplier(LivingEntity target) {
        MobEffectInstance meltdown = target.getEffect(MELTDOWN);
        return meltdown == null ? 1 : 1 + SkillsConfig.MELTDOWN_DAMAGE.get() * (meltdown.getAmplifier() + 1);
    }
}
