package net.scorchedskills.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.scorchedskills.client.DualWieldClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.animation.AnimationController;
import top.ribs.scguns.item.animated.AnimatedGunItem;

/**
 * Scorched Guns resets the animation of any gun outside the main hand on every tick. While dual wielding, let
 * the off-hand gun finish its shot animation and then idle.
 */
@Mixin(value = AnimatedGunItem.class, remap = false)
public abstract class AnimatedGunItemMixin {
    @Inject(method = "clientInventoryTick", at = @At("HEAD"), cancellable = true)
    private void scorched_skills$tickOffHand(ItemStack stack, Entity entity, int slot, boolean selected, CallbackInfo ci) {
        if (!DualWieldClient.isActive() || entity != Minecraft.getInstance().player
                || stack != Minecraft.getInstance().player.getOffhandItem()) return;
        ci.cancel();
        // The animation only plays on guns marked as drawn.
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putBoolean("IsDrawn", true));

        AnimatedGunItem self = (AnimatedGunItem) (Object) this;
        AnimationController<GeoAnimatable> controller = self.getAnimatableInstanceCache()
                .getManagerForId(GeoItem.getId(stack)).getAnimationControllers().get("controller");
        if (controller == null) return;
        boolean shooting = controller.getCurrentAnimation() != null
                && controller.getCurrentAnimation().animation().name().endsWith("shoot")
                && controller.getAnimationState() != AnimationController.State.STOPPED;
        if (!shooting) controller.tryTriggerAnimation(self.isInCarbineMode(stack) ? "carbine_idle" : "idle");
    }
}
