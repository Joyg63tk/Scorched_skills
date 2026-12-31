package net.scorchedskills.mixin.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.scorchedskills.client.ArmorVision;
import net.scorchedskills.client.SetVision;
import net.scorchedskills.client.ScopeVision;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Outlines what a Seeker Scope or a set helmet highlights, for this player only. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
    private void scorched_skills$scopeHighlight(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (ScopeVision.isHighlighted(entity) || ArmorVision.isThreat(entity) || SetVision.isBurningEnemy(entity)) cir.setReturnValue(true);
    }
}
