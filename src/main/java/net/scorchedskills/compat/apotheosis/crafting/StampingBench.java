package net.scorchedskills.compat.apotheosis.crafting;

import dev.shadowsoffire.apotheosis.affix.AffixInstance;
import dev.shadowsoffire.apotheosis.affix.augmenting.AugmentingMenu;
import dev.shadowsoffire.apotheosis.tiers.GenContext;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Stamps Proof Marks on affixes in the Augmenting Table. */
public final class StampingBench {
    /** Added to the number of an affix in the table's list. Apotheosis' own buttons stay far below. */
    public static final int BUTTON = 10_000;

    private StampingBench() {}

    /** Why the mark in the table can't go on this affix, or null if it can. */
    @Nullable
    public static Component problem(AugmentingMenu menu, Player player, AffixInstance inst) {
        Mark mark = CraftingContent.mark(menu.getSigils());
        return mark == null ? null : GearCrafting.problem(mark, menu.getMainItem(), inst, GenContext.forPlayer(player));
    }

    public static boolean stamp(AugmentingMenu menu, Player player, int selected) {
        ItemStack item = menu.getMainItem();
        Mark mark = CraftingContent.mark(menu.getSigils());
        List<AffixInstance> affixes = AugmentingMenu.computeItemAffixes(item);
        if (mark == null || selected < 0 || selected >= affixes.size()) return false;
        AffixInstance inst = affixes.get(selected);
        if (problem(menu, player, inst) != null) return false;
        ItemStack stamped = item.copy();
        Stamps.of(item).with(inst.affix().getId(), mark).save(stamped);
        if (!player.isCreative()) {
            menu.getSigils().shrink(1);
            menu.getSlot(1).setChanged();
        }
        menu.getSlot(0).set(stamped);
        player.level().playSound(null, player.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.4f, 1.6f);
        return true;
    }
}
