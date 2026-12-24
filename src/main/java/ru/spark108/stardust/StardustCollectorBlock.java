package ru.spark108.stardust;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

public class StardustCollectorBlock extends Block {
    public static final String ID = "stardust_collector";

    public StardustCollectorBlock() {
        super(Material.iron);
        setBlockName(StardustMod.ID + "." + ID);
        setBlockTextureName(StardustMod.ID + ":" + ID);
        setStepSound(soundTypeMetal);
        setHardness(3.5F);
    }

    @Override
    public boolean hasTileEntity(int metadata) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, int metadata) {
        return new CollectorTile();
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int metadata) {
        if (!world.isRemote && !world.restoringBlockSnapshots) {
            TileEntity tile = world.getTileEntity(x, y, z);
            if (tile instanceof CollectorTile) {
                CollectorTile collector = (CollectorTile) tile;
                for (int slot = 0; slot < collector.getSizeInventory(); slot++) {
                    ItemStack stack = collector.getStackInSlotOnClosing(slot);
                    if (stack != null) {
                        world.spawnEntityInWorld(new EntityItem(world, x + 0.5, y + 0.5, z + 0.5, stack));
                    }
                }
            }
        }
        super.breakBlock(world, x, y, z, block, metadata);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player,
                                    int side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            player.openGui(StardustMod.instance, StardustGuiHandler.COLLECTOR, world, x, y, z);
        }
        return true;
    }
}
