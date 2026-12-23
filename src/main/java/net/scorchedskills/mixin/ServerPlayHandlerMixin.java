package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.scorchedskills.dualwield.DualWield;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ribs.scguns.common.ShootTracker;
import top.ribs.scguns.common.network.ServerPlayHandler;
import top.ribs.scguns.network.message.C2SMessageShoot;

/** Lets a shot come from the off hand. */
@Mixin(value = ServerPlayHandler.class, remap = false)
public abstract class ServerPlayHandlerMixin {
    @WrapMethod(method = "handleShoot")
    private static void scorched_skills$chooseHand(C2SMessageShoot message, ServerPlayer player, Operation<Void> original) {
        DualWield.fireOnServer(player, () -> original.call(message, player));
    }

    @ModifyExpressionValue(method = "handleShoot", at = @At(value = "INVOKE",
            target = "Ltop/ribs/scguns/common/ShootTracker;getShootTracker(Lnet/minecraft/world/entity/player/Player;)Ltop/ribs/scguns/common/ShootTracker;"))
    private static ShootTracker scorched_skills$trackerPerHand(ShootTracker tracker, @Local(argsOnly = true) ServerPlayer player) {
        return DualWield.trackerFor(player, tracker);
    }
}
