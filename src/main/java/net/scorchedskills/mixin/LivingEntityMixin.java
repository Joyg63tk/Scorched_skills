package net.scorchedskills.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.scorchedskills.core.SoulCoreTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A Soul Core sits inside a hull, which would always hide it. Mobs that see the hull see the core. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "hasLineOfSight", at = @At("HEAD"), cancellable = true)
    private void scorched_skills$seeVehicle(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof SoulCoreTarget target) cir.setReturnValue(target.isVisibleTo((LivingEntity) (Object) this));
    }
}
