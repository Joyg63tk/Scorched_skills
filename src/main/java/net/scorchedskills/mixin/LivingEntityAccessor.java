package net.scorchedskills.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets extra damage leave the invulnerability after a hit as it was. */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    @Accessor("lastHurt")
    float scorched_skills$getLastHurt();

    @Accessor("lastHurt")
    void scorched_skills$setLastHurt(float amount);
}
