package net.scorchedskills.core;

import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.scorchedskills.SkillsConfig;

/**
 * What an upgrade item does inside a Soul Core. To add one: a constant here, an item in SoulCoreContent, and
 * whatever reads SoulCoreBlockEntity.count(upgrade).
 */
public enum CoreUpgrade implements StringRepresentable {
    /** More Source from each gem and bucket. Fits the efficiency slot. */
    EFFICIENCY("efficiency", 1),
    /** Arcana Combusters this core powers superheat, for more Arcana. Takes the efficiency slot. */
    SUPERHEAT("superheat", 1),
    /** Lets a player's Soul Link bind to the core. */
    LINK("link", 1),
    CAPACITY("capacity", SoulCoreBlockEntity.UPGRADE_SLOTS),
    /** More slots for source gems. */
    INVENTORY("inventory", SoulCoreBlockEntity.UPGRADE_SLOTS),
    REPAIR("repair", SoulCoreBlockEntity.UPGRADE_SLOTS),
    ARMOR("armor", SoulCoreBlockEntity.UPGRADE_SLOTS);

    private final String id;
    /** How many of this upgrade one core takes. */
    private final int limit;

    CoreUpgrade(String id, int limit) {
        this.id = id;
        this.limit = limit;
    }

    public int limit() {
        return limit;
    }

    public boolean fits(int slot) {
        return this == EFFICIENCY || this == SUPERHEAT ? slot == SoulCoreBlockEntity.EFFICIENCY : slot >= SoulCoreBlockEntity.FIRST_UPGRADE && slot < SoulCoreBlockEntity.EXTRA_FUEL;
    }

    /** The tooltip line. Its numbers are server settings, unknown until a world is open. */
    public Component description() {
        String key = "item.scorched_skills." + id + "_upgrade.desc";
        return switch (this) {
            case EFFICIENCY -> Component.translatable(key, Math.round(SkillsConfig.CORE_EFFICIENCY.get() * 100));
            case SUPERHEAT -> Component.translatable(key, number(SkillsConfig.SUPERHEAT_SOURCE.get()), number(SkillsConfig.COMBUSTER_SOURCE.get()));
            case LINK -> Component.translatable(key);
            case CAPACITY -> Component.translatable(key, SoulCoreBlockEntity.TANK_BUCKETS);
            case INVENTORY -> Component.translatable(key, SoulCoreBlockEntity.GEM_SLOTS_PER_UPGRADE);
            case REPAIR -> Component.translatable(key, number(SkillsConfig.CORE_REPAIR.get()), number(SkillsConfig.CORE_REPAIR_COST.get()));
            case ARMOR -> Component.translatable(key, number(SkillsConfig.CORE_ARMOR_HEALTH.get()), number(SkillsConfig.CORE_ARMOR.get()));
        };
    }

    private static String number(double v) {
        return v == Math.rint(v) ? Long.toString((long) v) : Double.toString(v);
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
