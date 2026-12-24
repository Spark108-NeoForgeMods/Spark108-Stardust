package ru.spark108.stardust;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.Constants;

import java.util.Arrays;
import java.util.stream.IntStream;

public final class CollectorTile extends TileEntity implements ISidedInventory {
    public static final int UPGRADE_SLOTS = 6;
    public static final UpgradeRegistry UPGRADES = new UpgradeRegistry(0, UPGRADE_SLOTS).register(
            UpgradeItem.CAVE, UpgradeItem.ALL_WEATHER, UpgradeItem.BLACK_HOLE,
            UpgradeItem.STORAGE, UpgradeItem.EJECTOR, UpgradeItem.ACCELERATOR);
    public static final int OUTPUT_SLOTS = 27;
    public static final int NO_SKY = 1;
    public static final int BAD_WEATHER = 2;
    public static final int NO_SPACE = 4;
    private static final int[] NO_SLOTS = new int[0];
    private static final int[] OUTPUT_INDICES =
            IntStream.range(UPGRADE_SLOTS, UPGRADE_SLOTS + OUTPUT_SLOTS).toArray();

    private final ItemStack[] inventory = new ItemStack[UPGRADE_SLOTS + OUTPUT_SLOTS];
    private final CollectorCycle cycle = new CollectorCycle();
    private double efficiency;
    private int nextDust;
    private int stopReasons;

    @Override
    public void updateEntity() {
        if (worldObj.isRemote) {
            return;
        }

        int end = UPGRADE_SLOTS + getActiveOutputSlots();
        int previous = getProgressPercent();
        int space = availableSpace(end);
        int blackHoles = count(UpgradeItem.BLACK_HOLE);
        updateEfficiency();
        int produced = cycle.advance(System.nanoTime(), efficiency, blackHoles, space);
        nextDust = CollectorCycle.nextBatch(blackHoles);
        if (space - produced < nextDust) {
            stopReasons |= NO_SPACE;
            efficiency = 0;
        }
        if (produced > 0) {
            storeDust(produced, end);
            markDirty();
        } else if (previous != getProgressPercent()) {
            worldObj.markTileEntityChunkModified(xCoord, yCoord, zCoord, this);
        }
    }

    private void updateEfficiency() {
        CollectorConfig config = CollectorConfig.current();
        stopReasons = 0;
        double speed = CollectorCycle.baseSpeed(yCoord, worldObj.getWorldTime(), count(UpgradeItem.ACCELERATOR));
        if (worldObj.provider.hasNoSky || !worldObj.canBlockSeeTheSky(xCoord, yCoord + 1, zCoord)) {
            if (count(UpgradeItem.CAVE) < config.caveUpgradesRequired) {
                stopReasons |= NO_SKY;
            }
            speed *= config.caveMultiplier;
        }
        if (worldObj.isRaining()) {
            if (count(UpgradeItem.ALL_WEATHER) < config.allWeatherUpgradesRequired) {
                stopReasons |= BAD_WEATHER;
            }
            speed *= worldObj.isThundering() ? config.thunderMultiplier : config.rainMultiplier;
        }
        efficiency = stopReasons == 0 ? speed : 0;
    }

    int getEfficiencyTenthsPercent() {
        return (int) Math.round(efficiency * 1000);
    }

    int getRemainingTenths() {
        return cycle.remainingTenths(efficiency);
    }

    int getNextDust() {
        return nextDust;
    }

    int getStopReasons() {
        return stopReasons;
    }

    private int count(UpgradeItem upgrade) {
        return UPGRADES.count(this, upgrade);
    }

    public int getProgressPercent() {
        return cycle.progressPercent();
    }

    int getActiveOutputSlots() {
        CollectorConfig config = CollectorConfig.current();
        int slots = config.storageSlotsPerUpgrade * count(UpgradeItem.STORAGE);
        return Math.min(OUTPUT_SLOTS, Math.max(config.baseOutputSlots, slots));
    }

    public boolean isOutputUnlocked(int slot) {
        return slot >= UPGRADE_SLOTS && slot < inventory.length
                && (inventory[slot] != null || slot < UPGRADE_SLOTS + getActiveOutputSlots());
    }

    private int spaceInSlot(int slot) {
        ItemStack stack = inventory[slot];
        if (stack == null) {
            return getInventoryStackLimit();
        }
        if (stack.getItem() != StardustMod.stardust || stack.hasTagCompound() || stack.getItemDamage() != 0) {
            return 0;
        }
        return Math.max(0, stack.getMaxStackSize() - stack.stackSize);
    }

    private int availableSpace(int end) {
        int space = 0;
        for (int i = UPGRADE_SLOTS; i < end; i++) {
            space += spaceInSlot(i);
        }
        return space;
    }

    private void storeDust(int amount, int end) {
        for (int i = UPGRADE_SLOTS; i < end && amount > 0; i++) {
            int added = Math.min(amount, spaceInSlot(i));
            if (added == 0) {
                continue;
            }
            if (inventory[i] == null) {
                inventory[i] = new ItemStack(StardustMod.stardust, added);
            } else {
                inventory[i].stackSize += added;
            }
            amount -= added;
        }
    }

    @Override
    public void onChunkUnload() {
        cycle.resetClock();
        super.onChunkUnload();
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        cycle.readFromNBT(tag);
        Arrays.fill(inventory, null);
        // В первых сохранениях сразу после пяти улучшений начинался ряд продукции.
        int savedUpgrades = tag.hasKey("UpgradeSlots") ? tag.getInteger("UpgradeSlots") : 5;
        NBTTagList items = tag.getTagList("Items", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound item = items.getCompoundTagAt(i);
            int slot = item.getByte("Slot") & 255;
            if (slot >= savedUpgrades) {
                slot += UPGRADE_SLOTS - savedUpgrades;
            }
            if (slot < inventory.length) {
                inventory[slot] = ItemStack.loadItemStackFromNBT(item);
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        cycle.writeToNBT(tag);
        tag.setInteger("UpgradeSlots", UPGRADE_SLOTS);
        NBTTagList items = new NBTTagList();
        for (int i = 0; i < inventory.length; i++) {
            if (inventory[i] != null) {
                NBTTagCompound item = new NBTTagCompound();
                item.setByte("Slot", (byte) i);
                inventory[i].writeToNBT(item);
                items.appendTag(item);
            }
        }
        tag.setTag("Items", items);
    }

    @Override
    public int getSizeInventory() {
        return inventory.length;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return inventory[slot];
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        ItemStack stack = inventory[slot];
        if (stack == null || amount <= 0) {
            return null;
        }
        ItemStack removed = stack.stackSize <= amount ? getStackInSlotOnClosing(slot) : stack.splitStack(amount);
        markDirty();
        return removed;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        ItemStack stack = inventory[slot];
        inventory[slot] = null;
        return stack;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        inventory[slot] = stack;
        markDirty();
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return UPGRADES.canInstall(this, slot, stack);
    }

    private boolean allowsExtraction() {
        return count(UpgradeItem.EJECTOR) >= CollectorConfig.current().ejectorUpgradesRequired;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return allowsExtraction() ? OUTPUT_INDICES : NO_SLOTS;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, int side) {
        return false;
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int side) {
        return isOutputUnlocked(slot) && allowsExtraction();
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return player.worldObj == worldObj && player.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) <= 64.0
                && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this;
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public String getInventoryName() {
        return "tile." + StardustMod.ID + "." + StardustCollectorBlock.ID + ".name";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return false;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}
}
