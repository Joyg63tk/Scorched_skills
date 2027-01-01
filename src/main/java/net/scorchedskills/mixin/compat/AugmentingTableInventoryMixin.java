package net.scorchedskills.mixin.compat;

import net.minecraft.world.item.ItemStack;
import net.scorchedskills.compat.apotheosis.crafting.CraftingContent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The inventory of the Augmenting Table, which only takes sigils. */
@Pseudo
@Mixin(targets = "dev.shadowsoffire.apotheosis.affix.augmenting.AugmentingTableTile$1", remap = false)
public abstract class AugmentingTableInventoryMixin {
    @Inject(method = "isItemValid", at = @At("HEAD"), cancellable = true)
    private void scorchedSkills$takeMarks(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (CraftingContent.mark(stack) != null) cir.setReturnValue(true);
    }
}
