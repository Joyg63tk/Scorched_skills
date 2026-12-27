package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.compat.Headshots;
import net.scorchedskills.element.HolyDamage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ribs.scguns.entity.projectile.ProjectileEntity;

/** Records Scorched Guns' headshot decision for the hit it is about to deal (see Headshots), and lets holy bullets reach allies. */
@Mixin(value = ProjectileEntity.class, remap = false)
public abstract class ProjectileEntityMixin {
    @Inject(method = "onHitEntity", at = @At("HEAD"))
    private void scorched_skills$beginHit(Entity entity, Vec3 hitVec, Vec3 startVec, Vec3 endVec, boolean headshot, CallbackInfo ci) {
        Headshots.begin((Entity) (Object) this, headshot);
    }

    @Inject(method = "onHitEntity", at = @At("RETURN"))
    private void scorched_skills$endHit(Entity entity, Vec3 hitVec, Vec3 startVec, Vec3 endVec, boolean headshot, CallbackInfo ci) {
        Headshots.end();
    }

    /** Bullets skip players they can't hurt. Holy ones must still reach allies to heal them. */
    @WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;canHarmPlayer(Lnet/minecraft/world/entity/player/Player;)Z"))
    private boolean scorched_skills$reachAllies(Player shooter, Player hit, Operation<Boolean> original) {
        return original.call(shooter, hit) || HolyDamage.reachesAlly(shooter, hit);
    }
}
