package net.scorchedskills.mixin.compat;

import dev.shadowsoffire.apotheosis.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.affix.augmenting.AugmentingMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.compat.apotheosis.crafting.CraftingContent;
import net.scorchedskills.compat.apotheosis.crafting.StampingBench;
import net.scorchedskills.compat.apotheosis.crafting.Stamps;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.shadowsoffire.placebo.menu.QuickMoveHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Predicate;

/** Proof Marks go where the sigils go. Affixes that were stamped or locked can't be changed with sigils. */
@Pseudo
@Mixin(value = AugmentingMenu.class, remap = false)
public abstract class AugmentingMenuMixin {
    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Ldev/shadowsoffire/placebo/menu/PlaceboContainerMenu$UpdatingSlot;<init>(Ldev/shadowsoffire/placebo/menu/PlaceboContainerMenu;Ldev/shadowsoffire/placebo/cap/InternalItemHandler;IIILjava/util/function/Predicate;)V"))
    private Predicate<ItemStack> scorchedSkills$takeMarks(Predicate<ItemStack> sigils) {
        return sigils.or(stack -> CraftingContent.mark(stack) != null);
    }

    /** The rule that a shift click sends sigils from the inventory to slot 1. */
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Ldev/shadowsoffire/placebo/menu/QuickMoveHandler;registerRule(Ljava/util/function/BiPredicate;II)V"))
    private void scorchedSkills$moveMarks(QuickMoveHandler mover, BiPredicate<ItemStack, Integer> rule, int from, int to, Operation<Void> register) {
        // 2 slots of the table come before those of the player.
        register.call(mover, from == 1 && to == 2 ? rule.or((stack, slot) -> slot >= 2 && CraftingContent.mark(stack) != null) : rule, from, to);
    }

    @Inject(method = {"hasUpgradeCost", "hasRerollCost"}, at = @At("HEAD"), cancellable = true)
    private void scorchedSkills$marksAreNoSigils(CallbackInfoReturnable<Boolean> cir) {
        if (CraftingContent.mark(((AugmentingMenu) (Object) this).getSigils()) != null) cir.setReturnValue(false);
    }

    @Inject(method = "clickMenuButton", at = @At("HEAD"), cancellable = true)
    private void scorchedSkills$stamp(Player player, int button, CallbackInfoReturnable<Boolean> cir) {
        AugmentingMenu menu = (AugmentingMenu) (Object) this;
        if (button >= StampingBench.BUTTON) {
            cir.setReturnValue(StampingBench.stamp(menu, player, button - StampingBench.BUTTON));
            return;
        }
        List<AffixInstance> affixes = AugmentingMenu.computeItemAffixes(menu.getMainItem());
        int selected = button >> 1;
        if (CraftingContent.mark(menu.getSigils()) != null
                || selected < affixes.size() && Stamps.of(menu.getMainItem()).protects(affixes.get(selected).affix().getId())) cir.setReturnValue(false);
    }
}
