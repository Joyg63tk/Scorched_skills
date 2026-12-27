package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.gun.ArcanaRounds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ribs.scguns.common.AmmoContext;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.network.message.C2SMessageSwapAmmo;

/** Arcana Feed: the ammo type can change without carrying the new ammo, and Arcana rounds don't come out as items. */
@Mixin(value = C2SMessageSwapAmmo.class, remap = false)
public abstract class SwapAmmoMixin {
    @WrapOperation(method = "/^lambda\\$handle\\$/", at = @At(value = "INVOKE",
            target = "Ltop/ribs/scguns/common/Gun;findAmmo(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/Item;)Ltop/ribs/scguns/common/AmmoContext;"))
    private static AmmoContext scorched_skills$chooseFromArcana(Player player, Item ammo, Operation<AmmoContext> original) {
        return ArcanaRounds.couldLoad(player, player.getMainHandItem(), ammo) ? ScorchedGunsCompat.endlessAmmo(ammo) : original.call(player, ammo);
    }

    @WrapOperation(method = "/^lambda\\$handle\\$/", at = @At(value = "INVOKE",
            target = "Ltop/ribs/scguns/common/Gun;setSelectedProjectileItem(Lnet/minecraft/world/item/ItemStack;Ltop/ribs/scguns/common/Gun;Lnet/minecraft/world/item/Item;)V"))
    private static void scorched_skills$takeOutArcana(ItemStack stack, Gun gun, Item ammo, Operation<Void> original, @Local ServerPlayer player) {
        ArcanaRounds.takeOut(player, stack, Integer.MAX_VALUE);
        original.call(stack, gun, ammo);
    }
}
