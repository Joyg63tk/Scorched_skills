package net.scorchedskills.element;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.scorchedskills.ScorchedSkills;

/**
 * Bleeding: damage once a second, more while the target moves. How much depends on the damage that caused it
 * (see Buildup). Some guns of Scorched Guns name an effect scguns:lacerated, which it does not have.
 */
public class LaceratedEffect extends MobEffect {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ScorchedSkills.MODID);
    public static final DeferredHolder<MobEffect, LaceratedEffect> LACERATED = EFFECTS.register("lacerated", LaceratedEffect::new);

    public static final ResourceKey<DamageType> BLEED = ResourceKey.create(Registries.DAMAGE_TYPE, ScorchedSkills.id("bleed"));
    /** Bones, machines and the like. */
    public static final TagKey<EntityType<?>> CANNOT_BLEED = TagKey.create(Registries.ENTITY_TYPE, ScorchedSkills.id("cannot_bleed"));

    private LaceratedEffect() {
        super(MobEffectCategory.HARMFUL, 0x8A0F14);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return duration % 20 == 0;
    }

    @Override
    public boolean applyEffectTick(LivingEntity target, int amplifier) {
        if (target.level() instanceof ServerLevel level) {
            float damage = Buildup.get(target).nextBleed(target);
            // Without a hit that caused it, such as from a command.
            if (damage <= 0) damage = 1 + amplifier;
            HolyDamage.hurtBesides(target, new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(BLEED)), damage);
            level.sendParticles(Element.LACERATION.particle(), target.getX(), target.getY(0.5), target.getZ(), 6, target.getBbWidth() * 0.3, target.getBbHeight() * 0.2, target.getBbWidth() * 0.3, 0);
        }
        return true;
    }
}
