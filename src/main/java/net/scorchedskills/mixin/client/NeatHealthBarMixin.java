package net.scorchedskills.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.scorchedskills.compat.neat.NeatBuildup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Neat is optional and has no API, so this draws right after its health bar, before its text. If another version
 * of Neat works differently, the status icons are missing and nothing else breaks.
 */
@Pseudo
@Mixin(targets = "vazkii.neat.HealthBarRenderer", remap = false)
public abstract class NeatHealthBarMixin {
    @Inject(method = "hookRender", at = @At(value = "INVOKE", target = "Lvazkii/neat/NeatConfig$ConfigAccess;textColor()Ljava/lang/String;"), require = 0)
    private static void scorchedSkills$statusBars(CallbackInfo ci, @Local(argsOnly = true) Entity entity, @Local(argsOnly = true) PoseStack pose,
                                                  @Local(argsOnly = true) MultiBufferSource buffers) {
        NeatBuildup.render(entity, pose, buffers);
    }
}
