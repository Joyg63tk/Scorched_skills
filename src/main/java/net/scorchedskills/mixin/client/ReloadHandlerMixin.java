package net.scorchedskills.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.client.DualWieldClient;
import net.scorchedskills.gun.ArcanaRounds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ribs.scguns.client.handler.ReloadHandler;
import top.ribs.scguns.common.AmmoContext;
import top.ribs.scguns.common.Gun;

/** Reloading a pair moves on to the off-hand gun once the main one has nothing to load. Tells when Arcana Feed lacks Arcana. */
@Mixin(value = ReloadHandler.class, remap = false)
public abstract class ReloadHandlerMixin {
    @Inject(method = "setReloading", at = @At("HEAD"), cancellable = true)
    private void scorched_skills$reloadOffHand(boolean reloading, CallbackInfo ci) {
        if (reloading && DualWieldClient.reloadOffHand()) ci.cancel();
    }

    /** Without ammo and with too little Arcana the reload never starts, so the player is told why. */
    @WrapOperation(method = "setReloading", at = @At(value = "INVOKE",
            target = "Ltop/ribs/scguns/common/Gun;findReloadAmmo(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Ltop/ribs/scguns/common/Gun;)Ltop/ribs/scguns/common/AmmoContext;"))
    private AmmoContext scorched_skills$tellLackingArcana(Player player, ItemStack stack, Gun gun, Operation<AmmoContext> original) {
        AmmoContext found = original.call(player, stack, gun);
        if (found.stack().isEmpty() && ArcanaRounds.lacksArcana(player, stack)) ArcanaRounds.tellLacking(player, stack, false);
        return found;
    }

    /** Changing the ammo type turns Arcana rounds back into Arcana, which can pay for the new ones. */
    @Inject(method = "prepareAmmoSwapReload", at = @At("HEAD"))
    private static void scorched_skills$expectArcana(ItemStack stack, CallbackInfo ci) {
        ArcanaRounds.expectReturned(Minecraft.getInstance().player, stack);
    }
}
