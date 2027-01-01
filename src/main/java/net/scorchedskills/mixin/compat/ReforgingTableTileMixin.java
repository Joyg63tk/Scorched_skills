package net.scorchedskills.mixin.compat;

import dev.shadowsoffire.apotheosis.affix.reforging.ReforgingTableTile;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.compat.apotheosis.crafting.CraftingContent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Cards go where the material goes. */
@Pseudo
@Mixin(value = ReforgingTableTile.class, remap = false)
public abstract class ReforgingTableTileMixin {
    @Inject(method = "isValidRarityMat", at = @At("HEAD"), cancellable = true)
    private void scorchedSkills$takeCards(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (CraftingContent.card(stack) != null) cir.setReturnValue(true);
    }
}
