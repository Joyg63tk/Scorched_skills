package net.scorchedskills.armor;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.network.ModNetwork;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.ToIntFunction;

/** Tells players what their sets have stored up. */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class SetCharges {
    /** Something stored up, in the order in which it is shown. */
    public enum Charge {
        PRESSURE(ArmorSet.DRAGOON, Dragoon.MAX_PRESSURE, Dragoon::pressure),
        THUNDER(ArmorSet.STORMRIDER, Stormrider.MAX_CHARGES, Stormrider::charges),
        COLD_SNAP(ArmorSet.FROST_WITCH, 1, player -> FrostWitch.isSnapLoaded(player) ? 1 : 0),
        GRUDGE(ArmorSet.FROST_WITCH, FrostWitch.MAX_GRUDGE, FrostWitch::grudge),
        PHRASES(ArmorSet.HEXSLINGER, Hexslinger.MAX_PHRASES, Hexslinger::phrases),
        OVERFLOW(ArmorSet.HEXSLINGER, Hexslinger.OVERFLOW_SHOTS, Hexslinger::overflow);

        private final ArmorSet set;
        private final int max;
        private final ToIntFunction<ServerPlayer> amount;

        Charge(ArmorSet set, int max, ToIntFunction<ServerPlayer> amount) {
            this.set = set;
            this.max = max;
            this.amount = amount;
        }

        public ArmorSet set() {
            return set;
        }

        public int max() {
            return max;
        }

        /** Its text, with the amount and the most there can be. */
        public String key() {
            return "hud." + ScorchedSkills.MODID + "." + name().toLowerCase(Locale.ROOT);
        }
    }

    private static final List<Integer> NONE = Arrays.stream(Charge.values()).map(c -> 0).toList();
    private static final Map<ServerPlayer, List<Integer>> SENT = new WeakHashMap<>();
    private static List<Integer> client = NONE;

    private SetCharges() {}

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        List<Integer> now = Arrays.stream(Charge.values()).map(c -> c.amount.applyAsInt(player)).toList();
        if (now.equals(SENT.getOrDefault(player, NONE))) return;
        SENT.put(player, now);
        ModNetwork.sendSetCharges(player, now);
    }

    public static void setClient(List<Integer> amounts) {
        client = amounts.size() == NONE.size() ? List.copyOf(amounts) : NONE;
    }

    /** What the own player has, on their client. */
    public static int client(Charge charge) {
        return client.get(charge.ordinal());
    }
}
