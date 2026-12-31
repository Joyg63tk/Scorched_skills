package net.scorchedskills.armor;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.network.ModNetwork;

import java.util.Map;
import java.util.WeakHashMap;

/** Tells players what their set bonuses have stored up: a Stoker's Pressure and a Stormrider's charges. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class SetCharges {
    private record Charges(int pressure, int thunder) {}

    private static final Charges NONE = new Charges(0, 0);
    private static final Map<ServerPlayer, Charges> SENT = new WeakHashMap<>();
    private static Charges client = NONE;

    private SetCharges() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Charges now = new Charges(Stoker.pressure(player), Stormrider.charges(player));
        if (now.equals(SENT.getOrDefault(player, NONE))) return;
        SENT.put(player, now);
        ModNetwork.sendSetCharges(player, now.pressure(), now.thunder());
    }

    public static void setClient(int pressure, int thunder) {
        client = new Charges(pressure, thunder);
    }

    /** The own player's Pressure, on their client. */
    public static int clientPressure() {
        return client.pressure();
    }

    /** The own player's charges, on their client. */
    public static int clientThunder() {
        return client.thunder();
    }
}
