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
import net.neoforged.neoforge.common.Tags;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;

/**
 * For half a second after a hit, creatures only take what a new hit deals above the last one. That eats the
 * damage of fast guns and of several players on one target, so damage of guns and statuses can skip it.
 */
public final class ImmuneFrames {
    private static final TagKey<DamageType> IGNORES = TagKey.create(Registries.DAMAGE_TYPE, ScorchedSkills.id("ignores_immune_frames"));

    private ImmuneFrames() {}

    public static boolean enabled(Entity target) {
        return !target.level().isClientSide && SkillsConfig.GUNS_IGNORE_IMMUNE_FRAMES.get();
    }

    /** Whether this damage is dealt in full, and leaves the immune frames for other damage as they were. */
    public static boolean ignoredBy(DamageSource source, LivingEntity target) {
        if (!enabled(target)) return false;
        if (source.is(IGNORES)) return true;
        // Explosions of rockets, grenades and bombs. Creatures and clouds of Scorched Guns keep to the frames, which limit how often they hurt.
        Entity direct = source.getDirectEntity();
        if (direct != null && !(direct instanceof LivingEntity) && EntityType.getKey(direct.getType()).getNamespace().equals("scguns")) return true;
        // Poison and Wither that a player's hits built up to.
        if (source.getEntity() != null) return false;
        if (source.is(Tags.DamageTypes.IS_POISON)) return applied(target, MobEffects.POISON.getRegisteredName());
        return source.is(DamageTypes.WITHER) && applied(target, MobEffects.WITHER.getRegisteredName());
    }

    private static boolean applied(LivingEntity target, String effect) {
        CompoundTag tag = target.getPersistentData().getCompound(Triggers.APPLIED_TAG);
        return tag.contains(effect);
    }
}
