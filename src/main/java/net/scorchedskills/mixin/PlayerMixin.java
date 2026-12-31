package net.scorchedskills.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.armor.PlagueDoctor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cobwebs and bushes don't hold Gravedigger Boots. */
@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "makeStuckInBlock", at = @At("HEAD"), cancellable = true)
    private void scorched_skills$walkThrough(BlockState block, Vec3 speed, CallbackInfo ci) {
        if (PlagueDoctor.walksThrough((Player) (Object) this, block)) ci.cancel();
    }
}
