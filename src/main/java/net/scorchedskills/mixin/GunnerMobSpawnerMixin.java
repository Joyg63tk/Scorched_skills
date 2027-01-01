package net.scorchedskills.mixin;

import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.scorchedskills.worldtier.WorldTiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ribs.scguns.config.GunnerMobConfig;
import top.ribs.scguns.config.GunnerMobSpawner;

/** Scorched Guns still decides which mobs carry a gun; the world tier decides which gun (see WorldTiers). */
@Mixin(value = GunnerMobSpawner.class, remap = false)
public abstract class GunnerMobSpawnerMixin {
    @Inject(method = "equipProgressionGun", at = @At("HEAD"), cancellable = true)
    private static void scorchedSkills$gunOfWorldTier(PathfinderMob mob, Player player, CallbackInfo ci) {
        if (WorldTiers.armGunner(mob, player)) ci.cancel();
    }

    @Inject(method = "equipThematicGun", at = @At("HEAD"), cancellable = true)
    private static void scorchedSkills$illagersKeepUp(PathfinderMob mob, GunnerMobConfig.MobGunnerData data, CallbackInfo ci) {
        if (!mob.getType().is(WorldTiers.FOLLOWS_WORLD_TIER)) return;
        Player player = mob.level().getNearestPlayer(mob, 128);
        if (player != null) player = WorldTiers.whoseTier(mob.level(), mob.getX(), mob.getY(), mob.getZ(), player);
        if (player != null && WorldTiers.forMobGuns(player) > 0 && WorldTiers.armGunner(mob, player)) ci.cancel();
    }
}
