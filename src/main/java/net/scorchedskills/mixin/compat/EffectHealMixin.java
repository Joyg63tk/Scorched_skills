package net.scorchedskills.mixin.compat;

import com.hollingsworth.arsnouveau.common.spell.effect.EffectHeal;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.scorchedskills.xp.Healers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Remembers who cast Ars Nouveau's Heal. */
@Mixin(EffectHeal.class)
public abstract class EffectHealMixin {
    @WrapOperation(method = "onResolveEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;heal(F)V"))
    private void scorched_skills$healedBy(LivingEntity target, float amount, Operation<Void> heal, @Local(argsOnly = true) LivingEntity caster) {
        Healers.by(caster, () -> heal.call(target, amount));
    }
}
