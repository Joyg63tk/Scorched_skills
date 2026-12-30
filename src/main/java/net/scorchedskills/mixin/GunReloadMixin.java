package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.gun.ArcanaRounds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ribs.scguns.common.AmmoContext;
import top.ribs.scguns.common.Gun;

/** Arcana Feed: a gun that reloads with Arcana finds its ammo without the player carrying any (see ArcanaRounds). */
@Mixin(value = Gun.class, remap = false)
public abstract class GunReloadMixin {
    @Inject(method = "findReloadAmmo", at = @At("HEAD"), cancellable = true)
    private static void scorched_skills$fromArcana(Player player, ItemStack stack, Gun gun, CallbackInfoReturnable<AmmoContext> cir) {
        if (ArcanaRounds.feeds(player, stack)) cir.setReturnValue(ArcanaRounds.supply(player, ScorchedGunsCompat.reloadAmmo(stack)));
        else if (ArcanaRounds.refusesAmmo(player, stack)) cir.setReturnValue(AmmoContext.NONE);
    }

    /** The ammo counter of a mana gun shows how many rounds the player's mana is good for. */
    @Inject(method = "getReserveAmmoCount(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Ltop/ribs/scguns/common/Gun;)I",
            at = @At("HEAD"), cancellable = true)
    private static void scorched_skills$manaInReserve(Player player, ItemStack stack, Gun gun, CallbackInfoReturnable<Integer> cir) {
        if (!player.isCreative() && ArcanaRounds.isManaGun(stack)) cir.setReturnValue(ArcanaRounds.affordable(player, stack));
    }

    /** Ammo types the player can pay for with Arcana can be chosen too. */
    @WrapOperation(method = "cycleSelectedAvailableProjectileItem", at = @At(value = "INVOKE",
            target = "Ltop/ribs/scguns/common/Gun;findAmmo(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/Item;)Ltop/ribs/scguns/common/AmmoContext;"))
    private static AmmoContext scorched_skills$chooseFromArcana(Player player, Item ammo, Operation<AmmoContext> original,
                                                                @Local(argsOnly = true) ItemStack stack) {
        return ArcanaRounds.couldLoad(player, stack, ammo) ? ScorchedGunsCompat.endlessAmmo(ammo) : original.call(player, ammo);
    }
}
