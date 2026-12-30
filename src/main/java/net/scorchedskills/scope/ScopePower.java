package net.scorchedskills.scope;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.arcana.Mana;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.network.ModNetwork;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Takes mana from players who aim through a vision scope, and tells their client whether the scope works. Server side. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class ScopePower {
    /** Mana is taken twice a second, the first time as soon as the player aims. */
    public static final int INTERVAL = 10;

    private static final Map<UUID, Use> USES = new HashMap<>();

    private static final class Use {
        final Vision vision;
        int ticks;
        boolean on;

        Use(Vision vision) {
            this.vision = vision;
        }
    }

    private ScopePower() {}

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) tick(player);
    }

    /** Out of mana, a scope stays off until the player aims anew, or it would flicker as mana comes back. */
    public static void tick(ServerPlayer player) {
        boolean aiming = player.isAlive() && !player.isSpectator() && ScorchedGunsCompat.isAiming(player);
        Vision vision = aiming ? VisionScopeItem.on(player.getMainHandItem()) : null;
        Use use = USES.get(player.getUUID());
        if (use != null && use.vision != vision) {
            USES.remove(player.getUUID());
            if (use.on) ModNetwork.sendScopePower(player, false);
            use = null;
        }
        if (vision == null) return;
        if (use == null) USES.put(player.getUUID(), use = new Use(vision));
        else if (!use.on) return;
        if (use.ticks++ % INTERVAL != 0) return;
        boolean paid = player.isCreative() || Mana.spend(player, (float) (vision.manaPerSecond() * INTERVAL / 20));
        if (paid != use.on) ModNetwork.sendScopePower(player, paid);
        if (!paid) player.displayClientMessage(Component.translatable("message.scorched_skills.scope_no_mana"), true);
        use.on = paid;
    }

    public static boolean isOn(ServerPlayer player) {
        Use use = USES.get(player.getUUID());
        return use != null && use.on;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        USES.remove(event.getEntity().getUUID());
    }
}
