package net.scorchedskills.dualwield;

import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.gun.HammerFan;
import net.scorchedskills.keyword.Keywords;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.EffectType;
import net.scorchedskills.skill.SkillTrees;
import software.bernie.geckolib.GeckoLibConstants;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.cache.AnimatableIdCache;
import top.ribs.scguns.common.ShootTracker;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Dual wielding. Scorched Guns only ever fires the main hand, so an off-hand shot swaps the two guns for the
 * length of that one call and swaps them back before anything else can see it. The client picks the hand and
 * tells the server just before each shot.
 */
public final class DualWield {
    /** Players whose next shot comes from the off hand. */
    private static final Set<Player> OFF_HAND_NEXT = java.util.Collections.newSetFromMap(new WeakHashMap<>());
    /** Scorched Guns tracks cooldowns per item type, so two of the same gun need a second tracker. */
    private static final Map<Player, ShootTracker> OFF_HAND_TRACKERS = new WeakHashMap<>();
    /** Only touched on the server thread. */
    private static boolean firingOffHand;

    private DualWield() {}

    /** Whether this player has a dual wield talent that covers the guns in both of their hands. */
    public static boolean canDualWield(Player player, PlayerSkills skills, SkillTrees trees) {
        ItemStack main = player.getMainHandItem(), off = player.getOffhandItem();
        if (!ScorchedGunsCompat.canPairInHands(main) || !ScorchedGunsCompat.canPairInHands(off)) return false;
        List<PlayerSkills.ActiveEffect> effects = skills.activeEffects(trees);
        return covers(player, main, effects) && covers(player, off, effects);
    }

    private static boolean covers(Player player, ItemStack gun, List<PlayerSkills.ActiveEffect> effects) {
        if (effects.stream().noneMatch(a -> a.effect().type() == EffectType.DUAL_WIELD)) return false;
        Set<String> keywords = Keywords.forHeld(player, gun, effects);
        return effects.stream().anyMatch(a -> a.effect().type() == EffectType.DUAL_WIELD && a.effect().condition().test(keywords));
    }

    public static void selectHand(ServerPlayer player, boolean offHand) {
        if (offHand) OFF_HAND_NEXT.add(player);
        else OFF_HAND_NEXT.remove(player);
    }

    /** Runs a server-side shot from the hand the client chose, or the main hand if the player may not dual wield.
     * The off hand can't fire while it reloads, and firing the main hand stops that reload. */
    public static void fireOnServer(ServerPlayer player, Runnable shot) {
        if (!OFF_HAND_NEXT.remove(player) || !canDualWield(player, PlayerSkills.get(player), SkillTrees.SERVER)) {
            OffHandReload.stop(player);
            shot.run();
            return;
        }
        if (OffHandReload.isReloading(player)) return;
        firingOffHand = true;
        try {
            withHandsSwapped(player, shot);
        } finally {
            firingOffHand = false;
        }
    }

    /** The cooldown tracker for the shot being fired. */
    public static ShootTracker trackerFor(Player player, ShootTracker mainHand) {
        if (HammerFan.isFiring()) return new ShootTracker();
        return firingOffHand ? OFF_HAND_TRACKERS.computeIfAbsent(player, p -> new ShootTracker()) : mainHand;
    }

    /**
     * GeckoLib animates every stack without an id as one item, so two of the same gun would move together.
     * Gives the off-hand gun of a pair an id of its own.
     */
    public static void separateAnimations(ServerPlayer player) {
        ItemStack main = player.getMainHandItem(), off = player.getOffhandItem();
        if (main.getItem() != off.getItem() || GeoItem.getId(main) != GeoItem.getId(off)
                || !canDualWield(player, PlayerSkills.get(player), SkillTrees.SERVER)) return;
        off.set(GeckoLibConstants.STACK_ANIMATABLE_ID_COMPONENT.get(), AnimatableIdCache.getFreeId(player.serverLevel()));
    }

    /** Writes the slots directly, so no equip sounds, events or syncs come from the swap. */
    public static void withHandsSwapped(Player player, Runnable action) {
        Inventory inventory = player.getInventory();
        int slot = inventory.selected;
        swap(inventory, slot);
        try {
            action.run();
        } finally {
            swap(inventory, slot);
        }
    }

    private static void swap(Inventory inventory, int slot) {
        NonNullList<ItemStack> off = inventory.offhand;
        off.set(0, inventory.items.set(slot, off.get(0)));
    }
}
