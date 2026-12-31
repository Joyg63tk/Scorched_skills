package net.scorchedskills.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** Every reference to Curios classes lives here. Only call it while Curios is loaded. */
public final class CuriosCompat {
    private CuriosCompat() {}

    /** Everything in the player's curio slots, without the cosmetic ones. */
    public static List<ItemStack> worn(Player player) {
        List<ItemStack> out = new ArrayList<>();
        CuriosApi.getCuriosInventory(player).ifPresent(inv -> {
            var slots = inv.getEquippedCurios();
            for (int i = 0; i < slots.getSlots(); i++) if (!slots.getStackInSlot(i).isEmpty()) out.add(slots.getStackInSlot(i));
        });
        return out;
    }

    /** The first worn curio that matches, or an empty stack. */
    public static ItemStack findWorn(Player player, Predicate<ItemStack> filter) {
        return CuriosApi.getCuriosInventory(player).flatMap(inv -> inv.findFirstCurio(filter)).map(SlotResult::stack).orElse(ItemStack.EMPTY);
    }
}
