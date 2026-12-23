package net.scorchedskills.gun;

import net.minecraft.world.item.ItemStack;
import net.scorchedskills.enchant.EnchantBonuses;

/**
 * Faster fire from talents. Scorched Guns counts the wait between shots in whole ticks, so a bonus
 * gives a fractional wait (4 ticks at +25% = 3.2). Everywhere that only checks a shot is allowed, the
 * wait is rounded down; that includes the server's anti-spam check, which therefore never refuses a
 * shot the client was allowed to fire. The client's own wait after each shot is rounded so that the
 * leftover carries over, and the average comes out right (3, 3, 3, 3, 4, ...).
 */
public final class FireRates {
    /** Set while the client asks for the gun's rate without the talent bonus. */
    public static final ThreadLocal<Boolean> SKIP = ThreadLocal.withInitial(() -> false);
    private static double carry;

    private FireRates() {}

    /** The exact wait in ticks with a bonus of "bonus" (0.25 = 25% faster). */
    public static double exact(int ticks, double bonus) {
        return ticks / (1.0 + bonus);
    }

    /** Called by GunModifierHelperMixin: the shortest wait the bonus allows. */
    public static int apply(ItemStack stack, int ticks) {
        if (SKIP.get()) return ticks;
        float bonus = EnchantBonuses.bonusFor(stack).fireRate();
        if (bonus <= 0f || ticks <= 1) return ticks;
        return Math.max(1, (int) Math.floor(exact(ticks, bonus) + 1e-6));
    }

    /** Client side, once per shot: the wait before the next shot, carrying the leftover fraction. */
    public static int nextClientWait(ItemStack stack, int ticks) {
        float bonus = EnchantBonuses.bonusFor(stack).fireRate();
        if (bonus <= 0f || ticks <= 1) {
            carry = 0;
            return ticks;
        }
        int[] out = step(carry, exact(ticks, bonus));
        carry = out[1] / 1_000_000.0;
        return out[0];
    }

    /** One step of the carry: {wait, new carry in millionths}. Separate so the game tests can check it. */
    public static int[] step(double carry, double exact) {
        double total = carry + exact;
        int wait = (int) Math.floor(total + 1e-6);
        if (wait < 1) return new int[]{1, 0};
        return new int[]{wait, (int) Math.round((total - wait) * 1_000_000.0)};
    }
}
