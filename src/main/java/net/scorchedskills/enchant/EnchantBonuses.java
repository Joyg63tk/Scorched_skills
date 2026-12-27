package net.scorchedskills.enchant;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.enchanting.GetEnchantmentLevelEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.SkillsConfig;
import net.scorchedskills.gun.FireModes;
import net.scorchedskills.gun.GunAttributes;
import net.scorchedskills.player.PlayerSkills;
import net.scorchedskills.skill.EffectType;
import net.scorchedskills.skill.SkillEffect;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Enchantment levels from talents. They are added when the game asks for a level on the gun a player
 * is holding and are never written to that gun, so they vanish when it is dropped, stored or traded.
 * The server works them out and syncs them to the holder's client.
 */
@EventBusSubscriber(modid = ScorchedSkills.MODID)
public final class EnchantBonuses {
    private record Entry(Player player, HeldBonus bonus) {}

    private static final Map<UUID, Entry> SERVER = new ConcurrentHashMap<>();
    private static volatile Entry client;
    private static final Set<ResourceLocation> WARNED = new HashSet<>();

    private EnchantBonuses() {}

    /** Recomputes the bonus for the player's held gun. Returns true if it changed and needs a sync. */
    public static boolean refresh(Player player, List<PlayerSkills.ActiveEffect> effects, Set<String> heldKeywords) {
        HeldBonus next = compute(player, effects, heldKeywords);
        Entry old = SERVER.put(player.getUUID(), new Entry(player, next));
        return old == null || !old.bonus().equals(next);
    }

    private static HeldBonus compute(Player player, List<PlayerSkills.ActiveEffect> effects, Set<String> keywords) {
        if (!keywords.contains("gun")) return HeldBonus.NONE;
        Map<ResourceLocation, Integer> levels = new HashMap<>();
        double fireRate = player.getAttributeValue(GunAttributes.FIRE_RATE) - 1;
        boolean autoTalent = false;
        for (PlayerSkills.ActiveEffect a : effects) {
            SkillEffect e = a.effect();
            if (!e.condition().test(keywords)) continue;
            switch (e.type()) {
                case ENCHANTMENT -> levels.merge(e.id(), (int) Math.round(e.value() * a.rank()), Integer::sum);
                case FIRE_RATE -> fireRate += e.value() * a.rank();
                case FIRE_MODE -> autoTalent = true;
                default -> {}
            }
        }
        ItemStack stack = player.getMainHandItem();
        fireRate = Math.max(0, Math.min(fireRate, SkillsConfig.MAX_FIRE_RATE_BONUS.get()));
        boolean fullAuto = autoTalent && FireModes.canConvert(stack) && !FireModes.prefersSemi(player);
        if (levels.isEmpty() && fireRate <= 0 && !fullAuto) return HeldBonus.NONE;

        HolderLookup.RegistryLookup<Enchantment> lookup = player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        Map<ResourceLocation, HeldBonus.Bonus> out = new HashMap<>();
        levels.forEach((id, n) -> {
            var holder = lookup.get(key(id));
            if (holder.isEmpty()) {
                if (WARNED.add(id)) ScorchedSkills.LOGGER.warn("A skill grants unknown enchantment {}", id);
                return;
            }
            // Skip guns the enchantment was not made for (see its supported_items).
            Enchantment enchantment = holder.get().value();
            if (n <= 0 || !enchantment.canEnchant(stack)) return;
            out.put(id, new HeldBonus.Bonus(n, enchantment.getMaxLevel() + SkillsConfig.MAX_ENCHANT_OVER_LIMIT.get()));
        });
        HeldBonus bonus = new HeldBonus(BuiltInRegistries.ITEM.getKey(stack.getItem()), Map.copyOf(out), (float) fireRate, fullAuto);
        return bonus.isEmpty() ? HeldBonus.NONE : bonus;
    }

    public static HeldBonus get(Player player) {
        Entry e = SERVER.get(player.getUUID());
        return e == null ? HeldBonus.NONE : e.bonus();
    }

    public static void forget(Player player) {
        SERVER.remove(player.getUUID());
    }

    /** Client side: the local player and the bonus the server last sent them. */
    public static void setClient(Player player, HeldBonus bonus) {
        client = new Entry(player, bonus);
    }

    /** Client side: keeps the current bonus when the local player object is replaced. */
    public static void clientPlayerReplaced(Player player) {
        Entry c = client;
        if (c != null) client = new Entry(player, c.bonus());
    }

    public static void clearClient() {
        client = null;
    }

    /** The talent enchantments on this exact stack, if someone with talents is holding it in their main hand. */
    public static Map<ResourceLocation, HeldBonus.Bonus> forStack(ItemStack stack) {
        return bonusFor(stack).enchantments();
    }

    /** Everything talents add to this exact stack, if someone with talents is holding it in their main hand. */
    public static HeldBonus bonusFor(ItemStack stack) {
        Entry c = client;
        if (stack.isEmpty() || (c == null && SERVER.isEmpty())) return HeldBonus.NONE;
        if (c != null && holds(c, stack)) return c.bonus();
        for (Entry e : SERVER.values()) if (holds(e, stack)) return e.bonus();
        return HeldBonus.NONE;
    }

    private static boolean holds(Entry e, ItemStack stack) {
        return !e.bonus().isEmpty()
                && e.player().getMainHandItem() == stack
                && BuiltInRegistries.ITEM.getKey(stack.getItem()).equals(e.bonus().item());
    }

    /** The player with this exact stack in either hand, if any. */
    @Nullable
    public static Player holder(ItemStack stack) {
        Entry c = client;
        if (c != null && inHand(c.player(), stack)) return c.player();
        for (Entry e : SERVER.values()) if (inHand(e.player(), stack)) return e.player();
        return null;
    }

    private static boolean inHand(Player player, ItemStack stack) {
        return player.getMainHandItem() == stack || player.getOffhandItem() == stack;
    }

    /** Level of one enchantment on this stack with talents counted. */
    public static int apply(int level, ItemStack stack, ResourceKey<Enchantment> enchantment) {
        if (enchantment == null) return level;
        HeldBonus.Bonus b = forStack(stack).get(enchantment.location());
        return b == null ? level : b.applyTo(level);
    }

    /**
     * Writes the shooter's bonus onto a bullet's own copy of the gun, so the bullet keeps the levels it
     * was fired with. The player's gun is a different stack and is not touched.
     */
    public static void stampBulletCopy(Player shooter, ItemStack copy) {
        HeldBonus bonus = get(shooter);
        if (copy.isEmpty() || copy == shooter.getMainHandItem() || bonus.enchantments().isEmpty()
                || !BuiltInRegistries.ITEM.getKey(copy.getItem()).equals(bonus.item())) return;
        HolderLookup.RegistryLookup<Enchantment> lookup = shooter.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        EnchantmentHelper.updateEnchantments(copy, m -> bonus.enchantments().forEach((id, b) ->
                lookup.get(key(id)).ifPresent(h -> m.set(h, b.applyTo(m.getLevel(h))))));
    }

    /** Covers vanilla-style lookups. Scorched Guns' own lookups go through EnchantmentHelperMixin. */
    @SubscribeEvent
    public static void onGetLevel(GetEnchantmentLevelEvent event) {
        Map<ResourceLocation, HeldBonus.Bonus> bonuses = forStack(event.getStack());
        if (bonuses.isEmpty()) return;
        ItemEnchantments.Mutable levels = event.getEnchantments();
        bonuses.forEach((id, b) -> {
            ResourceKey<Enchantment> key = key(id);
            if (event.getTargetEnchant() != null && !event.isTargetting(key)) return;
            event.getHolder(key).ifPresent(h -> levels.set(h, b.applyTo(levels.getLevel(h))));
        });
    }

    private static ResourceKey<Enchantment> key(ResourceLocation id) {
        return ResourceKey.create(Registries.ENCHANTMENT, id);
    }
}
