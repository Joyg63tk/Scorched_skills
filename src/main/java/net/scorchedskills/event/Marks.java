package net.scorchedskills.event;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.arcana.ArcanaEvents;
import net.scorchedskills.arcana.PlayerArcana;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.skill.SkillEffect;
import org.jetbrains.annotations.Nullable;

/** Enemies a player marked with a mark talent. They glow, take more damage from everyone, and pay the player Arcana when they die. */
public final class Marks {
    /** Entity persistent-data tag. A new mark replaces the old one. */
    private static final String TAG = "scorched_skills:mark";

    private Marks() {}

    /** The enemy the player looks at, with nothing solid in between, or null. */
    @Nullable
    public static LivingEntity lookedAt(Player player, double range) {
        Vec3 from = player.getEyePosition(), to = from.add(player.getLookAngle().scale(range));
        HitResult wall = player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) to = wall.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player.level(), player, from, to,
                new AABB(from, to).inflate(1), e -> canMark(player, e), 0.3f);
        return hit == null ? null : (LivingEntity) hit.getEntity();
    }

    private static boolean canMark(Player player, Entity e) {
        if (!e.isAlive() || e.isSpectator() || player.isAlliedTo(e)) return false;
        return e instanceof Mob || e instanceof Player other && other != player && player.canHarmPlayer(other);
    }

    static void mark(Player player, SkillEffect e, int rank) {
        LivingEntity target = lookedAt(player, e.radius());
        if (target == null) return;
        CompoundTag tag = new CompoundTag();
        tag.putUUID("by", player.getUUID());
        tag.putLong("until", player.level().getGameTime() + e.duration());
        tag.putDouble("bonus", e.value() * rank);
        tag.putDouble("arcana", e.arcana() * rank);
        target.getPersistentData().put(TAG, tag);
        if (target.addEffect(new MobEffectInstance(MobEffects.GLOWING, e.duration()), player)) {
            Triggers.markAppliedBy(target, MobEffects.GLOWING.getRegisteredName(), player);
        }
        if (player.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.5), target.getZ(), 20, 0.4, 0.6, 0.4, 0.1);
            level.playSound(null, target.getX(), target.getY(), target.getZ(), SoundEvents.ARROW_HIT_PLAYER, SoundSource.PLAYERS, 1f, 0.7f);
        }
    }

    @Nullable
    private static CompoundTag live(LivingEntity target) {
        if (!target.getPersistentData().contains(TAG)) return null;
        CompoundTag tag = target.getPersistentData().getCompound(TAG);
        return tag.getLong("until") < target.level().getGameTime() ? null : tag;
    }

    /** How much more damage it takes: 0.2 is 20%. */
    static double bonus(LivingEntity target) {
        CompoundTag tag = live(target);
        return tag == null ? 0 : tag.getDouble("bonus");
    }

    /** Pays whoever marked it, whatever killed it. Returns the Arcana they got. */
    public static float payBounty(LivingEntity dead) {
        CompoundTag tag = live(dead);
        if (tag == null) return 0;
        dead.getPersistentData().remove(TAG);
        Player owner = Triggers.applier(dead.level(), tag.getUUID("by"));
        if (!(owner instanceof ServerPlayer player) || !player.isAlive()) return 0;
        float paid = PlayerArcana.get(player).add(player, (float) tag.getDouble("arcana"));
        if (paid <= 0) return 0;
        ModNetwork.syncArcana(player);
        if (dead.level() == player.level()) {
            ArcanaEvents.trail(player.serverLevel(), dead.getBoundingBox().getCenter(), player.getBoundingBox().getCenter());
        }
        return paid;
    }
}
