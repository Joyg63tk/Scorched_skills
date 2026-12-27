package net.scorchedskills.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.scorchedskills.element.HolyDamage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Players who can't hurt each other (same team, or PvP off) can still heal each other with holy hits. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void scorched_skills$holyHeals(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (amount > 0 && source.getEntity() instanceof Player attacker && attacker != self
                && HolyDamage.isHit(source, attacker) && HolyDamage.healedInstead(attacker, self)) cir.setReturnValue(false);
    }
}
