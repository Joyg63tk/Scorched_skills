package net.scorchedskills.element;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.network.Payloads;
import net.scorchedskills.player.ModAttachments;

import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;

/** Tells players how close the creatures around them are to each status, for mods such as Neat and Jade that show it. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class BuildupSync {
    /** Ticks between two updates of one creature. The first hit shows at once. */
    private static final int INTERVAL = 4;

    private static final class Sent {
        byte[] percentages = new byte[Element.values().length];
        long at = Long.MIN_VALUE / 2;
    }

    /** Creatures with any buildup, which can also change without a hit because it drains. */
    private static final Map<LivingEntity, Sent> ACTIVE = new IdentityHashMap<>();

    private BuildupSync() {}

    static void changed(LivingEntity target) {
        ACTIVE.computeIfAbsent(target, t -> new Sent());
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        ACTIVE.entrySet().removeIf(entry -> {
            LivingEntity target = entry.getKey();
            Sent sent = entry.getValue();
            if (target.isRemoved() || target.isDeadOrDying()) return true;
            long now = target.level().getGameTime();
            if (now - sent.at < INTERVAL) return false;
            byte[] percentages = Buildup.get(target).percentages(target);
            if (!Arrays.equals(percentages, sent.percentages)) {
                PacketDistributor.sendToPlayersTrackingEntity(target, new Payloads.SyncBuildup(target.getId(), percentages));
                sent.percentages = percentages;
                sent.at = now;
            }
            return isEmpty(percentages);
        });
    }

    /** Whoever comes near later has missed the updates so far. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (!(event.getTarget() instanceof LivingEntity target) || !(event.getEntity() instanceof ServerPlayer player)
                || !target.hasData(ModAttachments.BUILDUP)) return;
        byte[] percentages = Buildup.get(target).percentages(target);
        if (isEmpty(percentages)) return;
        PacketDistributor.sendToPlayer(player, new Payloads.SyncBuildup(target.getId(), percentages));
        changed(target);
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        ACTIVE.clear();
    }

    private static boolean isEmpty(byte[] percentages) {
        for (byte b : percentages) if (b != 0) return false;
        return true;
    }
}
