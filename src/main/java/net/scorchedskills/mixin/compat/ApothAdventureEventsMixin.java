package net.scorchedskills.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.shadowsoffire.apotheosis.AdventureEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.entity.player.Player;
import net.scorchedskills.worldtier.WorldTiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** The same as ApothMobEventsMixin, for mobs that enter the world without a spawn event, such as raiders and Invaders. */
@Pseudo
@Mixin(value = AdventureEvents.class, remap = false)
public abstract class ApothAdventureEventsMixin {
    @WrapOperation(method = "applyMissedTierAugments", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getNearestPlayer(Lnet/minecraft/world/entity/Entity;D)Lnet/minecraft/world/entity/player/Player;"))
    private Player scorchedSkills$lowestTierNearby(Level level, Entity mob, double distance, Operation<Player> original) {
        return WorldTiers.whoseTier(level, mob.getX(), mob.getY(), mob.getZ(), original.call(level, mob, distance));
    }
}
