package net.scorchedskills.mixin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.client.DualWieldClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ribs.scguns.client.handler.HUDRenderHandler;
import top.ribs.scguns.common.Gun;
import top.ribs.scguns.item.GunItem;
import top.ribs.scguns.util.GunModifierHelper;

/** While dual wielding, mirrors the ammo counter to the left of the hotbar for the off-hand gun. */
@Mixin(value = HUDRenderHandler.class, remap = false)
public abstract class HUDRenderHandlerMixin {
    @Shadow private static int cachedScreenWidth;
    @Shadow private static int cachedScreenHeight;
    @Shadow private static boolean cachedHasCreativeBox;

    @Shadow private static boolean hasAnyExoSuitPiece(Player player) {
        throw new AssertionError();
    }

    @Shadow private static void renderAmmoTypeTexture(ItemStack ammo, int x, int y, GuiGraphics graphics, Minecraft mc) {
        throw new AssertionError();
    }

    /** The last return, so this follows the Scorched Guns settings that hide its own counter. */
    @Inject(method = "renderGunInfoHUD", at = @At("TAIL"))
    private static void scorched_skills$offHandCounter(ItemStack mainGun, PoseStack pose, GuiGraphics graphics, Player player, CallbackInfo ci) {
        ItemStack stack = player.getOffhandItem();
        if (!DualWieldClient.isActive() || !(stack.getItem() instanceof GunItem item)) return;
        Minecraft mc = Minecraft.getInstance();
        Gun gun = item.getModifiedGun(stack);
        int ammo = Gun.getAmmoCount(stack), reserve = DualWieldClient.offHandReserve();
        boolean creative = player.isCreative();
        String count = creative ? "∞ / ∞" : ammo + " / " + GunModifierHelper.getModifiedAmmoCapacity(stack, gun);
        String left = creative || cachedHasCreativeBox ? "∞" : String.valueOf(reserve);

        // Same distances from the left edge as the original has from the right.
        int right = cachedScreenWidth - (int) (cachedScreenWidth * 0.88), y = (int) (cachedScreenHeight * 0.8);
        right = Math.max(right, mc.font.width(Component.literal(count).withStyle(ChatFormatting.BOLD)) + 2);
        // The exosuit status lines start 60 pixels from the bottom of this corner.
        if (hasAnyExoSuitPiece(player)) y = Math.min(y, cachedScreenHeight - 82);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        if (DualWieldClient.isOffHandReloading()) {
            graphics.drawString(mc.font, "Reloading...", Math.max(2, right - mc.font.width("Reloading...")), y - 10, 0xFFFF55);
        }
        scorched_skills$rightAligned(graphics, mc.font, count, right, y, ammo > 0 || creative ? 0xFFFFFF : 0xFF5555);
        scorched_skills$rightAligned(graphics, mc.font, left, right, y + 10, reserve <= 0 && !Gun.hasUnlimitedReloads(stack) ? 0x555555 : 0xAAAAAA);
        renderAmmoTypeTexture(new ItemStack(Gun.getDisplayProjectile(stack, gun).getItem()), right + 4, y, graphics, mc);
        RenderSystem.disableBlend();
    }

    @Unique
    private static void scorched_skills$rightAligned(GuiGraphics graphics, Font font, String text, int right, int y, int color) {
        Component bold = Component.literal(text).withStyle(ChatFormatting.BOLD);
        graphics.drawString(font, bold, right - font.width(bold), y, color);
    }
}
