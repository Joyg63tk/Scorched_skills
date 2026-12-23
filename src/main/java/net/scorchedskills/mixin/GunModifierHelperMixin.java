package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.gun.FireRates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ribs.scguns.util.GunModifierHelper;

/** Fire rate from talents: see FireRates. Every fire rate lookup in Scorched Guns ends here. */
@Mixin(value = GunModifierHelper.class, remap = false)
public abstract class GunModifierHelperMixin {
    @ModifyReturnValue(method = "getModifiedRate", at = @At("RETURN"))
    private static int scorched_skills$talentFireRate(int rate, ItemStack stack) {
        return FireRates.apply(stack, rate);
    }
}
