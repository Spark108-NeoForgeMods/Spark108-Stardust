package ru.spark108.stardust;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;

public final class CollectorContainer extends Container {
    private static final int PLAYER_START = CollectorTile.UPGRADE_SLOTS + CollectorTile.OUTPUT_SLOTS;
    private static final int HOTBAR_START = PLAYER_START + 27;

    private static final int PROGRESS = 0;
    private static final int EFFICIENCY = 1;
    private static final int REMAINING_LOW = 2;
    private static final int NEXT_DUST = 3;
    private static final int STOP_REASONS = 4;
    private static final int ACTIVE_OUTPUT_SLOTS = 5;
    private static final int REMAINING_HIGH = 6;

    private final CollectorTile tile;
    private final int[] properties = new int[7];

    public CollectorContainer(InventoryPlayer inventory, CollectorTile tile) {
        this.tile = tile;
        syncProperties();
        tile.openInventory();

        for (int i = 0; i < CollectorTile.UPGRADE_SLOTS; i++) {
            addSlotToContainer(new UpgradeSlot(tile, CollectorTile.UPGRADES, i, 35 + 18 * i, 9));
        }
        for (int i = 0; i < CollectorTile.OUTPUT_SLOTS; i++) {
            int slot = CollectorTile.UPGRADE_SLOTS + i;
            addSlotToContainer(new Slot(tile, slot, 8 + i % 9 * 18, 35 + i / 9 * 18) {
                @Override
                public boolean isItemValid(ItemStack stack) {
                    return false;
                }

                @Override
                @SideOnly(Side.CLIENT)
                public boolean func_111238_b() {
                    return getHasStack() || getSlotIndex() < CollectorTile.UPGRADE_SLOTS + properties[ACTIVE_OUTPUT_SLOTS];
                }
            });
        }

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                int index = 9 + row * 9 + column;
                addSlotToContainer(new Slot(inventory, index, 8 + column * 18, 103 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlotToContainer(new Slot(inventory, column, 8 + column * 18, 161));
        }
    }

    @Override
    public void addCraftingToCrafters(ICrafting listener) {
        super.addCraftingToCrafters(listener);
        for (int id = 0; id < properties.length; id++) {
            listener.sendProgressBarUpdate(this, id, properties[id]);
        }
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (!crafters.isEmpty()) {
            syncProperties();
        }
    }

    private void syncProperties() {
        sync(PROGRESS, tile.getProgressPercent());
        sync(EFFICIENCY, tile.getEfficiencyTenthsPercent());
        // В 1.7.10 свойство передаётся как short. Длинные циклы могут занять больше 3276,7 с.
        int remaining = tile.getRemainingTenths();
        sync(REMAINING_LOW, remaining & 0xffff);
        sync(REMAINING_HIGH, remaining >>> 16);
        sync(NEXT_DUST, tile.getNextDust());
        sync(STOP_REASONS, tile.getStopReasons());
        sync(ACTIVE_OUTPUT_SLOTS, tile.getActiveOutputSlots());
    }

    private void sync(int id, int value) {
        if (properties[id] == value) {
            return;
        }
        properties[id] = value;
        for (Object listener : crafters) {
            ((ICrafting) listener).sendProgressBarUpdate(this, id, value);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void updateProgressBar(int id, int value) {
        if (id >= 0 && id < properties.length) {
            properties[id] = id == PROGRESS ? MathHelper.clamp_int(value, 0, 100) : value;
        }
    }

    public CollectorTile getTile() {
        return tile;
    }

    public int getProgressPercent() {
        return properties[PROGRESS];
    }

    public double getEfficiencyPercent() {
        return properties[EFFICIENCY] / 10.0;
    }

    public double getRemainingSeconds() {
        int remaining = (properties[REMAINING_HIGH] << 16) | (properties[REMAINING_LOW] & 0xffff);
        return remaining / 10.0;
    }

    public int getNextDust() {
        return properties[NEXT_DUST];
    }

    public int getStopReasons() {
        return properties[STOP_REASONS];
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return tile.isUseableByPlayer(player);
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        tile.closeInventory();
    }

    @Override
    public boolean canDragIntoSlot(Slot slot) {
        return slot.inventory != tile;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = getSlot(index);
        if (!slot.getHasStack()) {
            return null;
        }

        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        boolean moved;
        if (index < PLAYER_START) {
            moved = mergeItemStack(stack, PLAYER_START, inventorySlots.size(), true);
        } else if (CollectorTile.UPGRADES.supports(stack.getItem())) {
            moved = installUpgrade(stack);
        } else if (index < HOTBAR_START) {
            moved = mergeItemStack(stack, HOTBAR_START, inventorySlots.size(), false);
        } else {
            moved = mergeItemStack(stack, PLAYER_START, HOTBAR_START, false);
        }
        if (!moved) {
            return null;
        }

        if (stack.stackSize == 0) {
            slot.putStack(null);
        } else {
            slot.onSlotChanged();
        }
        return original;
    }

    private boolean installUpgrade(ItemStack stack) {
        // В 1.7.10 mergeItemStack не проверяет ограничения слотов и может разбить стопку.
        for (int i = 0; i < CollectorTile.UPGRADE_SLOTS; i++) {
            Slot target = getSlot(i);
            if (target.isItemValid(stack) && (!target.getHasStack() || target.getStack().isItemEqual(stack))) {
                return mergeItemStack(stack, i, i + 1, false);
            }
        }
        return false;
    }
}
