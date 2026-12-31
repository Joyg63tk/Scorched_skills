package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.scorchedskills.armor.PlagueDoctor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Poison spares the last point of health, except for that of a whole Plague Doctor set. */
@Mixin(targets = "net.minecraft.world.effect.PoisonMobEffect")
public abstract class PoisonMobEffectMixin {
    @ModifyExpressionValue(method = "applyEffectTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getHealth()F"))
    private float scorched_skills$noCure(float health, @Local(argsOnly = true) LivingEntity sick) {
        return health <= 1 && health > 0 && PlagueDoctor.poisonKills(sick) ? 2 : health;
    }
}
