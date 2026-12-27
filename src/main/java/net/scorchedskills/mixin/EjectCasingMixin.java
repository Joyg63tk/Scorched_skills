package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.scorchedskills.gun.ArcanaRounds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ribs.scguns.network.message.C2SMessageEjectCasing;

/** Some guns drop their casings while reloading. A reload with Arcana gives none to collect. */
@Mixin(value = C2SMessageEjectCasing.class, remap = false)
public abstract class EjectCasingMixin {
    @ModifyExpressionValue(method = "/^lambda\\$handle\\$/", at = @At(value = "INVOKE", target = "Ljava/lang/Math;random()D"))
    private static double scorched_skills$noCasing(double roll, @Local ServerPlayer player) {
        return ArcanaRounds.feeds(player, player.getMainHandItem()) ? 1.0 : roll;
    }
}
