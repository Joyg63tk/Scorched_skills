package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TraceableEntity;
import net.scorchedskills.event.ImmuneFrames;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ribs.scguns.entity.throwable.ThrowableNailBombEntity;

/** The same as ProjectileFramesMixin, for the nails of a bomb. */
@Mixin(value = ThrowableNailBombEntity.class, remap = false)
public abstract class NailBombMixin {
    @WrapWithCondition(method = "damageEntityWithShrapnel",
            at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/Entity;invulnerableTime:I", opcode = Opcodes.PUTFIELD))
    private static boolean scorched_skills$keepFrames(Entity target, int frames, @Local(argsOnly = true, ordinal = 1) Entity bomb) {
        return ImmuneFrames.endFor(bomb, bomb instanceof TraceableEntity thrown ? thrown.getOwner() : null, target);
    }
}
