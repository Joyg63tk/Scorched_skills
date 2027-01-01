package net.scorchedskills.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.shadowsoffire.apotheosis.affix.reforging.ReforgingMenu;
import dev.shadowsoffire.apotheosis.affix.reforging.ReforgingScreen;
import dev.shadowsoffire.apotheosis.affix.reforging.ReforgingTableTile;
import dev.shadowsoffire.placebo.screen.PlaceboContainerScreen;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.compat.apotheosis.crafting.CraftingContent;
import net.scorchedskills.compat.apotheosis.crafting.ReforgingBench;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Cards cost no levels, and the screen says why if one can do nothing for the item. */
@Pseudo
@Mixin(value = ReforgingScreen.class, remap = false)
public abstract class ReforgingScreenMixin extends PlaceboContainerScreen<ReforgingMenu> {
    private ReforgingScreenMixin(ReforgingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Ldev/shadowsoffire/apotheosis/affix/reforging/ReforgingScreen;drawOnLeft(Lnet/minecraft/client/gui/GuiGraphics;Ljava/util/List;I)V"))
    private void scorchedSkills$cardCost(ReforgingScreen screen, GuiGraphics gfx, List<? extends FormattedText> lines, int y, Operation<Void> draw) {
        ItemStack cards = menu.getSlot(1).getItem();
        Slot result = hoveredSlot;
        if (CraftingContent.card(cards) != null && result != null && result.index >= 3 && result.index < 6) {
            int cost = menu.getMatCost(result.index - 3);
            boolean enough = minecraft.player.isCreative() || cards.getCount() >= cost;
            lines = List.of(Component.translatable("text.apotheosis.reforge_cost").withStyle(ChatFormatting.YELLOW, ChatFormatting.UNDERLINE),
                    CommonComponents.EMPTY, Component.translatable("%s %s", cost, cards.getHoverName().getString()).withStyle(enough ? ChatFormatting.GRAY : ChatFormatting.RED));
        }
        draw.call(screen, gfx, lines, y);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void scorchedSkills$sayWhyNot(GuiGraphics gfx, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (!(minecraft.level.getBlockEntity(((BlockEntityMenuPosition) menu).scorchedSkills$pos()) instanceof ReforgingTableTile table)) return;
        Component problem = ReforgingBench.problem(menu.getSlot(0).getItem(), menu.getSlot(1).getItem(), table);
        if (problem != null) gfx.drawCenteredString(font, problem.copy().withStyle(ChatFormatting.RED), getGuiLeft() + imageWidth / 2, getGuiTop() + 118, 0xFFFFFF);
    }
}
