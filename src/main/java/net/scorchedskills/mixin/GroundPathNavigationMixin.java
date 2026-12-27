package net.scorchedskills.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.scorchedskills.core.AttackTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/**
 * Sends mobs right up to a machine they attack. The game would send them to the first free spot above it, and where the
 * machine stands lower than the ground around it, as in a geode, a ledge out of reach can be just as close to that.
 */
@Mixin(GroundPathNavigation.class)
abstract class GroundPathNavigationMixin extends PathNavigation {
    private GroundPathNavigationMixin(Mob mob, Level level) {
        super(mob, level);
    }

    @Inject(method = "createPath(Lnet/minecraft/world/entity/Entity;I)Lnet/minecraft/world/level/pathfinder/Path;", at = @At("HEAD"), cancellable = true)
    private void scorched_skills$besideTheMachine(Entity target, int accuracy, CallbackInfoReturnable<Path> info) {
        if (target instanceof AttackTarget) info.setReturnValue(createPath(Set.of(target.blockPosition()), accuracy));
    }
}
