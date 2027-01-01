package net.scorchedskills.mixin.compat;

import dev.shadowsoffire.apotheosis.loot.LootCategory;
import dev.shadowsoffire.apotheosis.loot.LootController;
import dev.shadowsoffire.apotheosis.loot.LootRarity;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.compat.apotheosis.crafting.Stamps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An item that gets all new affixes, as from an ordinary reforge, can have new marks too. */
@Pseudo
@Mixin(value = LootController.class, remap = false)
public abstract class LootControllerMixin {
    @Inject(method = "createLootItem(Lnet/minecraft/world/item/ItemStack;Ldev/shadowsoffire/apotheosis/loot/LootCategory;Ldev/shadowsoffire/apotheosis/loot/LootRarity;Ldev/shadowsoffire/apotheosis/tiers/GenContext;)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"))
    private static void scorchedSkills$forgetMarks(ItemStack stack, LootCategory category, LootRarity rarity, GenContext ctx, CallbackInfoReturnable<ItemStack> cir) {
        Stamps.NONE.save(stack);
    }
}
