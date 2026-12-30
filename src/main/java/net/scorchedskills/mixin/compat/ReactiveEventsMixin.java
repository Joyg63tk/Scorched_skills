package net.scorchedskills.mixin.compat;

import com.hollingsworth.arsnouveau.common.event.ReactiveEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.compat.ScorchedGunsCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The left click fires a gun, so it does not cast the gun's Reactive spell too. GunSpells casts it when the gun hits. */
@Mixin(ReactiveEvents.class)
public abstract class ReactiveEventsMixin {
    @Inject(method = "castSpell", at = @At("HEAD"), cancellable = true)
    private static void scorchedSkills$gunsCastOnHit(LivingEntity caster, ItemStack stack, CallbackInfo ci) {
        if (ScorchedGunsCompat.isGun(stack)) ci.cancel();
    }
}
