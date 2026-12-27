package net.scorchedskills.core;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.scorchedskills.SkillsConfig;

import java.util.List;

public class CoreUpgradeItem extends Item {
    private final CoreUpgrade upgrade;

    public CoreUpgradeItem(CoreUpgrade upgrade, Properties properties) {
        super(properties);
        this.upgrade = upgrade;
    }

    public CoreUpgrade upgrade() {
        return upgrade;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (SkillsConfig.SPEC.isLoaded()) lines.add(upgrade.description().copy().withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(upgrade.fits(SoulCoreBlockEntity.EFFICIENCY)
                ? "tooltip.scorched_skills.fits_efficiency_slot" : "tooltip.scorched_skills.fits_upgrade_slot").withStyle(ChatFormatting.DARK_GRAY));
    }
}
