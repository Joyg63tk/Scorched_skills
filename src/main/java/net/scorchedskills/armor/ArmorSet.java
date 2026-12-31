package net.scorchedskills.armor;

import net.minecraft.resources.ResourceLocation;
import net.scorchedskills.ScorchedSkills;

import java.util.Locale;

/**
 * An elemental armor set: four armor pieces, a ring and a trinket. The ring and the trinket count like armor, so
 * six different pieces of one set can be worn, with a bonus at 2, 4 and 6.
 */
public enum ArmorSet {
    PALADIN(0xF2C14E, 40, 400),
    DRAGOON(0xFF7F32, 30, 240),
    STORMRIDER(0x82C3FF, 20, 120),
    FROST_WITCH(0x9FD8E8, 35, 300),
    PLAGUE_DOCTOR(0x9CC23C, 35, 360),
    HEXSLINGER(0xB57BEE, 30, 300);

    /** How many different pieces each bonus needs. */
    public static final int[] BONUSES = {2, 4, 6};

    private final int color, powerMana, powerCooldown;

    ArmorSet(int color, int powerMana, int powerCooldown) {
        this.color = color;
        this.powerMana = powerMana;
        this.powerCooldown = powerCooldown;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Of its name in tooltips. */
    public int color() {
        return color;
    }

    public String nameKey() {
        return "armor_set." + ScorchedSkills.MODID + "." + id();
    }

    /** The text of the bonus for this many pieces. */
    public String bonusKey(int pieces) {
        return nameKey() + ".bonus_" + pieces;
    }

    /** What the cooldown of its power is saved under, next to those of the active talents. */
    public String powerKey() {
        return "armor_power/" + id();
    }

    /** Mana that the power of its chestplate costs. */
    public int powerMana() {
        return powerMana;
    }

    /** Ticks until the power can be used again. */
    public int powerCooldown() {
        return powerCooldown;
    }

    public ResourceLocation asset(String path) {
        return ScorchedSkills.id(path.replace("%", id()));
    }
}
