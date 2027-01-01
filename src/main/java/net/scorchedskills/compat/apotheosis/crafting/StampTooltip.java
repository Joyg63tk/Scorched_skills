package net.scorchedskills.compat.apotheosis.crafting;

import dev.shadowsoffire.apotheosis.affix.Affix;
import dev.shadowsoffire.apotheosis.affix.AffixRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import java.util.TreeMap;
import java.util.TreeSet;

/** Lists the marks on an item and its locked affixes. */
public final class StampTooltip {
    private StampTooltip() {}

    private static Component name(ResourceLocation affix) {
        Affix live = AffixRegistry.INSTANCE.getValue(affix);
        return live == null ? Component.literal(affix.toString()) : live.getName(true);
    }

    public static void add(ItemTooltipEvent event) {
        if (!CraftingContent.STAMPS.isBound()) return;
        Stamps stamps = Stamps.of(event.getItemStack());
        new TreeMap<>(stamps.marks()).forEach((affix, mark) -> event.getToolTip().add(Component.translatable("tooltip.scorched_skills.stamped",
                name(affix), CraftingContent.MARKS.get(mark).get().getDescription()).withStyle(ChatFormatting.GOLD)));
        if (!stamps.locked().isEmpty()) {
            event.getToolTip().add(Component.translatable("tooltip.scorched_skills.locked",
                    ComponentUtils.formatList(new TreeSet<>(stamps.locked().keySet()), StampTooltip::name)).withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
