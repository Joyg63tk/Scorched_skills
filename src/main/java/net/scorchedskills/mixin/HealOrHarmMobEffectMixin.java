package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.scorchedskills.xp.Healers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Remembers who healed with an effect such as Instant Health. */
@Mixin(targets = "net.minecraft.world.effect.HealOrHarmMobEffect")
public abstract class HealOrHarmMobEffectMixin {
    @WrapOperation(method = "applyInstantenousEffect", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;heal(F)V"))
    private void scorched_skills$healedBy(LivingEntity target, float amount, Operation<Void> heal, @Local(argsOnly = true, ordinal = 1) Entity healer) {
        Healers.by(healer, () -> heal.call(target, amount));
    }

    @WrapOperation(method = "applyEffectTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;heal(F)V"))
    private void scorched_skills$healedByGiver(LivingEntity target, float amount, Operation<Void> heal) {
        Healers.byGiver(target, MobEffects.HEAL, () -> heal.call(target, amount));
    }
}
