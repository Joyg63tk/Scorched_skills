package net.scorchedskills.mixin.client;

import net.scorchedskills.client.DualWieldClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ribs.scguns.client.handler.ReloadHandler;

/** Reloading a pair moves on to the off-hand gun once the main one has nothing to load. */
@Mixin(value = ReloadHandler.class, remap = false)
public abstract class ReloadHandlerMixin {
    @Inject(method = "setReloading", at = @At("HEAD"), cancellable = true)
    private void scorched_skills$reloadOffHand(boolean reloading, CallbackInfo ci) {
        if (reloading && DualWieldClient.reloadOffHand()) ci.cancel();
    }
}
