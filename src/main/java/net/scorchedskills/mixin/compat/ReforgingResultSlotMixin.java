package net.scorchedskills.mixin.compat;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.shadowsoffire.apotheosis.affix.reforging.ReforgingMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.scorchedskills.compat.apotheosis.crafting.CraftingContent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Apotheosis lets nobody take a result unless the material belongs to a rarity. Cards do not, and take no levels. */
@Pseudo
@Mixin(value = ReforgingMenu.ReforgingResultSlot.class, remap = false)
public abstract class ReforgingResultSlotMixin extends SlotItemHandler {
    @Shadow(aliases = "this$0") @Final ReforgingMenu this$0;

    private ReforgingResultSlotMixin(IItemHandler handler, int index, int x, int y) {
        super(handler, index, x, y);
    }

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void scorchedSkills$cardsPay(Player player, CallbackInfoReturnable<Boolean> cir) {
        ItemStack cards = this$0.getSlot(1).getItem();
        if (CraftingContent.card(cards) == null) return;
        cir.setReturnValue(hasItem() && !this$0.getSlot(0).getItem().isEmpty()
                && (player.isCreative() || cards.getCount() >= this$0.getMatCost(getSlotIndex())));
    }

    @WrapWithCondition(method = "onTake", at = @At(value = "INVOKE", target = "Ldev/shadowsoffire/placebo/util/EnchantmentUtils;chargeExperience(Lnet/minecraft/world/entity/player/Player;I)Z"))
    private boolean scorchedSkills$noLevels(Player player, int experience) {
        return experience > 0;
    }
}
