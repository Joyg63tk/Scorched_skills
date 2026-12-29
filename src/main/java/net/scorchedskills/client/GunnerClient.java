package net.scorchedskills.client;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.weapon.GunnerSeat;

/** At a Fire Control, the attack button is the trigger of the mounted weapons and does nothing else. */
@EventBusSubscriber(modid = ScorchedSkills.MODID, value = Dist.CLIENT)
public final class GunnerClient {
    /** What the server was told last. */
    private static boolean firing;

    private GunnerClient() {}

    private static boolean isSeated(Minecraft mc) {
        return mc.player != null && mc.player.getVehicle() instanceof GunnerSeat;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!isSeated(mc)) {
            firing = false;
            return;
        }
        boolean now = mc.screen == null && mc.options.keyAttack.isDown();
        if (now == firing) return;
        firing = now;
        ModNetwork.sendGunnerFire(now);
    }

    @SubscribeEvent
    public static void onAttack(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack() || !isSeated(Minecraft.getInstance())) return;
        event.setCanceled(true);
        event.setSwingHand(false);
    }
}
