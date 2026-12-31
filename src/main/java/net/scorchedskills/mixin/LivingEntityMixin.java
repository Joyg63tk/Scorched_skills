package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.scorchedskills.armor.FrostWitch;
import net.scorchedskills.core.AttackTarget;
import net.scorchedskills.element.StatusEffects;
import net.scorchedskills.event.ImmuneFrames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Shadow
    protected float lastHurt;

    /** Damage of guns and statuses neither waits for the immune frames nor starts them. Each shot has its own instead. */
    @WrapMethod(method = "hurt")
    private boolean scorched_skills$ignoreImmuneFrames(DamageSource source, float amount, Operation<Boolean> original) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!ImmuneFrames.ignoredBy(source, self)) return original.call(source, amount);
        int frames = self.invulnerableTime;
        float last = lastHurt, sameShot = ImmuneFrames.lastHit(source, self);
        self.invulnerableTime = sameShot > 0 ? ImmuneFrames.FRAMES : 0;
        lastHurt = sameShot;
        try {
            boolean hurt = original.call(source, amount);
            if (hurt) ImmuneFrames.remember(source, self, lastHurt, sameShot > 0);
            return hurt;
        } finally {
            self.invulnerableTime = frames;
            lastHurt = last;
        }
    }

    /** Immobile mobs skip their AI, but still fall and get knocked back. */
    @ModifyReturnValue(method = "isImmobile", at = @At("RETURN"))
    private boolean scorched_skills$staggered(boolean immobile) {
        return immobile || StatusEffects.isStaggered((LivingEntity) (Object) this);
    }

    /** Snowstep Boots don't slip. */
    @ModifyExpressionValue(method = "travel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;getFriction(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/Entity;)F"))
    private float scorched_skills$grip(float friction) {
        return FrostWitch.friction((LivingEntity) (Object) this, friction);
    }

    /** A Soul Core sits inside a hull, which would always hide it. Mobs that see the hull see the core. */
    @Inject(method = "hasLineOfSight", at = @At("HEAD"), cancellable = true)
    private void scorched_skills$seeVehicle(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof AttackTarget target) cir.setReturnValue(target.isVisibleTo((LivingEntity) (Object) this));
    }
}
