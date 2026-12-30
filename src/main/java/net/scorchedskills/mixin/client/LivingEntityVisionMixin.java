package net.scorchedskills.mixin.client;

import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.scorchedskills.client.ScopeVision;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Behind a Nightwatch Scope, this client's own player seems to have Night Vision, so that light, fog and shader
 * packs all treat it as the potion. The effect list stays as it is: no icon, and nothing on the server.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityVisionMixin {
    @Inject(method = "hasEffect", at = @At("RETURN"), cancellable = true)
    private void scorched_skills$hasScopeVision(Holder<MobEffect> effect, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && effect == MobEffects.NIGHT_VISION && scorched_skills$scope() != null) cir.setReturnValue(true);
    }

    @Inject(method = "getEffect", at = @At("RETURN"), cancellable = true)
    private void scorched_skills$scopeVision(Holder<MobEffect> effect, CallbackInfoReturnable<MobEffectInstance> cir) {
        if (cir.getReturnValue() == null && effect == MobEffects.NIGHT_VISION && scorched_skills$scope() != null) cir.setReturnValue(scorched_skills$scope());
    }

    @Unique
    private MobEffectInstance scorched_skills$scope() {
        LivingEntity self = (LivingEntity) (Object) this;
        return self.level().isClientSide ? ScopeVision.nightVision(self) : null;
    }
}
