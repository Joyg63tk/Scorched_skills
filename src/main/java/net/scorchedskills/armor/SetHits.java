package net.scorchedskills.armor;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.element.HolyDamage;
import net.scorchedskills.event.Triggers;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** What set pieces do with their wearer's hits. Called along with the talents, so that both bonuses add up instead of multiplying. */
public final class SetHits {
    private SetHits() {}

    /** Extra damage of a hit: 0.1 = 10%. */
    public static double damageBonus(Player attacker, LivingEntity target, DamageSource source) {
        if (!HolyDamage.isHit(source, attacker)) return 0;
        double bonus = Dragoon.damageBonus(attacker, target) + PlagueDoctor.damageBonus(attacker, target);
        return isShot(source, attacker) ? bonus + FrostWitch.damageBonus(attacker, target, source, firedAt(source, attacker)) : bonus;
    }

    public static void onHit(Player attacker, LivingEntity target, DamageSource source, float damage) {
        if (damage <= 0 || !isShot(source, attacker) || HolyDamage.isAlly(attacker, target)) return;
        long shot = firedAt(source, attacker);
        Dragoon.onShotHit(attacker, target, shot);
        Stormrider.onShotHit(attacker, target, shot, damage);
        FrostWitch.onShotHit(attacker, target, source, shot);
        Hexslinger.onShotHit(attacker, target, shot, damage);
    }

    /** Hostile mobs and whoever attacked the player, but no allies. */
    static boolean isEnemy(Player player, LivingEntity other) {
        return other != player && (other instanceof Enemy || other.getLastHurtByMob() == player) && !HolyDamage.isAlly(player, other);
    }

    /** The player's enemies near a point, nearest first. */
    static List<LivingEntity> enemies(Player player, Vec3 at, double radius, @Nullable LivingEntity except) {
        return Triggers.enemiesNear(player, at, radius, except).stream().filter(e -> !HolyDamage.isAlly(player, e)).toList();
    }

    private static boolean isShot(DamageSource source, Player attacker) {
        return !ScorchedGunsCompat.isGunMelee(source, attacker) && HolyDamage.isHit(source, attacker) && !ScorchedGunsCompat.weaponFor(source, attacker).isEmpty();
    }

    /** The same for all pellets of a shot, which leave the gun in the same tick. */
    public static long firedAt(DamageSource source, Player attacker) {
        long now = attacker.level().getGameTime();
        return source.getDirectEntity() == null || source.getDirectEntity() == attacker ? now : now - source.getDirectEntity().tickCount;
    }
}
