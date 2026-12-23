package net.scorchedskills.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.scorchedskills.client.DualWieldClient;
import net.scorchedskills.gun.FireRates;
import top.ribs.scguns.common.Gun;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ribs.scguns.client.handler.ShootingHandler;
import top.ribs.scguns.compat.PlayerReviveHelper;

/** Gives each hand its own trigger and cooldown while dual wielding. */
@Mixin(value = ShootingHandler.class, remap = false)
public abstract class ShootingHandlerMixin {
    @Shadow private boolean doEmptyClick;
    @Shadow private int slot;

    @Shadow public abstract void fire(Player player, ItemStack heldItem);
    @Shadow private boolean isInGame() { throw new AssertionError(); }

    /** Each hand has its own trigger while dual wielding. */
    @Inject(method = "onPostClientTick", at = @At("HEAD"), cancellable = true)
    private void scorched_skills$twoTriggers(ClientTickEvent.Post event, CallbackInfo ci) {
        Player player = Minecraft.getInstance().player;
        // Despite its name, isInGame is true when a screen is open or the window is not focused.
        if (player == null || !DualWieldClient.isActive() || isInGame() || PlayerReviveHelper.isBleeding(player)) return;
        ci.cancel();
        if (!DualWieldClient.isTriggerDown()) doEmptyClick = true;
        DualWieldClient.pullTriggers(player, gun -> fire(player, gun));
        slot = player.getInventory().selected;
    }

    /** Tells the server the player is shooting for either trigger. */
    @WrapOperation(method = "onHandleShooting", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;isDown()Z"))
    private boolean scorched_skills$eitherTrigger(KeyMapping key, Operation<Boolean> original) {
        return DualWieldClient.isActive() ? DualWieldClient.isTriggerDown() : original.call(key);
    }

    /**
     * The wait after each shot, with the exact talent fire rate and the leftover carried between
     * shots instead of the rounded-down value (see FireRates).
     */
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
