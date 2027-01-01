package net.scorchedskills.gun;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.gem.GemEffect;

import java.util.function.ToDoubleFunction;

/** What is special about the shot being fired. Only touched on the server thread. */
public final class Shots {
    private static final String LAST_ROUND_TAG = "scorched_skills:last_round";

    /** Set by the Apotheosis integration: a gun's chance to use up no round. */
    private static ToDoubleFunction<ItemStack> freeChance = gun -> 0;
    private static boolean lastRound, free;

    private Shots() {}

    public static void freeChance(ToDoubleFunction<ItemStack> chanceOf) {
        freeChance = chanceOf;
    }

    public static void fire(Player player, ItemStack gun, Runnable shot) {
        lastRound = ScorchedGunsCompat.loadedAmmo(gun) == 1 || GemEffect.GLASS_CHAMBER.on(gun) > 0;
        // Rolled once, because Scorched Guns asks several times per shot.
        double chance = freeChance.applyAsDouble(gun);
        free = chance > 0 && player.getRandom().nextDouble() < chance;
        try {
            shot.run();
        } finally {
            lastRound = free = false;
        }
    }

    static boolean isFree() {
        return free;
    }

    /** Bullets remember what they were, since they hit later. */
    public static void stamp(Entity bullet) {
        if (lastRound) bullet.getPersistentData().putBoolean(LAST_ROUND_TAG, true);
    }

    /** Whether this hit came from the last round in the magazine, or one that counts as it. Beams hit while they are fired. */
    public static boolean wasLastRound(DamageSource source) {
        Entity bullet = source.getDirectEntity();
        return bullet == null || bullet == source.getEntity() ? lastRound : bullet.getPersistentData().getBoolean(LAST_ROUND_TAG);
    }
}
