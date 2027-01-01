package net.scorchedskills.compat.apotheosis.crafting;

import dev.shadowsoffire.apotheosis.tiers.WorldTier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.scorchedskills.ScorchedSkills;
import net.scorchedskills.worldtier.WorldTiers;

import java.util.List;

/** Crafting currency from monsters, Invaders and raids: loot tables in rewards/[monster, invader or raid]/[world tier of the player]. */
public final class CurrencyDrops {
    private CurrencyDrops() {}

    public static List<ItemStack> roll(String source, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        ResourceKey<LootTable> table = ResourceKey.create(Registries.LOOT_TABLE,
                ScorchedSkills.id("rewards/" + source + "/" + WorldTier.getTier(player).getSerializedName()));
        LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, player)
                .withParameter(LootContextParams.ORIGIN, player.position()).withLuck(player.getLuck()).create(LootContextParamSets.GIFT);
        return level.getServer().reloadableRegistries().getLootTable(table).getRandomItems(params);
    }

    private static ItemEntity drop(Entity at, ItemStack stack) {
        ItemEntity item = new ItemEntity(at.level(), at.getX(), at.getY(0.5), at.getZ(), stack);
        item.setDefaultPickUpDelay();
        return item;
    }

    /** Raid leaders are left out: winning the raid pays for them. */
    public static void onDrops(LivingDropsEvent event) {
        LivingEntity dead = event.getEntity();
        if (!event.isRecentlyHit() || !(event.getSource().getEntity() instanceof ServerPlayer killer) || killer instanceof FakePlayer) return;
        boolean invader = dead.getPersistentData().getBoolean(WorldTiers.INVADER);
        if (!invader && (!(dead instanceof Enemy) || WorldTiers.isLeader(dead))) return;
        for (ItemStack stack : roll(invader ? "invader" : "monster", killer)) event.getDrops().add(drop(dead, stack));
    }

    /** Everyone who took part gets their own, which nobody else can pick up. */
    public static void onRaidWon(ServerPlayer winner) {
        for (ItemStack stack : roll("raid", winner)) {
            ItemEntity item = drop(winner, stack);
            item.setNoPickUpDelay();
            item.setTarget(winner.getUUID());
            winner.level().addFreshEntity(item);
        }
    }
}
