package net.scorchedskills.armor;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.element.HolyDamage;

/** What set pieces do with their wearer's hits. Called along with the talents, so that both bonuses add up instead of multiplying. */
public final class SetHits {
    private SetHits() {}

    /** Extra damage of a hit: 0.1 = 10%. */
    public static double damageBonus(Player attacker, LivingEntity target, DamageSource source) {
        return HolyDamage.isHit(source, attacker) ? Stoker.damageBonus(attacker, target) : 0;
    }

    public static void onHit(Player attacker, LivingEntity target, DamageSource source, float damage) {
        if (damage <= 0 || !isShot(source, attacker) || HolyDamage.isAlly(attacker, target)) return;
        long shot = firedAt(source, attacker);
        Stoker.onShotHit(attacker, target, shot);
        Stormrider.onShotHit(attacker, target, shot, damage);
    }

    private static boolean isShot(DamageSource source, Player attacker) {
        return !ScorchedGunsCompat.isGunMelee(source, attacker) && HolyDamage.isHit(source, attacker) && !ScorchedGunsCompat.weaponFor(source, attacker).isEmpty();
    }

    /** The same for all pellets of a shot, which leave the gun in the same tick. */
    private static long firedAt(DamageSource source, Player attacker) {
        long now = attacker.level().getGameTime();
        return source.getDirectEntity() == null || source.getDirectEntity() == attacker ? now : now - source.getDirectEntity().tickCount;
    }
}
