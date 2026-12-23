package net.scorchedskills.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.gun.FireRates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ribs.scguns.client.handler.ShootingHandler;
import top.ribs.scguns.common.Gun;

/**
 * The wait Scorched Guns puts on the gun after each shot the client fires. Uses the exact talent fire
 * rate with the leftover carried between shots, instead of the rounded-down value (see FireRates).
 */
@Mixin(value = ShootingHandler.class, remap = false)
public abstract class ShootingHandlerMixin {
    @WrapOperation(method = "fire", at = @At(value = "INVOKE",
            target = "Ltop/ribs/scguns/util/GunCompositeStatHelper;getCompositeRate(Lnet/minecraft/world/item/ItemStack;Ltop/ribs/scguns/common/Gun;Lnet/minecraft/world/entity/player/Player;)I"))
    private int scorched_skills$carryFireRate(ItemStack stack, Gun gun, Player player, Operation<Integer> original) {
        int base;
        FireRates.SKIP.set(true);
        try {
            base = original.call(stack, gun, player);
        } finally {
            FireRates.SKIP.set(false);
        }
        return FireRates.nextClientWait(stack, base);
    }
}
