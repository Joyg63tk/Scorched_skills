package net.scorchedskills.mixin.compat;

import dev.shadowsoffire.apotheosis.affix.reforging.ReforgingMenu;
import dev.shadowsoffire.apotheosis.affix.reforging.ReforgingTableTile;
import dev.shadowsoffire.placebo.cap.InternalItemHandler;
import dev.shadowsoffire.placebo.menu.BlockEntityMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.scorchedskills.compat.apotheosis.crafting.ReforgingBench;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cards, and stamped items with the material of their rarity, get results of their own in the reforging tables. */
@Pseudo
@Mixin(value = ReforgingMenu.class, remap = false)
public abstract class ReforgingMenuMixin extends BlockEntityMenu<ReforgingTableTile> {
    @Shadow @Final protected Player player;
    @Shadow protected InternalItemHandler choicesInv;
    @Shadow @Final protected int[] costs;
    @Shadow protected int seed;

    private ReforgingMenuMixin(MenuType<?> type, int id, Inventory inv, BlockPos pos) {
        super(type, id, inv, pos);
    }

    @Inject(method = "slotsChanged", at = @At("HEAD"), cancellable = true)
    private void scorchedSkills$offer(Container container, CallbackInfo ci) {
        ItemStack input = getSlot(0).getItem(), material = getSlot(1).getItem();
        if (!ReforgingBench.handles(input, material)) return;
        ci.cancel();
        // Only the server knows the seed. It sends the results and costs.
        if (player.level().isClientSide) return;
        for (int i = 0; i < ReforgingBench.RESULTS; i++) choicesInv.setStackInSlot(i, ItemStack.EMPTY);
        // Without an item the costs stay: this also runs while a result is being taken, before it is paid for.
        if (!input.isEmpty()) {
            ReforgingBench.Offer offer = ReforgingBench.offer(input, material, tile, player, seed);
            costs[0] = offer.sigils();
            costs[1] = offer.material();
            costs[2] = offer.levels();
            for (int i = 0; i < offer.results().size(); i++) choicesInv.setStackInSlot(i, offer.results().get(i));
        }
        super.slotsChanged(container);
        tile.setChanged();
    }
}
