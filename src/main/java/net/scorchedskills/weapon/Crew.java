package net.scorchedskills.weapon;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.scorchedskills.core.Vehicles;
import net.scorchedskills.element.HolyDamage;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/** Whose side a mounted weapon is on: the vehicle it is part of, whoever placed it, and the gunner who aims it, if there is one. */
public record Crew(@Nullable UUID vehicle, @Nullable UUID owner, @Nullable Player gunner) {
    /** Who decides which side others are on. */
    @Nullable
    private Player leader(Level level) {
        return gunner != null || owner == null ? gunner : level.getPlayerByUUID(owner);
    }

    /** Whether its shots leave this one alone. */
    public boolean spares(Level level, Entity other) {
        if (other == gunner || other.getUUID().equals(owner)) return true;
        // Everyone in a seat of the same vehicle. Boarders stand.
        if (vehicle != null && other.getVehicle() != null && vehicle.equals(Vehicles.at(level, other.getVehicle().blockPosition()))) return true;
        Player leader = leader(level);
        if (leader == null) return false;
        if (other instanceof Player player) return leader.isAlliedTo(player) || !leader.canHarmPlayer(player);
        return other instanceof LivingEntity living && HolyDamage.isAlly(leader, living);
    }
}
