package ru.spark108.stardust.client;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import ru.spark108.stardust.StardustMod;
import ru.spark108.stardust.UpgradeItem;
import ru.spark108.stardust.UpgradeRegistry;

import java.util.ArrayList;
import java.util.List;

@SideOnly(Side.CLIENT)
public abstract class MachineGui extends GuiContainer {
    private static final String TOOLTIP = "gui." + StardustMod.ID + ".upgrades.";
    private static final int INFO_SIZE = 9;
    private final IInventory machine;
    private final UpgradeRegistry upgrades;
    private final int infoX;
    private final int infoY;

    protected MachineGui(Container container, IInventory machine, UpgradeRegistry upgrades, int infoX, int infoY) {
        super(container);
        this.machine = machine;
        this.upgrades = upgrades;
        this.infoX = infoX;
        this.infoY = infoY;
    }

    private boolean overInfo(int mouseX, int mouseY) {
        int x = mouseX - guiLeft - infoX;
        int y = mouseY - guiTop - infoY;
        return x >= 0 && x < INFO_SIZE && y >= 0 && y < INFO_SIZE && !upgrades.supportedUpgrades().isEmpty();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (overInfo(mouseX, mouseY)) {
            drawHoveringText(upgradeTooltip(), mouseX, mouseY, fontRendererObj);
        }
    }

    private List<String> upgradeTooltip() {
        List<String> lines = new ArrayList<>();
        lines.add(I18n.format(TOOLTIP + "title"));
        for (UpgradeItem upgrade : upgrades.supportedUpgrades()) {
            String name = I18n.format(upgrade.getUnlocalizedName() + ".name");
            String state = upgrades.count(machine, upgrade) > 0 ? "installed" : "available";
            lines.add(I18n.format(TOOLTIP + state, name));
        }
        return lines;
    }
}
