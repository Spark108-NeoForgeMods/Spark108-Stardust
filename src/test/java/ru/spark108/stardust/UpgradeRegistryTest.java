package ru.spark108.stardust;

import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;

import static org.junit.Assert.*;

public class UpgradeRegistryTest {
    @Test
    public void mechanismsChooseTheirOwnUpgradesInRegistrationOrder() {
        UpgradeRegistry first = new UpgradeRegistry(1, 2).register(UpgradeItem.STORAGE, UpgradeItem.CAVE);
        UpgradeRegistry second = new UpgradeRegistry(0, 1).register(UpgradeItem.CAVE);
        first.register(UpgradeItem.CAVE);
        assertEquals(Arrays.asList(UpgradeItem.STORAGE, UpgradeItem.CAVE), new ArrayList<>(first.supportedUpgrades()));
        assertTrue(second.supports(UpgradeItem.CAVE));
        assertFalse(second.supports(UpgradeItem.STORAGE));

        InventoryBasic inventory = new InventoryBasic("test", false, 4);
        UpgradeSlot slot = new UpgradeSlot(inventory, first, 1, 0, 0);
        assertTrue(slot.isItemValid(new ItemStack(UpgradeItem.STORAGE)));
        assertFalse(slot.isItemValid(new ItemStack(UpgradeItem.ACCELERATOR)));
        assertFalse(slot.isItemValid(new ItemStack(new Item())));
        assertFalse(slot.isItemValid(new ItemStack(UpgradeItem.STORAGE, 4)));
        assertFalse(first.canInstall(inventory, 0, new ItemStack(UpgradeItem.CAVE)));
        assertFalse(first.canInstall(inventory, 3, new ItemStack(UpgradeItem.CAVE)));
    }

    @Test
    public void marksTrackOnlyThisMachinesUpgradeSlots() {
        UpgradeRegistry registry = new UpgradeRegistry(0, 2).register(UpgradeItem.STORAGE);
        InventoryBasic inventory = new InventoryBasic("test", false, 3);
        UpgradeSlot empty = new UpgradeSlot(inventory, registry, 0, 0, 0);
        InventoryBasic another = new InventoryBasic("other", false, 3);
        inventory.setInventorySlotContents(2, new ItemStack(UpgradeItem.STORAGE));
        assertEquals(0, registry.count(inventory, UpgradeItem.STORAGE));
        inventory.setInventorySlotContents(1, new ItemStack(UpgradeItem.STORAGE, 2));
        assertEquals(2, registry.count(inventory, UpgradeItem.STORAGE));
        assertEquals(0, registry.count(another, UpgradeItem.STORAGE));
        assertFalse(empty.isItemValid(new ItemStack(UpgradeItem.STORAGE)));
        inventory.decrStackSize(1, 1);
        assertEquals(1, registry.count(inventory, UpgradeItem.STORAGE));
        inventory.decrStackSize(1, 1);
        assertEquals(0, registry.count(inventory, UpgradeItem.STORAGE));
        assertTrue(empty.isItemValid(new ItemStack(UpgradeItem.STORAGE)));
    }

    @Test
    public void collectorRejectsUnregisteredUpgrades() {
        CollectorTile tile = new CollectorTile();
        UpgradeItem other = new UpgradeFactory().create("other", 1);
        assertFalse(tile.isItemValidForSlot(0, new ItemStack(other)));
        assertEquals(6, CollectorTile.UPGRADES.supportedUpgrades().size());
        for (UpgradeItem upgrade : CollectorTile.UPGRADES.supportedUpgrades()) {
            assertTrue(tile.isItemValidForSlot(0, new ItemStack(upgrade)));
        }
    }
}
