package net.scorchedskills.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.scorchedskills.enchant.EnchantBonuses;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Scorched Guns looks its enchantments up with DeferredHolders, which have no registry lookup, and
 * NeoForge skips GetEnchantmentLevelEvent for those. This adds the talent levels in that case only;
 * every other lookup is handled by the event.
 */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
    @ModifyReturnValue(method = "getItemEnchantmentLevel", at = @At("RETURN"))
    private static int scorched_skills$addTalentLevels(int level, Holder<Enchantment> enchantment, ItemStack stack) {
        return enchantment.unwrapLookup() != null ? level : EnchantBonuses.apply(level, stack, enchantment.getKey());
    }
}
