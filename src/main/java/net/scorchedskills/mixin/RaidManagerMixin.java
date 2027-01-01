package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.scorchedskills.worldtier.WorldTiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import top.ribs.scguns.entity.player.PlayerGunProgression;
import top.ribs.scguns.entity.raid.RaidManager;

/** The raids that come at night go by the world tier of the player they come for (see WorldTiers). */
@Mixin(value = RaidManager.class, remap = false)
public abstract class RaidManagerMixin {
    @WrapOperation(method = "scheduleRaidForTonight", at = @At(value = "INVOKE",
            target = "Ltop/ribs/scguns/entity/player/PlayerGunProgression;getCurrentRaidLevel()I"))
    private int scorchedSkills$levelOfWorldTier(PlayerGunProgression progression, Operation<Integer> original, @Local ServerPlayer target) {
        return WorldTiers.raidLevel(target, original.call(progression));
    }

    @ModifyVariable(method = "selectRaidForLevel", at = @At("HEAD"), argsOnly = true)
    private int scorchedSkills$levelWithRaids(int level) {
        return WorldTiers.highestRaidLevel(level);
    }
}
