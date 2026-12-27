package net.scorchedskills.dualwield;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.scorchedskills.gun.ArcanaRounds;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.mixin.AnimatedGunItemAccessor;
import net.scorchedskills.network.Payloads;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.SkillTrees;
import top.ribs.scguns.attributes.SCAttributes;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.common.ReloadTracker;
import top.ribs.scguns.common.ReloadType;
import top.ribs.scguns.init.ModSyncedDataKeys;
import top.ribs.scguns.item.GunItem;
import top.ribs.scguns.util.GunEnchantmentHelper;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Reloads the off-hand gun of a pair. Scorched Guns ties its reload to the main hand and the main gun's
 * animation, so this one runs on a server timer while the client keeps the gun lowered out of view. The ammo
 * itself is still counted, taken and loaded by Scorched Guns.
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class OffHandReload {
    /** Ticks the usual reload animations take: a magazine, and for guns loaded round by round the start and each round. */
    private static final int MAGAZINE = 46, FIRST_ROUND = 25, NEXT_ROUND = 15;

    private static final Map<Player, OffHandReload> RELOADS = new WeakHashMap<>();

    private final ItemStack gun;
    private int ticksLeft;

    private OffHandReload(ItemStack gun, int ticksLeft) {
        this.gun = gun;
        this.ticksLeft = ticksLeft;
    }

    public static boolean isReloading(Player player) {
        return RELOADS.containsKey(player);
    }

    public static void start(ServerPlayer player) {
        if (isReloading(player) || player.isSpectator() || !canContinue(player)) return;
        ItemStack gun = player.getOffhandItem();
        if (!needsAmmo(player)) {
            // Neither gun of the pair can reload. Say so if Arcana would have done it.
            ItemStack main = player.getMainHandItem();
            if (ArcanaRounds.lacksArcana(player, main)) ArcanaRounds.tellLacking(player, main, false);
            else if (ArcanaRounds.lacksArcana(player, gun)) ArcanaRounds.tellLacking(player, gun, false);
            return;
        }
        RELOADS.put(player, new OffHandReload(gun, duration(player, gun, isManual(gun) ? FIRST_ROUND : MAGAZINE)));
        ArcanaRounds.feeds(player, gun); // Settles now whether Arcana or ammo pays, and tells the player.
        if (gun.getItem() instanceof AnimatedGunItemAccessor sounds) play(player, sounds.scorched_skills$magOut());
        PacketDistributor.sendToPlayer(player, new Payloads.OffHandReloading(true));
    }

    public static void stop(ServerPlayer player) {
        if (RELOADS.remove(player) != null) PacketDistributor.sendToPlayer(player, new Payloads.OffHandReloading(false));
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) tick(player);
    }

    public static void tick(ServerPlayer player) {
        OffHandReload reload = RELOADS.get(player);
        if (reload == null) return;
        ItemStack gun = player.getOffhandItem();
        if (gun != reload.gun || !canContinue(player)) {
            stop(player);
            return;
        }
        if (--reload.ticksLeft > 0) return;

        ReloadType type = modified(gun).getReloads().getReloadType();
        DualWield.withHandsSwapped(player, () -> {
            ReloadTracker tracker = new ReloadTracker(player);
            if (type == ReloadType.MANUAL) tracker.increaseAmmo(player);
            else if (type == ReloadType.SINGLE_ITEM) tracker.reloadItem(player);
            else tracker.increaseMagAmmo(player);
        });
        if (gun.getItem() instanceof AnimatedGunItemAccessor sounds) play(player, sounds.scorched_skills$magIn());
        if (type == ReloadType.MANUAL && needsAmmo(player)) reload.ticksLeft = duration(player, gun, NEXT_ROUND);
        else stop(player);
    }

    private static boolean canContinue(ServerPlayer player) {
        return player.isAlive() && !ModSyncedDataKeys.RELOADING.getValue(player)
                && DualWield.canDualWield(player, PlayerSkills.get(player), SkillTrees.SERVER);
    }

    /** Whether the off-hand gun has room and the player carries something to load it with. */
    private static boolean needsAmmo(ServerPlayer player) {
        boolean[] needs = {false};
        DualWield.withHandsSwapped(player, () -> {
            ReloadTracker tracker = new ReloadTracker(player);
            needs[0] = !tracker.isWeaponFull(player) && !tracker.hasNoAmmo(player);
        });
        return needs[0];
    }

    /** Scaled by enchantments, attachments and the reload speed attribute the way Scorched Guns scales its animation. */
    private static int duration(ServerPlayer player, ItemStack gun, int base) {
        double scale = (double) GunEnchantmentHelper.getRealReloadSpeed(gun) / Math.max(1, modified(gun).getReloads().getReloadTimer());
        return Math.max(1, (int) Math.ceil(base * scale / player.getAttributeValue(SCAttributes.RELOAD_SPEED)));
    }

    private static Gun modified(ItemStack gun) {
        return ((GunItem) gun.getItem()).getModifiedGun(gun);
    }

    private static boolean isManual(ItemStack gun) {
        return modified(gun).getReloads().getReloadType() == ReloadType.MANUAL;
    }

    private static void play(ServerPlayer player, SoundEvent sound) {
        if (sound != null) player.level().playSound(null, player, sound, SoundSource.PLAYERS, 1f, 1f);
    }
}
