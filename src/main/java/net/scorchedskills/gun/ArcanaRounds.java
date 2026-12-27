package net.scorchedskills.gun;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.arcana.PlayerArcana;
import net.scorchedskills.client.ClientArcana;
import net.scorchedskills.compat.ScorchedGunsCompat;
import net.scorchedskills.enchant.EnchantBonuses;
import net.scorchedskills.network.ModNetwork;

/**
 * The Arcana Feed enchantment: shots spend the player's Arcana and leave the magazine alone. Without
 * enough Arcana the gun uses its ammo as usual. A whole magazine costs the same on every gun, so a
 * shot costs little on an SMG and a lot on a rocket launcher.
 */
public final class ArcanaRounds {
    public static final ResourceKey<Enchantment> ENCHANTMENT = ResourceKey.create(Registries.ENCHANTMENT, ScorchedSkills.id("arcana_feed"));

    /** Whether Arcana paid for the shot being fired. Only touched on the server thread. */
    private static boolean paid;

    private ArcanaRounds() {}

    public static int level(ItemStack stack) {
        int level = 0;
        for (Holder<Enchantment> enchantment : stack.getEnchantments().keySet()) {
            if (enchantment.is(ENCHANTMENT)) level = stack.getEnchantments().getLevel(enchantment);
        }
        return EnchantBonuses.apply(level, stack, ENCHANTMENT);
    }

    /** Arcana per shot, or 0 if this gun does not fire on Arcana. */
    public static float cost(ItemStack stack) {
        int magazine = ScorchedGunsCompat.baseMagazineSize(stack);
        int level = magazine > 0 ? level(stack) : 0;
        if (level <= 0) return 0;
        double share = Math.max(0.1, 1 - SkillsConfig.ARCANA_FEED_LESS_PER_LEVEL.get() * (level - 1));
        return (float) (SkillsConfig.ARCANA_FEED_PER_MAGAZINE.get() * share / magazine);
    }

    /** Called when Scorched Guns finds no ammo in a gun: whether its holder has the Arcana for a shot. */
    public static boolean canFire(ItemStack stack) {
        float cost = cost(stack);
        if (cost <= 0) return false;
        Player holder = EnchantBonuses.holder(stack);
        if (holder == null) return false;
        float arcana = holder.level().isClientSide ? ClientArcana.amount() : PlayerArcana.get(holder).amount(holder);
        return arcana >= cost;
    }

    public static void startShot() {
        paid = false;
    }

    /** Pays for a shot with Arcana. False if the shot has to use ammo. */
    public static boolean pay(ServerPlayer player, ItemStack stack) {
        float cost = cost(stack);
        if (cost <= 0 || !PlayerArcana.get(player).spend(player, cost)) return false;
        ModNetwork.syncArcana(player);
        paid = true;
        return true;
    }

    /** Shots paid with Arcana fire no cartridge, so they leave no casing to collect. */
    public static boolean isPaid() {
        return paid;
    }
}
