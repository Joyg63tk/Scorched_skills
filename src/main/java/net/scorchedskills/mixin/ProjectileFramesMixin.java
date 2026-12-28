package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.world.entity.Entity;
import net.scorchedskills.event.ImmuneFrames;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import top.ribs.scguns.entity.projectile.BearPackShellProjectileEntity;
import top.ribs.scguns.entity.projectile.BuckshotProjectileEntity;
import top.ribs.scguns.entity.projectile.OsborneSlugProjectileEntity;
import top.ribs.scguns.entity.projectile.ProjectileEntity;
import top.ribs.scguns.entity.projectile.ShatterRoundProjectileEntity;
import top.ribs.scguns.entity.projectile.ShotballProjectileEntity;

/** Scorched Guns ends its target's immune frames around each hit. When gun damage ignores them, only the shot's own frames end. */
@Mixin(value = {ProjectileEntity.class, BearPackShellProjectileEntity.class, BuckshotProjectileEntity.class, OsborneSlugProjectileEntity.class,
        ShatterRoundProjectileEntity.class, ShotballProjectileEntity.class}, remap = false)
public abstract class ProjectileFramesMixin {
    @WrapWithCondition(method = {"onHit", "onHitEntity", "handleEntityCollision", "damageEntityWithShrapnel"},
            at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/Entity;invulnerableTime:I", opcode = Opcodes.PUTFIELD))
    private boolean scorched_skills$keepFrames(Entity target, int frames) {
        ProjectileEntity self = (ProjectileEntity) (Object) this;
        return ImmuneFrames.endFor(self, self.getShooter(), target);
    }
}
