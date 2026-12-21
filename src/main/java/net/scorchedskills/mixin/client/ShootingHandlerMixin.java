package net.scorchedskills.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.client.DualWieldClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ribs.scguns.client.handler.ShootingHandler;

/** Alternates hands on each shot while dual wielding, with a cooldown per hand. */
@Mixin(value = ShootingHandler.class, remap = false)
public abstract class ShootingHandlerMixin {
    @WrapMethod(method = "fire")
    private void scorched_skills$alternate(Player player, ItemStack heldItem, Operation<Void> original) {
        if (DualWieldClient.isActive()) DualWieldClient.fire(player, stack -> original.call(player, stack));
        else original.call(player, heldItem);
    }

    @WrapOperation(method = "fire", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemCooldowns;isOnCooldown(Lnet/minecraft/world/item/Item;)Z"))
    private boolean scorched_skills$handOnCooldown(ItemCooldowns cooldowns, Item item, Operation<Boolean> original) {
        return DualWieldClient.isFiring() ? DualWieldClient.onCooldown() : original.call(cooldowns, item);
    }

    @WrapOperation(method = "fire", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemCooldowns;addCooldown(Lnet/minecraft/world/item/Item;I)V"))
    private void scorched_skills$handCooldown(ItemCooldowns cooldowns, Item item, int ticks, Operation<Void> original) {
        if (DualWieldClient.isFiring()) DualWieldClient.startCooldown(ticks);
        else original.call(cooldowns, item, ticks);
    }
}
