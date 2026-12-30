package net.scorchedskills.core;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import org.jetbrains.annotations.Nullable;

public class SoulCoreMenu extends AbstractContainerMenu {
    /** Numbers sent to the screen: health, max health, liquid, tank size, status, link status, live Arcana,
     *  and what machines and the core use and what it can give, in tenths of Arcana per second. */
    public static final int DATA = 9;
    public static final int WIDTH = 176, HEIGHT = 216;
    public static final int GEMS_Y = 58, UPGRADES_Y = 82, GEMS_X = 34, EFFICIENCY_X = 34, UPGRADES_X = 66, INVENTORY_Y = 134;

    @Nullable
    private final SoulCoreBlockEntity core;
    private final ContainerData data;

    /** On the client, where the slots and numbers are filled in from the server. */
    public SoulCoreMenu(int id, Inventory inventory) {
        this(id, inventory, null, new ItemStackHandler(SoulCoreBlockEntity.SLOTS), new SimpleContainerData(DATA));
    }

    public SoulCoreMenu(int id, Inventory inventory, SoulCoreBlockEntity core) {
        this(id, inventory, core, core.items(), core.screenData());
    }

    private SoulCoreMenu(int id, Inventory inventory, @Nullable SoulCoreBlockEntity core, IItemHandler items, ContainerData data) {
        super(SoulCoreContent.SOUL_CORE_MENU.get(), id);
        this.core = core;
        this.data = data;
        addSlot(new CoreSlot(items, SoulCoreBlockEntity.FUEL, GEMS_X, GEMS_Y));
        addSlot(new CoreSlot(items, SoulCoreBlockEntity.EFFICIENCY, EFFICIENCY_X, UPGRADES_Y));
        for (int i = 0; i < SoulCoreBlockEntity.UPGRADE_SLOTS; i++) {
            addSlot(new CoreSlot(items, SoulCoreBlockEntity.FIRST_UPGRADE + i, UPGRADES_X + i * 18, UPGRADES_Y));
        }
        for (int slot = SoulCoreBlockEntity.EXTRA_FUEL; slot < SoulCoreBlockEntity.SLOTS; slot++) {
            addSlot(new CoreSlot(items, slot, GEMS_X + (1 + slot - SoulCoreBlockEntity.EXTRA_FUEL) * 18, GEMS_Y));
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, INVENTORY_Y + row * 18));
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, INVENTORY_Y + 58));
        addDataSlots(data);
    }

    public int data(int i) {
        return data.get(i);
    }

    public SoulCoreBlockEntity.Status status() {
        return SoulCoreBlockEntity.Status.values()[data.get(4)];
    }

    public SoulCoreBlockEntity.LinkStatus linkStatus() {
        return SoulCoreBlockEntity.LinkStatus.values()[data.get(5)];
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int core = SoulCoreBlockEntity.SLOTS;
        if (index < core ? !moveItemStackTo(stack, core, slots.size(), true) : !moveItemStackTo(stack, 0, core, false)) return ItemStack.EMPTY;
        slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return core != null && !core.isRemoved()
                && Vehicles.distanceToSqr(player.level(), player.position(), Vec3.atCenterOf(core.getBlockPos())) <= 64;
    }

    private static final class CoreSlot extends SlotItemHandler {
        private final IItemHandler items;
        private final int slot;

        CoreSlot(IItemHandler items, int slot, int x, int y) {
            super(items, slot, x, y);
            this.items = items;
            this.slot = slot;
        }

        /** The slots of an Inventory Upgrade that was taken out stay until they are empty. */
        @Override
        public boolean isActive() {
            return SoulCoreBlockEntity.isOpen(items, slot) || hasItem();
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return SoulCoreBlockEntity.accepts(items, slot, stack);
        }

        @Override
        public int getMaxStackSize() {
            return SoulCoreBlockEntity.isFuel(slot) ? super.getMaxStackSize() : 1;
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return SoulCoreBlockEntity.isFuel(slot) ? super.getMaxStackSize(stack) : 1;
        }
    }
}
