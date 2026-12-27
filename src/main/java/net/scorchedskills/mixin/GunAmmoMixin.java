package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.gun.ArcanaRounds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ribs.scguns.common.Gun;

/** An empty gun can still fire on Arcana: see ArcanaRounds. */
@Mixin(value = Gun.class, remap = false)
public abstract class GunAmmoMixin {
    @ModifyReturnValue(method = "hasAmmo", at = @At("RETURN"))
    private static boolean scorched_skills$orArcana(boolean hasAmmo, ItemStack stack) {
        return hasAmmo || ArcanaRounds.canFire(stack);
    }
}
