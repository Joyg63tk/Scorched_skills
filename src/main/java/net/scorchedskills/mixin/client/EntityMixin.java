package net.scorchedskills.mixin.client;

import net.minecraft.world.entity.Entity;
import net.scorchedskills.client.ArmorVision;
import net.scorchedskills.client.SetVision;
import net.scorchedskills.client.ScopeVision;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Colors the outlines of a Seeker Scope and of set helmets. The game only uses the team color for outlines. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void scorched_skills$scopeColor(CallbackInfoReturnable<Integer> cir) {
        Entity self = (Entity) (Object) this;
        if (!self.level().isClientSide) return;
        int color = ScopeVision.outlineColor(self);
        if (color < 0) color = ArmorVision.outlineColor(self);
        if (color < 0) color = SetVision.outlineColor(self);
        if (color >= 0) cir.setReturnValue(color);
    }
}
