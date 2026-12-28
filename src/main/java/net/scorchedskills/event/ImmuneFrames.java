package net.scorchedskills.event;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.neoforged.neoforge.common.Tags;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.compat.ScorchedGunsCompat;
import org.jetbrains.annotations.Nullable;
import top.ribs.scguns.entity.projectile.ProjectileEntity;

import java.util.HashMap;
import java.util.Map;

/**
 * For half a second after a hit, creatures only take what a new hit deals above the last one. That eats the
 * damage of fast guns and of several players on one target, so damage of players' guns and statuses can skip it.
 */
public final class ImmuneFrames {
    private static final TagKey<DamageType> IGNORES = TagKey.create(Registries.DAMAGE_TYPE, ScorchedSkills.id("ignores_immune_frames"));

    /** How long the frames last. Only the first half stops damage. */
    public static final int FRAMES = 20;

    private ImmuneFrames() {}

    /** Creatures' shots keep to the frames: some fire volleys that count on only one bolt to hurt. */
    private static boolean isCreature(@Nullable Entity attacker) {
        return attacker instanceof LivingEntity && !(attacker instanceof Player);
    }

    private static boolean enabled(Entity target) {
        return !target.level().isClientSide && SkillsConfig.GUNS_IGNORE_IMMUNE_FRAMES.get();
    }

    /** Whether this damage is dealt in full, and leaves the immune frames for other damage as they were. */
    public static boolean ignoredBy(DamageSource source, LivingEntity target) {
        // Extra damage on hits counts its own time, in Apothic Attributes' case with the frames themselves.
        if (!enabled(target) || source.is(ScorchedGunsCompat.BONUS_GUN_DAMAGE) || isCreature(source.getEntity())) return false;
        // Creatures, clouds and kegs of Scorched Guns keep to the frames, which limit how often they hurt.
        return source.is(IGNORES) || isShot(source.getDirectEntity()) || isAppliedStatus(source, target);
    }

    /** Bullets, rockets, grenades and bombs of Scorched Guns. */
    private static boolean isShot(@Nullable Entity direct) {
        return direct instanceof ProjectileEntity
                || direct instanceof Projectile && EntityType.getKey(direct.getType()).getNamespace().equals("scguns");
    }

    /** Poison and Wither that a player's hits built up to. */
    private static boolean isAppliedStatus(DamageSource source, LivingEntity target) {
        if (source.getEntity() != null) return false;
        if (source.is(Tags.DamageTypes.IS_POISON)) return applied(target, MobEffects.POISON.getRegisteredName());
        return source.is(DamageTypes.WITHER) && applied(target, MobEffects.WITHER.getRegisteredName());
    }

    private static boolean applied(LivingEntity target, String effect) {
        CompoundTag tag = target.getPersistentData().getCompound(Triggers.APPLIED_TAG);
        return tag.contains(effect);
    }

    private record Hit(long time, float damage) {}

    /** The bullets that one player fired in one tick, such as the pellets of a shell. */
    private record Volley(int shooter, long fired) {}

    /** Of a volley, another shot or a status, on one target. */
    private record Key(Object cause, int target) {}

    /**
     * Hits of the last half second. Scorched Guns counts on the frames to keep a blast from adding to the direct hit that set
     * it off, the splash or arcs of a volley from adding up on bystanders, and a grenade from hurting each tick that it touches
     * something. High levels of Poison and Wither count on them too. So each of these keeps frames of its own.
     */
    private static final Map<Key, Hit> LAST_HITS = new HashMap<>();
    private static long cleaned;

    @Nullable
    private static Key key(DamageSource source, LivingEntity target) {
        if (isShot(source.getDirectEntity())) return key(source.getDirectEntity(), target);
        return isAppliedStatus(source, target) ? new Key(source.typeHolder(), target.getId()) : null;
    }

    private static Key key(Entity shot, Entity target) {
        Object cause = shot instanceof ProjectileEntity bullet
                ? new Volley(bullet.getShooterId(), shot.level().getGameTime() - shot.tickCount) : (Object) shot.getId();
        return new Key(cause, target.getId());
    }

    private static boolean isOver(Hit hit, long now) {
        return now - hit.time() >= FRAMES - 10 || now < hit.time();
    }

    /** What the same volley, shot or status dealt to this target in the last half second, or 0. */
    public static float lastHit(DamageSource source, LivingEntity target) {
        Key key = key(source, target);
        Hit hit = key == null ? null : LAST_HITS.get(key);
        return hit == null || isOver(hit, target.level().getGameTime()) ? 0 : hit.damage();
    }

    /** Remembers a hit. One that only added to the last leaves its time, as the game does. */
    public static void remember(DamageSource source, LivingEntity target, float damage, boolean added) {
        Key key = key(source, target);
        if (key == null) return;
        long now = target.level().getGameTime();
        if (now != cleaned) {
            LAST_HITS.values().removeIf(hit -> isOver(hit, now));
            cleaned = now;
        }
        LAST_HITS.compute(key, (k, last) -> new Hit(added && last != null ? last.time() : now, damage));
    }

    /**
     * Called where Scorched Guns ends a target's frames so that the next hit counts, such as the next pellet or piece of
     * shrapnel. Ends only those of the shot. Returns whether to end the target's as well.
     */
    public static boolean endFor(@Nullable Entity shot, @Nullable Entity shooter, Entity target) {
        if (!enabled(target) || isCreature(shooter)) return true;
        if (shot != null) LAST_HITS.remove(key(shot, target));
        return false;
    }
}
