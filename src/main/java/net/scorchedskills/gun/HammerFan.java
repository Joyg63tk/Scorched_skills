package net.scorchedskills.gun;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.event.Triggers;
import net.scorchedskills.skill.SkillEffect;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Empties the held gun in a moment, each round at an enemy the player can see. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class HammerFan {
    /** Enemies up to 60 degrees off the crosshair count as in view. */
    private static final double IN_VIEW = 0.5;

    private static final class Fan {
        final Item gun;
        final int slot, rounds, ticks;
        final double range;
        int fired, tick;

        Fan(ServerPlayer player, SkillEffect e) {
            gun = player.getMainHandItem().getItem();
            slot = player.getInventory().selected;
            rounds = ScorchedGunsCompat.loadedAmmo(player.getMainHandItem());
            ticks = Math.max(1, e.duration());
            range = e.range();
        }
    }

    private static final Map<UUID, Fan> ACTIVE = new ConcurrentHashMap<>();
    /** Only touched on the server thread. */
    private static boolean firing;

    private HammerFan() {}

    /** Whether the shot being fired comes from here, so the gun's own rate of fire does not hold it back. */
    public static boolean isFiring() {
        return firing;
    }

    public static boolean canStart(Player player, double range) {
        ItemStack held = player.getMainHandItem();
        return ScorchedGunsCompat.isGun(held) && !ScorchedGunsCompat.shootsBeam(held)
                && ScorchedGunsCompat.loadedAmmo(held) > 0 && !targets(player, range).isEmpty();
    }

    public static void start(Player player, SkillEffect e) {
        if (player instanceof ServerPlayer server && canStart(player, e.range())) ACTIVE.put(player.getUUID(), new Fan(server, e));
    }

    /** Enemies the player can see, nearest first. */
    static List<LivingEntity> targets(Player player, double range) {
        Vec3 eyes = player.getEyePosition(), look = player.getLookAngle();
        return Triggers.enemiesNear(player, player.position(), range, null).stream()
                .filter(le -> middle(le).subtract(eyes).normalize().dot(look) >= IN_VIEW && player.hasLineOfSight(le)).toList();
    }

    private static Vec3 middle(LivingEntity e) {
        return e.getBoundingBox().getCenter();
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) tick(player);
    }

    /** Fires this tick's share of the rounds. */
    public static void tick(ServerPlayer player) {
        Fan fan = ACTIVE.get(player.getUUID());
        if (fan == null) return;
        fan.tick++;
        int due = Mth.ceil(fan.rounds * Math.min(1.0, fan.tick / (double) fan.ticks));
        while (fan.fired < due) {
            ItemStack held = player.getMainHandItem();
            List<LivingEntity> targets = targets(player, fan.range);
            if (!player.isAlive() || targets.isEmpty() || held.getItem() != fan.gun || player.getInventory().selected != fan.slot
                    || ScorchedGunsCompat.loadedAmmo(held) <= 0) {
                ACTIVE.remove(player.getUUID());
                return;
            }
            shootAt(player, middle(targets.get(fan.fired++ % targets.size())));
        }
        if (fan.fired >= fan.rounds) ACTIVE.remove(player.getUUID());
    }

    private static void shootAt(ServerPlayer player, Vec3 at) {
        float yaw = player.getYRot(), pitch = player.getXRot();
        Vec3 to = at.subtract(player.getEyePosition());
        firing = true;
        try {
            ScorchedGunsCompat.shoot(player, (float) (Mth.atan2(-to.x, to.z) * Mth.RAD_TO_DEG),
                    (float) (-Mth.atan2(to.y, to.horizontalDistance()) * Mth.RAD_TO_DEG));
        } finally {
            firing = false;
            // Scorched Guns turns the player on the server to aim. Their own view never moved.
            player.setYRot(yaw);
            player.setXRot(pitch);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ACTIVE.remove(event.getEntity().getUUID());
    }
}
