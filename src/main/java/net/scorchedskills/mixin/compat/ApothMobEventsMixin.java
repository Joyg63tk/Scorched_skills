package net.scorchedskills.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.shadowsoffire.apotheosis.mobs.ApothMobEvents;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.entity.player.Player;
import net.scorchedskills.worldtier.WorldTiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Apotheosis goes by the nearest player; this protects new players who have experienced ones around (see WorldTiers.whoseTier). */
@Pseudo
@Mixin(value = ApothMobEvents.class, remap = false)
public abstract class ApothMobEventsMixin {
    @WrapOperation(method = "finalizeMobSpawns", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/ServerLevelAccessor;getNearestPlayer(DDDDZ)Lnet/minecraft/world/entity/player/Player;"))
    private Player scorchedSkills$lowestTierNearby(ServerLevelAccessor level, double x, double y, double z, double distance, boolean creative, Operation<Player> original) {
        return WorldTiers.whoseTier(level, x, y, z, original.call(level, x, y, z, distance, creative));
    }
}
