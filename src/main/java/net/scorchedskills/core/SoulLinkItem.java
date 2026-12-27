package net.scorchedskills.core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.fml.ModList;
import net.scorchedskills.compat.CuriosCompat;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/** Ties the player who carries it to one Soul Core. Used on a core with a Link Upgrade, it binds to that core. */
public class SoulLinkItem extends Item {
    public SoulLinkItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public static UUID boundTo(ItemStack stack) {
        return stack.get(SoulCoreContent.BOUND_CORE.get());
    }

    /** The core this player is tied to: the first bound Soul Link counts, worn ones before carried ones. */
    @Nullable
    public static UUID coreOf(Player player) {
        if (ModList.get().isLoaded("curios")) {
            ItemStack worn = CuriosCompat.findWorn(player, s -> s.getItem() instanceof SoulLinkItem && boundTo(s) != null);
            if (!worn.isEmpty()) return boundTo(worn);
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem() instanceof SoulLinkItem && boundTo(stack) != null) return boundTo(stack);
        }
        return null;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return boundTo(stack) != null || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.scorched_skills.soul_link.desc").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(boundTo(stack) != null
                ? "tooltip.scorched_skills.link_bound" : "tooltip.scorched_skills.link_unbound").withStyle(ChatFormatting.DARK_AQUA));
    }
}
