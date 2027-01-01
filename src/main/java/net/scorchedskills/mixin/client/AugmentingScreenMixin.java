package net.scorchedskills.mixin.client;

import dev.shadowsoffire.apotheosis.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.affix.augmenting.AugmentingMenu;
import dev.shadowsoffire.apotheosis.affix.augmenting.AugmentingScreen;
import dev.shadowsoffire.placebo.screen.PlaceboContainerScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.scorchedskills.compat.apotheosis.crafting.CraftingContent;
import net.scorchedskills.compat.apotheosis.crafting.StampingBench;
import net.scorchedskills.compat.apotheosis.crafting.Stamps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** With a Proof Mark in the Augmenting Table, one button that stamps it takes the place of the two for sigils. */
@Pseudo
@Mixin(value = AugmentingScreen.class, remap = false)
public abstract class AugmentingScreenMixin extends PlaceboContainerScreen<AugmentingMenu> {
    @Shadow protected List<AffixInstance> currentItemAffixes;
    @Unique private Button scorchedSkills$stamp;

    private AugmentingScreenMixin(AugmentingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Shadow protected abstract int getSelectedAffix();

    @Inject(method = "init", at = @At("TAIL"))
    private void scorchedSkills$addButton(CallbackInfo ci) {
        scorchedSkills$stamp = addRenderableWidget(Button.builder(Component.translatable("button.scorched_skills.stamp"), button -> {
            if (getSelectedAffix() >= 0) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, StampingBench.BUTTON + getSelectedAffix());
        }).bounds(getGuiLeft() + 58, getGuiTop() + 109, 85, 17).build());
        scorchedSkills$stamp.visible = false;
    }

    @Inject(method = "updateCachedState", at = @At("TAIL"))
    private void scorchedSkills$updateButtons(CallbackInfo ci) {
        boolean mark = CraftingContent.mark(menu.getSigils()) != null;
        AugmentingScreenButtons buttons = (AugmentingScreenButtons) this;
        buttons.scorchedSkills$upgrade().visible = !mark;
        buttons.scorchedSkills$reroll().visible = !mark;
        scorchedSkills$stamp.visible = mark;
        int selected = getSelectedAffix();
        AffixInstance inst = selected >= 0 && selected < currentItemAffixes.size() ? currentItemAffixes.get(selected) : null;
        if (mark) {
            Component problem = inst == null ? Component.translatable("button.apotheosis.augmenting.no_selection") : StampingBench.problem(menu, minecraft.player, inst);
            scorchedSkills$stamp.active = problem == null;
            Component name = menu.getSigils().getHoverName();
            scorchedSkills$stamp.setTooltip(Tooltip.create(name.copy().append(CommonComponents.NEW_LINE).append(problem == null
                    ? Component.translatable(menu.getSigils().getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY)
                    : problem.copy().withStyle(ChatFormatting.RED))));
        } else if (inst != null && Stamps.of(menu.getMainItem()).protects(inst.affix().getId())) {
            Component why = Component.translatable("text.scorched_skills.crafting.protected").withStyle(ChatFormatting.RED);
            buttons.scorchedSkills$upgrade().active = false;
            buttons.scorchedSkills$upgrade().setInactiveMessage(why);
            buttons.scorchedSkills$reroll().active = false;
            buttons.scorchedSkills$reroll().setInactiveMessage(why);
        }
    }
}
