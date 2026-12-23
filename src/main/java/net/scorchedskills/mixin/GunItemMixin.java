package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.gun.FireModes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.item.GunItem;

/** Full auto from talents: see FireModes. */
@Mixin(value = GunItem.class, remap = false)
public abstract class GunItemMixin {
    @ModifyReturnValue(method = "getModifiedGun", at = @At("RETURN"))
    private Gun scorched_skills$talentFireMode(Gun gun, ItemStack stack) {
        return FireModes.apply(stack, gun);
    }
}
