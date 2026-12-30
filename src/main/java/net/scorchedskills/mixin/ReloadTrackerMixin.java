package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.gun.ArcanaRounds;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ribs.scguns.common.AmmoContext;
import top.ribs.scguns.common.ReloadTracker;

/** Arcana Feed: rounds come from the player's Arcana instead of their inventory (see ArcanaRounds). */
@Mixin(value = ReloadTracker.class, remap = false)
public abstract class ReloadTrackerMixin {
    @Shadow @Final private ItemStack stack;

    @WrapMethod(method = {"increaseMagAmmo", "increaseAmmo", "reloadItem"})
    private void scorched_skills$payWithArcana(Player player, Operation<Void> original) {
        if (player instanceof ServerPlayer server) ArcanaRounds.load(server, () -> original.call(player));
        else original.call(player);
    }

    @Inject(method = "hasNoAmmo", at = @At("HEAD"), cancellable = true)
    private void scorched_skills$hasArcana(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (ArcanaRounds.feeds(player, stack)) cir.setReturnValue(false);
    }

    @Inject(method = "findProjectileAmmo", at = @At("HEAD"), cancellable = true)
    private void scorched_skills$ammoFromArcana(Player player, CallbackInfoReturnable<AmmoContext> cir) {
        if (ArcanaRounds.feeds(player, stack)) cir.setReturnValue(ArcanaRounds.supply(player, ScorchedGunsCompat.reloadAmmo(stack)));
        else if (ArcanaRounds.refusesAmmo(player, stack)) cir.setReturnValue(AmmoContext.NONE);
    }

    @WrapOperation(method = {"findProjectileAmmoStacks", "reloadItem"}, at = @At(value = "INVOKE",
            target = "Ltop/ribs/scguns/common/Gun;findAmmoStack(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/Item;)[Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack[] scorched_skills$stacksFromArcana(Player player, Item ammo, Operation<ItemStack[]> original) {
        if (ArcanaRounds.refusesAmmo(player, stack) && !ArcanaRounds.feeds(player, stack)) return new ItemStack[0];
        return ArcanaRounds.feeds(player, stack) ? new ItemStack[]{ArcanaRounds.supply(player, ammo).stack()} : original.call(player, ammo);
    }

    @Inject(method = {
            "shrinkFromAmmoPool([Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;ILnet/minecraft/world/item/Item;)V"},
            at = @At("HEAD"), cancellable = true)
    private void scorched_skills$keepAmmo(ItemStack[] ammo, Player player, int amount, Item item, CallbackInfo ci) {
        if (ArcanaRounds.feeds(player, stack)) ci.cancel();
    }

    /** No fuel can or cell was used up, so there is no empty one to get back. */
    @Inject(method = "handleReloadByproduct", at = @At("HEAD"), cancellable = true)
    private void scorched_skills$noByproduct(Player player, CallbackInfo ci) {
        if (ArcanaRounds.feeds(player, stack)) ci.cancel();
    }
}
