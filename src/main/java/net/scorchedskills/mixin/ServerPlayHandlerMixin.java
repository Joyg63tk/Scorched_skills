package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.defense.Barriers;
import net.scorchedskills.dualwield.DualWield;
import net.scorchedskills.event.ImmuneFrames;
import net.scorchedskills.gun.ArcanaRounds;
import net.scorchedskills.gun.FreeRounds;
import net.scorchedskills.gun.Shots;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.common.ShootTracker;
import top.ribs.scguns.common.network.ServerPlayHandler;
import top.ribs.scguns.network.message.C2SMessageShoot;

/** Lets a shot come from the off hand, and keeps track of rounds from Arcana. */
@Mixin(value = ServerPlayHandler.class, remap = false)
public abstract class ServerPlayHandlerMixin {
    @WrapMethod(method = "handleShoot")
    private static void scorched_skills$chooseHand(C2SMessageShoot message, ServerPlayer player, Operation<Void> original) {
        DualWield.fireOnServer(player, () -> {
            ItemStack gun = player.getMainHandItem();
            ArcanaRounds.beforeShot(gun);
            Shots.fire(player, gun, () -> original.call(message, player));
            ArcanaRounds.afterShot(gun);
        });
    }

    @ModifyExpressionValue(method = "handleShoot", at = @At(value = "INVOKE",
            target = "Ltop/ribs/scguns/common/ShootTracker;getShootTracker(Lnet/minecraft/world/entity/player/Player;)Ltop/ribs/scguns/common/ShootTracker;"))
    private static ShootTracker scorched_skills$trackerPerHand(ShootTracker tracker, @Local(argsOnly = true) ServerPlayer player) {
        return DualWield.trackerFor(player, tracker);
    }

    /** Free shots count as ones from a gun that ignores its ammo. */
    @ModifyExpressionValue(method = {"handleShoot", "consumeAmmo"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/nbt/CompoundTag;getBoolean(Ljava/lang/String;)Z"))
    private static boolean scorched_skills$freeRound(boolean ignoresAmmo, @Local(argsOnly = true) ServerPlayer player) {
        return ignoresAmmo || FreeRounds.covers(player, player.getMainHandItem());
    }

    /** Beams end their target's immune frames after each hit, as bullets do (see ProjectileFramesMixin). */
    @WrapWithCondition(method = "handleBeamEffects", at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/Entity;invulnerableTime:I", opcode = Opcodes.PUTFIELD))
    private static boolean scorched_skills$keepFrames(Entity target, int frames) {
        return ImmuneFrames.endFor(null, null, target);
    }

    /** Beams end at the walls of Barrier Projectors. */
    @WrapOperation(method = "handleBeamWeapon", at = @At(value = "INVOKE",
            target = "Ltop/ribs/scguns/common/BeamHandlerCommon$BeamMiningManager;getBeamHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/entity/Entity;D)Lnet/minecraft/world/phys/HitResult;"))
    private static HitResult scorched_skills$stopAtBarriers(Level level, Vec3 from, Vec3 to, Entity shooter, double reach, Operation<HitResult> original) {
        Barriers.Crossing wall = Barriers.between(level, from, to);
        if (wall == null) return original.call(level, from, to, shooter, reach);
        HitResult before = original.call(level, from, wall.at(), shooter, from.distanceTo(wall.at()));
        return before.getType() == HitResult.Type.MISS ? new Barriers.BeamStop(wall) : before;
    }

    /** Beams have no hit event. This is where they deal their damage, as often as the gun does. */
    @Inject(method = "handleBeamEffects", at = @At("HEAD"))
    private static void scorched_skills$beamHitsBlocks(ServerPlayer player, HitResult result, Gun gun, double multiplier, CallbackInfo ci) {
        ScorchedGunsCompat.beamHit(player, result, gun, multiplier);
    }

    /** The roll for a casing to collect, which never succeeds for a free round or one from Arcana. */
    @ModifyExpressionValue(method = "handleShoot", at = @At(value = "INVOKE", target = "Ljava/lang/Math;random()D"))
    private static double scorched_skills$noCasing(double roll, @Local(argsOnly = true) ServerPlayer player) {
        return ArcanaRounds.isArcanaShot() || FreeRounds.covers(player, player.getMainHandItem()) ? 1.0 : roll;
    }

    /** Arcana Feed: rounds from Arcana turn back into Arcana, not into ammo items. */
    @Inject(method = "handleUnload", at = @At("HEAD"))
    private static void scorched_skills$unloadArcana(ServerPlayer player, CallbackInfo ci) {
        ItemStack stack = player.getMainHandItem();
        if (ScorchedGunsCompat.canUnload(stack)) ArcanaRounds.takeOut(player, stack, Integer.MAX_VALUE);
    }

    /** The same for rounds that no longer fit, such as after taking off a larger magazine. */
    @Inject(method = "handleExtraAmmo", at = @At("HEAD"))
    private static void scorched_skills$extraArcana(ServerPlayer player, CallbackInfo ci) {
        ItemStack stack = player.getMainHandItem();
        if (ScorchedGunsCompat.arcanaRounds(stack) <= 0 && !ArcanaRounds.isManaGun(stack)) return;
        ArcanaRounds.takeOut(player, stack, ScorchedGunsCompat.loadedAmmo(stack) - ScorchedGunsCompat.magazineSize(stack));
    }
}
