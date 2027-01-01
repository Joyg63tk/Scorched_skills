package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.scorchedskills.gem.LastStand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A player whom the Last Stand gem keeps from healing counts as unhurt, or regeneration would use up food for nothing. */
@Mixin(FoodData.class)
public abstract class FoodDataMixin {
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isHurt()Z"))
    private boolean scorched_skills$cannotHeal(boolean hurt, @Local(argsOnly = true) Player player) {
        return hurt && !LastStand.stopsHealing(player);
    }
}
