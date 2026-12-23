package net.scorchedskills.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.dualwield.DualWield;
import net.scorchedskills.network.Payloads;
import net.scorchedskills.skill.SkillTrees;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.event.GunFireEvent;
import top.ribs.scguns.init.ModSyncedDataKeys;
import top.ribs.scguns.item.GunItem;

import java.util.function.Consumer;

/** The local player's side of dual wielding: a trigger and cooldown for each hand, and what is drawn.
 * Left click fires the gun on the left and right click the gun on the right, so there is no button left to aim with. */
@EventBusSubscriber(modid = ScorchedSkills.MODID, value = Dist.CLIENT)
public final class DualWieldClient {
    private static final int MAIN = 0, OFF = 1;

    private static boolean active;
    private static int firing = -1;
    private static int ticks;
    private static final int[] lastShot = {-100, -100};
    /** Clicks seen since the last tick, so one shorter than a tick still fires. */
    private static boolean leftClicked;
    /** What the held right click is for. Decided once per press, so sweeping past a chest keeps firing. */
    private static RightClick rightClick = RightClick.NONE;

    private enum RightClick { NONE, FIRE, INTERACT }

    private static final int[] start = {-100, -100};
    private static final int[] end = {-100, -100};
    private static boolean offHandReloading;
    /** Rounds carried for the off-hand gun, counted once a tick for the ammo counter. */
    private static int offHandReserve;
    /** How far the off-hand gun is lowered while either one reloads, 0 to 1. */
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
        active = p != null && DualWield.canDualWield(p, ClientSkillData.skills(), SkillTrees.CLIENT);
        if (!active || !p.isAlive()) {
            offHandReloading = false;
            leftClicked = false;
            rightClick = RightClick.NONE;
        }
        if (active) {
            ItemStack off = p.getOffhandItem();
            offHandReserve = Gun.getReserveAmmoCount(p, off, ((GunItem) off.getItem()).getModifiedGun(off));
        }
        prevLowered = lowered;
        boolean reloading = offHandReloading || p != null && ModSyncedDataKeys.RELOADING.getValue(p);
        lowered = Mth.clamp(lowered + (reloading ? 0.25f : -0.25f), 0f, 1f);
    }

    /** Before Scorched Guns' own handler: right click shoots instead of using the block or item. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (!active) return;
        if (event.isAttack()) {
            leftClicked = true;
        } else if (event.isUseItem()) {
            if (rightClick == RightClick.NONE) rightClick = decideRightClick();
            if (rightClick == RightClick.FIRE) {
                event.setSwingHand(false);
                event.setCanceled(true);
            }
        }
    }

    /** Doors, chests, traders and the like still open. Sneaking always shoots. */
    private static RightClick decideRightClick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.player.isShiftKeyDown()) return RightClick.FIRE;
        boolean usable = false;
        if (mc.hitResult instanceof EntityHitResult hit) {
            usable = hit.getEntity() instanceof Merchant || hit.getEntity() instanceof ItemFrame;
        } else if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            BlockState state = mc.level.getBlockState(hit.getBlockPos());
            usable = state.getMenuProvider(mc.level, hit.getBlockPos()) != null || state.getBlock() instanceof LeverBlock
                    || state.is(BlockTags.DOORS) || state.is(BlockTags.TRAPDOORS) || state.is(BlockTags.FENCE_GATES)
                    || state.is(BlockTags.BUTTONS) || state.is(BlockTags.BEDS);
        }
        return usable ? RightClick.INTERACT : RightClick.FIRE;
    }

    /** Whether either trigger is pulled. */
    public static boolean isTriggerDown() {
        Options options = Minecraft.getInstance().options;
        return options.keyAttack.isDown() || (options.keyUse.isDown() && rightClick != RightClick.INTERACT);
    }

    /** Runs in place of Scorched Guns' trigger handling. "shoot" fires the gun in the main hand slot. */
    public static void pullTriggers(Player player, Consumer<ItemStack> shoot) {
        Options options = Minecraft.getInstance().options;
        if (options.keyUse.isDown() && rightClick == RightClick.NONE) rightClick = decideRightClick();
        boolean left = leftClicked || options.keyAttack.isDown();
        boolean right = rightClick == RightClick.FIRE;
        leftClicked = false;

        // The main hand is on the left for players who set it that way.
        int leftHand = player.getMainArm() == HumanoidArm.LEFT ? MAIN : OFF;
        if (left) pull(player, leftHand, options.keyAttack, shoot);
        if (right) pull(player, 1 - leftHand, options.keyUse, shoot);
        if (!options.keyUse.isDown()) rightClick = RightClick.NONE;
    }

    private static void pull(Player player, int hand, KeyMapping trigger, Consumer<ItemStack> shoot) {
        ItemStack gun = hand == MAIN ? player.getMainHandItem() : player.getOffhandItem();
        // One shot per click, the way Scorched Guns does it.
        if (!ScorchedGunsCompat.isAutomatic(gun)) trigger.setDown(false);

        if (hand == OFF) {
            // Lowered out of the way during a reload, and a shot would cancel the reload.
            if (offHandReloading || ModSyncedDataKeys.RELOADING.getValue(player)) return;
            // Scorched Guns can only reload the main hand, so do not let it react to an empty off hand.
            if (!ScorchedGunsCompat.hasShot(player, gun)) {
                if (ticks >= end[OFF]) {
                    player.playSound(SoundEvents.LEVER_CLICK, 0.3f, 0.8f);
                    start[OFF] = end[OFF] = ticks + 10;
                }
                return;
            }
        }
        firing = hand;
        try {
            if (hand == MAIN) shoot.accept(gun);
            else DualWield.withHandsSwapped(player, () -> shoot.accept(gun));
        } finally {
            firing = -1;
        }
    }

    /** Asks for an off-hand reload if the main gun is full or has no ammo left to load. False leaves it to Scorched Guns. */
    public static boolean reloadOffHand() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (!active || p == null || ModSyncedDataKeys.RELOADING.getValue(p)) return false;
        if (ScorchedGunsCompat.canReload(p, p.getMainHandItem())) return false;
        if (!offHandReloading) PacketDistributor.sendToServer(new Payloads.ReloadOffHand());
        return true;
    }

    public static boolean isOffHandReloading() {
        return offHandReloading;
    }

    public static int offHandReserve() {
        return offHandReserve;
    }

    public static void setOffHandReloading(boolean value) {
        offHandReloading = value;
    }

    /** Posted once the shot is certain, just before Scorched Guns sends it. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void beforeShot(GunFireEvent.Pre event) {
        if (event.isClient() && firing >= 0) PacketDistributor.sendToServer(new Payloads.SelectHand(firing == OFF));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void afterShot(GunFireEvent.Post event) {
        if (!event.isClient() || firing < 0) return;
        lastShot[firing] = ticks;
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

    /** The muzzle flash is tracked per player, so a gun shows it only just after its own shot. */
    public static boolean hidesFlash() {
        return active && ticks - lastShot[drawingOffHand ? OFF : MAIN] > 2;
    }

    /** The left hand holds the other gun, so it only supports the main one during a reload. */
    public static boolean hidesSupportArm() {
        LocalPlayer p = Minecraft.getInstance().player;
        return active && p != null && (drawingOffHand || !ModSyncedDataKeys.RELOADING.getValue(p));
    }
}
