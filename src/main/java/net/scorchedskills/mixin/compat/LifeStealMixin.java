package net.scorchedskills.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.shadowsoffire.apothic_attributes.impl.AttributeEvents;
import net.minecraft.world.entity.LivingEntity;
import net.scorchedskills.gem.Leech;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Marks the life steal of melee attacks as leech. That of guns is ours already (see BonusDamage). */
@Pseudo
@Mixin(value = AttributeEvents.class, remap = false)
public abstract class LifeStealMixin {
    @WrapOperation(method = "lifeStealOverheal", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;heal(F)V"))
    private void scorchedSkills$leech(LivingEntity attacker, float amount, Operation<Void> heal) {
        Leech.during(attacker, () -> heal.call(attacker, amount));
    }
}
