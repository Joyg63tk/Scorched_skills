package net.scorchedskills.compat.apotheosis.crafting;

import dev.shadowsoffire.apotheosis.affix.reforging.ReforgingRecipe;
import dev.shadowsoffire.apotheosis.affix.reforging.ReforgingTableTile;
import dev.shadowsoffire.apotheosis.loot.LootRarity;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** What the reforging tables do with a card, or with a stamped item and the material of its rarity. */
public final class ReforgingBench {
    public static final int RESULTS = 3;
    private static final int TRIES = 12;

    /** Costs are those of the first result: sigils, material or cards, and levels. */
    public record Offer(List<ItemStack> results, int sigils, int material, int levels) {}

    private ReforgingBench() {}

    /** Whether the table does something of ours with this, rather than reforge the item as usual. */
    public static boolean handles(ItemStack input, ItemStack material) {
        return CraftingContent.card(material) != null || isMarkReforge(input, material);
    }

    private static boolean isMarkReforge(ItemStack input, ItemStack material) {
        LootRarity rarity = GearCrafting.rarity(input);
        return rarity != null && !material.isEmpty() && material.is(rarity.getMaterial()) && GearCrafting.isStamped(input);
    }

    /** Why a card gives no results here, or null if it does. */
    @Nullable
    public static Component problem(ItemStack input, ItemStack material, ReforgingTableTile table) {
        Card card = CraftingContent.card(material);
        if (card == null || input.isEmpty()) return null;
        Component problem = GearCrafting.problem(card, input);
        if (problem != null) return problem;
        LootRarity needed = GearCrafting.rarityNeeded(card, input);
        return table.getRecipeFor(needed) == null ? Component.translatable("text.scorched_skills.crafting.better_table", needed.toComponent()) : null;
    }

    /** Up to three different results. The seed only changes when the player takes one, so looking again shows the same. */
    public static Offer offer(ItemStack input, ItemStack material, ReforgingTableTile table, Player player, int seed) {
        Card card = CraftingContent.card(material);
        if (problem(input, material, table) != null) return new Offer(List.of(), 0, 1, 0);
        ReforgingRecipe recipe = card == null ? table.getRecipeFor(GearCrafting.rarity(input)) : null;
        if (card == null && recipe == null) return new Offer(List.of(), 0, 1, 0);

        RandomSource random = new XoroshiroRandomSource(0);
        random.setSeed(seed ^ 31L * BuiltInRegistries.ITEM.getKey(input.getItem()).hashCode() + BuiltInRegistries.ITEM.getKey(material.getItem()).hashCode());
        GenContext ctx = GenContext.forPlayer(random, player);
        List<ItemStack> results = new ArrayList<>();
        for (int i = 0; i < TRIES && results.size() < RESULTS; i++) {
            ItemStack made = card == null ? GearCrafting.reforge(input, ctx) : GearCrafting.play(card, input, ctx);
            if (made.isEmpty() || results.stream().anyMatch(other -> sameAffixes(other, made))) continue;
            results.add(made);
        }
        return card == null ? new Offer(results, recipe.sigilCost(), recipe.matCost(), recipe.levelCost()) : new Offer(results, 0, GearCrafting.cost(card, input), 0);
    }

    private static boolean sameAffixes(ItemStack a, ItemStack b) {
        var affixes = dev.shadowsoffire.apotheosis.Apoth.Components.AFFIXES;
        return java.util.Objects.equals(a.get(affixes), b.get(affixes)) && java.util.Objects.equals(GearCrafting.rarity(a), GearCrafting.rarity(b));
    }
}
