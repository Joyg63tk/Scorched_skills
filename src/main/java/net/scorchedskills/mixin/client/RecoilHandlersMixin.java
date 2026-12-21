package net.scorchedskills.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.scorchedskills.client.DualWieldClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ribs.scguns.client.handler.GunRecoilHandler;
import top.ribs.scguns.client.handler.RecoilHandler;

/** Makes each gun kick only for its own shots. */
@Mixin(value = {RecoilHandler.class, GunRecoilHandler.class}, remap = false)
public abstract class RecoilHandlersMixin {
    @WrapOperation(method = "onRenderOverlay", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemCooldowns;getCooldownPercent(Lnet/minecraft/world/item/Item;F)F"))
    private float scorched_skills$recoilPerHand(ItemCooldowns cooldowns, Item item, float partialTick, Operation<Float> original) {
        return DualWieldClient.isActive() ? DualWieldClient.drawnCooldown(partialTick) : original.call(cooldowns, item, partialTick);
    }
}
