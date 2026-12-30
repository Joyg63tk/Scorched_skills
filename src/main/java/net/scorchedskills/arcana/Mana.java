package net.scorchedskills.arcana;

import com.hollingsworth.arsnouveau.api.util.ManaUtil;
import com.hollingsworth.arsnouveau.common.capability.ManaCap;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * A player's Ars Nouveau mana. Ars refills it, sets its maximum and draws its bar; this mod only spends and
 * restores it. Works on both sides, and changes on the server reach the player's client at once.
 */
public final class Mana {
    private Mana() {}

    public static float amount(Player player) {
        ManaCap mana = CapabilityRegistry.getMana(player);
        return mana == null ? 0f : (float) mana.getCurrentMana();
    }

    /** The maximum without what familiars reserve. */
    public static float max(Player player) {
        ManaCap mana = CapabilityRegistry.getMana(player);
        return mana == null ? 0f : max(player, mana);
    }

    /** Ars only looks at the maximum every few ticks, so the server works it out anew: a talent or gun may just have raised it. */
    private static float max(Player player, ManaCap mana) {
        if (!player.level().isClientSide) {
            ManaUtil.Mana now = ManaUtil.calcMaxMana(player);
            if (mana.getMaxMana() != now.getRealMax()) {
                mana.setMaxMana(now.getRealMax());
                mana.setReserve(now.Reserve());
            }
        }
        return mana.getMaxMana();
    }

    /** Sets the amount, up to the maximum. */
    public static void set(Player player, float value) {
        ManaCap mana = CapabilityRegistry.getMana(player);
        if (mana == null) return;
        max(player, mana);
        mana.setMana(value);
        if (player instanceof ServerPlayer p) mana.syncToClient(p);
    }

    /** Adds mana up to the maximum and returns how much was added. Never lowers it. */
    public static float add(Player player, float value) {
        float now = amount(player);
        float added = Math.max(0f, Math.min(value, max(player) - now));
        if (added > 0) set(player, now + added);
        return added;
    }

    /** Spends mana if there is enough. */
    public static boolean spend(Player player, float cost) {
        float now = amount(player);
        if (now < cost) return false;
        if (cost > 0) set(player, now - cost);
        return true;
    }
}
