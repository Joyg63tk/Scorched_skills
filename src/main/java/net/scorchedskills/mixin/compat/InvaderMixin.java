package net.scorchedskills.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.shadowsoffire.apotheosis.mobs.types.Invader;
import dev.shadowsoffire.apotheosis.mobs.util.BasicBossData;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import dev.shadowsoffire.placebo.systems.gear.GearSet;
import net.minecraft.world.entity.Mob;
import net.scorchedskills.worldtier.WorldTiers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Invaders trade the sword or bow of their gear set for a gun of their world tier, before Apotheosis adds affixes and enchantments. */
@Pseudo
@Mixin(value = Invader.class, remap = false)
public abstract class InvaderMixin {
    @WrapOperation(method = "initBoss", at = @At(value = "INVOKE",
            target = "Ldev/shadowsoffire/apotheosis/mobs/util/BasicBossData;applyGearSet(Lnet/minecraft/world/entity/Mob;Ldev/shadowsoffire/apotheosis/tiers/GenContext;)Ldev/shadowsoffire/placebo/systems/gear/GearSet;"))
    private GearSet scorchedSkills$giveGun(BasicBossData data, Mob mob, GenContext ctx, Operation<GearSet> original) {
        GearSet set = original.call(data, mob, ctx);
        WorldTiers.armInvader(mob, ctx.tier().ordinal(), ctx.rand());
        return set;
    }
}
