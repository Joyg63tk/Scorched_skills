package net.scorchedskills.mixin.client;

import net.scorchedskills.client.DualWieldClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ribs.scguns.client.render.gun.animated.AnimatedGunRenderer;

/** Each gun is held in one hand while dual wielding. */
@Mixin(value = AnimatedGunRenderer.class, remap = false)
public abstract class AnimatedGunRendererMixin {
    @Inject(method = "renderLeftArm", at = @At("HEAD"), cancellable = true)
    private void scorched_skills$hideSupportArm(CallbackInfo ci) {
        if (DualWieldClient.hidesSupportArm()) ci.cancel();
    }
}
