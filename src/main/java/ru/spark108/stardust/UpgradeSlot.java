package ru.spark108.stardust;

import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

public final class UpgradeSlot extends Slot {
    private final UpgradeRegistry registry;

    public UpgradeSlot(IInventory inventory, UpgradeRegistry registry, int index, int x, int y) {
        super(inventory, index, x, y);
        this.registry = registry;
    }

    @Override
    public boolean isItemValid(ItemStack stack) {
        return registry.canInstall(inventory, getSlotIndex(), stack);
    }
}
