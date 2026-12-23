package net.scorchedskills.skill;

import java.util.Locale;

/**
 * When an action effect (apply_effect, ignite, load_ammo) happens. Passive effects such as damage or
 * attributes have no trigger: they apply whenever their keywords match.
 */
public enum Trigger {
    /** A gun hit lands. Keywords are the hit's. */
    ON_HIT,
    /** A gun hit kills. Keywords are the killing hit's. */
    ON_KILL,
    /** A reload of the held gun finishes. Keywords are the held gun's. */
    ON_RELOAD;

    public static Trigger parse(String s) {
        return Trigger.valueOf(s.trim().toUpperCase(Locale.ROOT));
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
