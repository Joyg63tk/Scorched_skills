package net.scorchedskills.skill;

import com.google.gson.JsonObject;
import net.minecraft.util.GsonHelper;

/**
 * What it takes to use an active talent from a skill slot. Using it fires the talent's on_use effects.
 *
 * @param mana     Ars Nouveau mana spent on each use
 * @param cooldown ticks before it can be used again
 */
public record ActiveSkill(int mana, int cooldown) {
    /** "active": { "mana": 40, "cooldown": 20 }, with the cooldown in seconds. */
    static ActiveSkill parse(JsonObject obj) {
        return new ActiveSkill(
                Math.max(0, GsonHelper.getAsInt(obj, "mana")),
                (int) Math.max(0, Math.round(GsonHelper.getAsDouble(obj, "cooldown", 0) * 20)));
    }
}
