package net.scorchedskills.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.client.DualWieldClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ribs.scguns.common.GripType;
import top.ribs.scguns.common.Gun;

/**
 * Two-handed guns such as most SMGs are held in one hand while paired. Scorched Guns already stops one-handed
 * guns from aiming down sights when the off hand is full, so this also keeps a pair hip-fired.
 */
@Mixin(value = Gun.class, remap = false)
public abstract class GunMixin {
    @ModifyReturnValue(method = "determineGripType", at = @At("RETURN"))
    private GripType scorched_skills$oneHandWhenPaired(GripType grip, ItemStack stack) {
        return DualWieldClient.isPaired(stack) ? GripType.ONE_HANDED : grip;
    }
}
