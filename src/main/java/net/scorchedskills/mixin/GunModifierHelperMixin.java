package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.gem.GemEffect;
import net.scorchedskills.gun.FireRates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ribs.scguns.util.GunModifierHelper;

/** Fire rate from talents (see FireRates) and smaller magazines. Every fire rate and capacity lookup in Scorched Guns ends here. */
@Mixin(value = GunModifierHelper.class, remap = false)
public abstract class GunModifierHelperMixin {
    @ModifyReturnValue(method = "getModifiedRate", at = @At("RETURN"))
    private static int scorched_skills$talentFireRate(int rate, ItemStack stack) {
        return FireRates.apply(stack, rate);
    }

    /** The Glass Chamber gem halves the magazine, attachments included. */
    @ModifyReturnValue(method = "getModifiedAmmoCapacity", at = @At("RETURN"))
    private static int scorched_skills$halfMagazine(int rounds, ItemStack stack) {
        return rounds > 1 && GemEffect.GLASS_CHAMBER.on(stack) > 0 ? (rounds + 1) / 2 : rounds;
    }
}
