package ru.spark108.stardust;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** У каждого типа механизма свой реестр. Состояние берётся из инвентаря конкретного блока. */
public final class UpgradeRegistry {
    private final int firstSlot;
    private final int endSlot;
    private final Set<UpgradeItem> supported = new LinkedHashSet<>();
    private final Set<UpgradeItem> view = Collections.unmodifiableSet(supported);

    public UpgradeRegistry(int firstSlot, int slotCount) {
        this.firstSlot = firstSlot;
        this.endSlot = firstSlot + slotCount;
    }

    public UpgradeRegistry register(UpgradeItem... upgrades) {
        Collections.addAll(supported, upgrades);
        return this;
    }

    public Set<UpgradeItem> supportedUpgrades() {
        return view;
    }

    public boolean supports(Item item) {
        return supported.contains(item);
    }

    public boolean canInstall(IInventory inventory, int slot, ItemStack stack) {
        if (slot < firstSlot || slot >= endSlot || stack == null || !supports(stack.getItem())
                || stack.stackSize <= 0 || stack.stackSize > stack.getMaxStackSize()) {
            return false;
        }
        for (int i = firstSlot; i < endSlot; i++) {
            ItemStack installed = inventory.getStackInSlot(i);
            if (i != slot && installed != null && installed.getItem() == stack.getItem()) {
                return false;
            }
        }
        return true;
    }

    public int count(IInventory inventory, UpgradeItem upgrade) {
        if (!supports(upgrade)) {
            return 0;
        }
        for (int i = firstSlot; i < endSlot; i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (stack != null && stack.getItem() == upgrade) {
                return Math.min(stack.stackSize, stack.getMaxStackSize());
            }
        }
        return 0;
    }
}
