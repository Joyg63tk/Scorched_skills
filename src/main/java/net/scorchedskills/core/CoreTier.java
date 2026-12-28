package net.scorchedskills.core;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import net.scorchedskills.SkillsConfig;

import java.util.Locale;

/** How good a Soul Core is: how much live Arcana it gives at a time and how much it withstands. */
public enum CoreTier implements StringRepresentable {
    MARK_1, MARK_2, MARK_3;

    public static final Codec<CoreTier> CODEC = StringRepresentable.fromEnum(CoreTier::values);

    /** Arcana per second it can give to machines. 0 means there is no limit. */
    public float output() {
        return SkillsConfig.CORE_OUTPUT.get(ordinal()).get().floatValue();
    }

    /** Health without upgrades. */
    public float health() {
        return (switch (this) {
            case MARK_1 -> SkillsConfig.CORE_HEALTH;
            case MARK_2 -> SkillsConfig.CORE_HEALTH_2;
            case MARK_3 -> SkillsConfig.CORE_HEALTH_3;
        }).get().floatValue();
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
