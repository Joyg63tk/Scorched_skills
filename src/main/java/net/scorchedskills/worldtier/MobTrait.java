package net.scorchedskills.worldtier;

import com.mojang.serialization.Codec;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.element.LaceratedEffect;
import net.scorchedskills.element.StatusEffects;
import org.jetbrains.annotations.Nullable;
import top.ribs.scguns.Config;
import top.ribs.scguns.common.BoundingBoxManager;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** What makes some mobs of the higher world tiers harder to kill (see MobTraits), and the status that stops it if there is one. */
public enum MobTrait implements StringRepresentable {
    PLATED("plated", 0xE3E8F2, () -> StatusEffects.MELTDOWN),
    SWIFT("swift", 0x8FE3FF, () -> MobEffects.MOVEMENT_SLOWDOWN),
    REGENERATING("regenerating", 0x8EE07A, () -> StatusEffects.LACERATED),
    SHROUDED("shrouded", 0xC9B8FF, () -> MobEffects.GLOWING),
    /** Lightning strikes break its shield, so there is no effect to look for. */
    SHIELDED("shielded", 0xFFD75E, () -> null),
    BLINKING("blinking", 0xD57BFF, () -> StatusEffects.CONCUSSED),
    // No status stops these. Players beat them by where they stand, where they aim and whom they shoot first.
    WARDED("warded", 0x6FA8FF, () -> null),
    THICK_SKINNED("thick_skinned", 0xD0A37C, () -> null),
    VOLATILE("volatile", 0xFF9540, () -> null),
    COMMANDING("commanding", 0xFFF0A0, () -> null),
    ENRAGED("enraged", 0xFF6B5E, () -> null),
    LEECHING("leeching", 0xE8638F, () -> null);

    public static final Codec<MobTrait> CODEC = StringRepresentable.fromEnum(MobTrait::values);

    private final String id;
    private final int color;
    private final Supplier<Holder<MobEffect>> counter;
    private final TagKey<EntityType<?>> without;

    MobTrait(String id, int color, Supplier<Holder<MobEffect>> counter) {
        this.id = id;
        this.color = color;
        this.counter = counter;
        this.without = TagKey.create(Registries.ENTITY_TYPE, ScorchedSkills.id("without_trait/" + id));
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public Component displayName() {
        return Component.translatable("trait.scorched_skills." + id).withColor(color);
    }

    /** What the trait does and what stops it. */
    public Component description() {
        return Component.translatable("trait.scorched_skills." + id + ".desc");
    }

    /** Null if an effect does not stop this trait. */
    @Nullable
    public Holder<MobEffect> counter() {
        return counter.get();
    }

    public boolean isCountered(Mob mob) {
        Holder<MobEffect> effect = counter();
        return effect != null && mob.hasEffect(effect);
    }

    /** No mob gets a trait that players could not stop, such as healing on a skeleton, which cannot bleed. */
    public boolean fits(Mob mob) {
        if (mob.getType().is(without) || this == REGENERATING && mob.getType().is(LaceratedEffect.CANNOT_BLEED)) return false;
        // Apotheosis lets new Invaders glow for minutes.
        if (this == SHROUDED && mob.hasEffect(MobEffects.GLOWING)) return false;
        if (this == THICK_SKINNED && (!Config.COMMON.gameplay.enableHeadShots.get() || BoundingBoxManager.getHeadshotBoxes(mob.getType()) == null)) return false;
        Holder<MobEffect> effect = counter();
        return effect == null || mob.canBeAffected(new MobEffectInstance(effect, 20));
    }

    public int bit() {
        return 1 << ordinal();
    }

    public static List<MobTrait> ofBits(int bits) {
        return Stream.of(values()).filter(t -> (bits & t.bit()) != 0).toList();
    }
}
