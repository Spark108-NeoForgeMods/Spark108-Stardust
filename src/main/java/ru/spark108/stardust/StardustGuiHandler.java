package ru.spark108.stardust;

import cpw.mods.fml.common.network.IGuiHandler;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import ru.spark108.stardust.client.CollectorGui;

final class StardustGuiHandler implements IGuiHandler {
    static final int COLLECTOR = 0;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return createContainer(id, player, world, x, y, z);
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        CollectorContainer container = createContainer(id, player, world, x, y, z);
        return container == null ? null : new CollectorGui(container);
    }

    private CollectorContainer createContainer(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id != COLLECTOR) {
            return null;
        }
        TileEntity tile = world.getTileEntity(x, y, z);
        if (!(tile instanceof CollectorTile)) {
            return null;
        }
        return new CollectorContainer(player.inventory, (CollectorTile) tile);
    }
}
