package net.scorchedskills.scope;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.scorchedskills.SkillsConfig;
import org.jetbrains.annotations.Nullable;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.item.GunItem;
import top.ribs.scguns.item.ScopeItem;
import top.ribs.scguns.item.attachment.impl.Scope;

import java.util.List;

/** A Scorched Guns scope that also changes what its user sees while aiming, for mana. See {@link ScopePower}. */
public class VisionScopeItem extends ScopeItem {
    private final Vision vision;

    public VisionScopeItem(Vision vision, Scope scope, Properties properties) {
        super(scope, properties, false);
        this.vision = vision;
    }

    public Vision vision() {
        return vision;
    }

    /** What the scope on this gun shows, or null without a vision scope. */
    @Nullable
    public static Vision on(ItemStack gun) {
        return gun.getItem() instanceof GunItem && Gun.getScopeStack(gun).getItem() instanceof VisionScopeItem scope ? scope.vision : null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        if (SkillsConfig.SPEC.isLoaded()) {
            lines.add(Component.translatable("tooltip.scorched_skills.scope_mana",
                    ItemAttributeModifiers.ATTRIBUTE_MODIFIER_FORMAT.format(vision.manaPerSecond())).withStyle(ChatFormatting.AQUA));
        }
    }
}
