package net.scorchedskills.gun;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.enchant.EnchantBonuses;
import net.scorchedskills.enchant.HeldBonus;
import net.scorchedskills.event.PlayerEvents;
import net.scorchedskills.keyword.Keywords;
import net.scorchedskills.mixin.GunGeneralAccessor;
import net.scorchedskills.network.ModNetwork;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.EffectType;
import net.scorchedskills.skill.SkillTrees;
import top.ribs.scguns.common.FireMode;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.item.GunItem;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Full auto from talents. While a player holds a semi-automatic gun that a fire_mode talent covers,
 * GunItemMixin hands Scorched Guns an automatic copy of that gun's stats, so holding the trigger keeps
 * firing. The gun item itself never changes. The switch key flips a player back to semi-auto and
 * forth; that choice lives on the server and resets when they log out.
 */
public final class FireModes {
    /** Players who switched talent full auto off. */
    private static final Set<UUID> PREFER_SEMI = ConcurrentHashMap.newKeySet();
    /** Automatic copies of Scorched Guns' gun stats. Gun keeps identity equality, so this is keyed by object. */
    private static final Map<Gun, Gun> AUTO_COPIES = Collections.synchronizedMap(new WeakHashMap<>());

    private FireModes() {}

    /** Guns full auto can be added to: plain semi-automatic ones. Beams, charge-up and burst guns fire their own way. */
    public static boolean canConvert(ItemStack stack) {
        return stack.getItem() instanceof GunItem item && FireMode.SEMI_AUTO.equals(item.getGun().getGeneral().getFireMode());
    }

    public static boolean prefersSemi(Player player) {
        return PREFER_SEMI.contains(player.getUUID());
    }

    public static void forget(Player player) {
        PREFER_SEMI.remove(player.getUUID());
    }

    /** Called by GunItemMixin for every gun stats lookup. */
    public static Gun apply(ItemStack stack, Gun gun) {
        if (gun == null || !FireMode.SEMI_AUTO.equals(gun.getGeneral().getFireMode())) return gun;
        HeldBonus bonus = EnchantBonuses.bonusFor(stack);
        if (!bonus.fullAuto()) return gun;
        return AUTO_COPIES.computeIfAbsent(gun, g -> {
            Gun copy = g.copy();
            ((GunGeneralAccessor) copy.getGeneral()).scorched_skills$setFireMode(FireMode.AUTOMATIC);
            return copy;
        });
    }

    /** Whether a fire_mode talent covers the gun this player is holding, whichever mode they picked. */
    public static boolean hasTalentFor(Player player) {
        ItemStack stack = player.getMainHandItem();
        if (!canConvert(stack)) return false;
        var effects = PlayerSkills.get(player).activeEffects(SkillTrees.SERVER);
        Set<String> keywords = Keywords.forHeld(player, stack, effects);
        for (PlayerSkills.ActiveEffect a : effects) {
            if (a.effect().type() == EffectType.FIRE_MODE && a.effect().condition().test(keywords)) return true;
        }
        return false;
    }

    /** Server side: the switch key was pressed. */
    public static void toggle(ServerPlayer player) {
        if (!hasTalentFor(player)) {
            player.displayClientMessage(Component.translatable("message.scorched_skills.fire_mode.unavailable"), true);
            return;
        }
        boolean semi = !PREFER_SEMI.remove(player.getUUID());
        if (semi) PREFER_SEMI.add(player.getUUID());
        PlayerEvents.refreshAttributes(player);
        ModNetwork.syncEnchantBonus(player);
        player.displayClientMessage(Component.translatable(semi
                ? "message.scorched_skills.fire_mode.semi" : "message.scorched_skills.fire_mode.auto"), true);
    }
}
