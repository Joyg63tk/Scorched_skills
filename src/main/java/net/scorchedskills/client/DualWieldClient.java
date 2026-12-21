package net.scorchedskills.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.dualwield.DualWield;
import net.scorchedskills.network.Payloads;
import net.scorchedskills.skill.SkillTrees;
import top.ribs.scguns.event.GunFireEvent;
import top.ribs.scguns.init.ModSyncedDataKeys;

/** The local player's side of dual wielding: which hand fires next, each hand's cooldown, and what is drawn. */
@EventBusSubscriber(modid = ScorchedSkills.MODID, value = Dist.CLIENT)
public final class DualWieldClient {
    private static final int MAIN = 0, OFF = 1;

    private static boolean active;
    private static int nextHand = MAIN;
    private static int lastFired = MAIN;
    private static int firing = -1;
    private static int ticks;
    private static int lastShot = -100;
    private static int lastRate;
    private static final int[] start = {-100, -100};
    private static final int[] end = {-100, -100};
    /** How far the off-hand gun is lowered while the main one reloads, 0 to 1. */
    private static float lowered, prevLowered;
    private static boolean drawingOffHand;

    private DualWieldClient() {}

    public static boolean isActive() {
        return active;
    }

    /** Whether this exact stack is one of the local player's pair. */
    public static boolean isPaired(ItemStack stack) {
        LocalPlayer p = Minecraft.getInstance().player;
        return active && p != null && (stack == p.getMainHandItem() || stack == p.getOffhandItem());
    }

    /** Before Scorched Guns' own tick handlers, which read the result. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onTick(ClientTickEvent.Pre event) {
        LocalPlayer p = Minecraft.getInstance().player;
        ticks++;
        boolean was = active;
        active = p != null && DualWield.canDualWield(p, ClientSkillData.skills(), SkillTrees.CLIENT);
        if (active && !was) nextHand = MAIN;
        prevLowered = lowered;
        boolean reloading = p != null && ModSyncedDataKeys.RELOADING.getValue(p);
        lowered = Mth.clamp(lowered + (reloading ? 0.25f : -0.25f), 0f, 1f);
    }

    /** Fires the next hand. If that gun is empty and the other is not, the other one fires instead. */
    public static void fire(Player player, java.util.function.Consumer<ItemStack> shoot) {
        // Held triggers fire on every tick a gun is ready; spread the two guns' shots out evenly.
        if (ScorchedGunsCompat.isAutomatic(player.getMainHandItem()) && ticks - lastShot < (lastRate + 1) / 2) return;

        int hand = nextHand;
        if (!ScorchedGunsCompat.hasShot(player, stack(player, hand)) && ScorchedGunsCompat.hasShot(player, stack(player, 1 - hand))) {
            hand = 1 - hand;
        }
        // With both empty, let the main hand handle the empty click and auto reload.
        if (!ScorchedGunsCompat.hasShot(player, stack(player, hand))) hand = MAIN;
        firing = hand;
        try {
            if (hand == MAIN) shoot.accept(player.getMainHandItem());
            else DualWield.withHandsSwapped(player, () -> shoot.accept(player.getMainHandItem()));
        } finally {
            firing = -1;
        }
    }

    private static ItemStack stack(Player player, int hand) {
        return hand == MAIN ? player.getMainHandItem() : player.getOffhandItem();
    }

    /** Posted once the shot is certain, just before Scorched Guns sends it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void beforeShot(GunFireEvent.Pre event) {
        if (event.isClient() && firing >= 0) PacketDistributor.sendToServer(new Payloads.SelectHand(firing == OFF));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void afterShot(GunFireEvent.Post event) {
        if (!event.isClient() || firing < 0) return;
        lastFired = firing;
        nextHand = 1 - firing;
        lastShot = ticks;
    }

    /** True while a dual wield shot is being fired, when cooldowns are kept per hand rather than per item. */
    public static boolean isFiring() {
        return firing >= 0;
    }

    public static boolean onCooldown() {
        return ticks < end[firing];
    }

    public static void startCooldown(int rate) {
        start[firing] = ticks;
        end[firing] = ticks + rate;
        lastRate = rate;
    }

    /** Cooldown left on the gun being drawn, 1 to 0. Scorched Guns animates recoil from it. */
    public static float drawnCooldown(float partialTick) {
        int hand = drawingOffHand ? OFF : MAIN;
        float length = end[hand] - start[hand];
        return length <= 0 ? 0f : Mth.clamp((end[hand] - (ticks + partialTick)) / length, 0f, 1f);
    }

    public static void setDrawingOffHand(boolean value) {
        drawingOffHand = value;
    }

    public static boolean isDrawingOffHand() {
        return drawingOffHand;
    }

    public static float offHandLowered(float partialTick) {
        return Mth.lerp(partialTick, prevLowered, lowered);
    }

    /** The muzzle flash is tracked per player, so only the gun that fired last may show it. */
    public static boolean hidesFlash() {
        return active && lastFired != (drawingOffHand ? OFF : MAIN);
    }

    /** The left hand holds the other gun, so it only supports the main one during a reload. */
    public static boolean hidesSupportArm() {
        LocalPlayer p = Minecraft.getInstance().player;
        return active && p != null && (drawingOffHand || !ModSyncedDataKeys.RELOADING.getValue(p));
    }
}
