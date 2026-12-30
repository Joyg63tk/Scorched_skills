package net.scorchedskills.mixin.client;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.scorchedskills.client.ScopeVision;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fades a Nightwatch Scope's night vision in and out. A real Night Vision effect is left alone. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Inject(method = "getNightVisionScale", at = @At("HEAD"), cancellable = true)
    private static void scorched_skills$scopeFade(LivingEntity entity, float partialTick, CallbackInfoReturnable<Float> cir) {
        if (ScopeVision.nightVision(entity) != null && !entity.getActiveEffectsMap().containsKey(MobEffects.NIGHT_VISION)) {
            cir.setReturnValue(ScopeVision.nightStrength(partialTick));
        }
    }
}
