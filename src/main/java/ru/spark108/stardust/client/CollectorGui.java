package ru.spark108.stardust.client;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.resources.I18n;
import net.minecraft.inventory.Slot;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;
import ru.spark108.stardust.CollectorContainer;
import ru.spark108.stardust.CollectorTile;
import ru.spark108.stardust.StardustMod;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

@SideOnly(Side.CLIENT)
public final class CollectorGui extends MachineGui {
    private static final ResourceLocation BACKGROUND =
            new ResourceLocation(StardustMod.ID, "textures/gui/stardust_collector.png");
    private static final int INFO_X = 149;
    private static final int INFO_Y = 13;
    private static final int PROGRESS_X = 8;
    private static final int PROGRESS_Y = 29;
    private static final int PROGRESS_WIDTH = 160;
    private static final int PROGRESS_HEIGHT = 2;
    private static final String TOOLTIP = "gui." + StardustMod.ID + ".collector.";
    private final DecimalFormat number = new DecimalFormat("0.#");
    private final CollectorContainer collector;

    public CollectorGui(CollectorContainer container) {
        super(container, container.getTile(), CollectorTile.UPGRADES, INFO_X, INFO_Y);
        collector = container;
        xSize = 176;
        ySize = 186;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        super.drawScreen(mouseX, mouseY, partialTicks);
        int x = mouseX - guiLeft - PROGRESS_X;
        int y = mouseY - guiTop - PROGRESS_Y;
        // Include the one-pixel frame around the fill.
        if (x >= -1 && x <= PROGRESS_WIDTH && y >= -1 && y <= PROGRESS_HEIGHT && collector.getNextDust() > 0) {
            drawHoveringText(progressTooltip(), mouseX, mouseY, fontRendererObj);
        }
    }

    private List<String> progressTooltip() {
        List<String> lines = new ArrayList<>();
        int reasons = collector.getStopReasons();
        lines.add(I18n.format(TOOLTIP + "efficiency", number.format(collector.getEfficiencyPercent())));
        if (reasons == 0) {
            lines.add(I18n.format(TOOLTIP + "remaining", number.format(collector.getRemainingSeconds())));
        } else {
            lines.add(I18n.format(TOOLTIP + "paused"));
        }
        lines.add(I18n.format(TOOLTIP + "yield", collector.getNextDust()));
        if ((reasons & CollectorTile.NO_SKY) != 0) {
            lines.add(I18n.format(TOOLTIP + "no_sky"));
        }
        if ((reasons & CollectorTile.BAD_WEATHER) != 0) {
            lines.add(I18n.format(TOOLTIP + "bad_weather"));
        }
        if ((reasons & CollectorTile.NO_SPACE) != 0) {
            lines.add(I18n.format(TOOLTIP + "no_space"));
        }
        return lines;
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(BACKGROUND);
        drawTexturedModalRect(guiLeft, guiTop, 0, 0, xSize, ySize);

        for (int i = 0; i < CollectorTile.OUTPUT_SLOTS; i++) {
            Slot slot = collector.getSlot(CollectorTile.UPGRADE_SLOTS + i);
            if (!slot.func_111238_b()) {
                drawTexturedModalRect(guiLeft + slot.xDisplayPosition - 1, guiTop + slot.yDisplayPosition - 1,
                        0, 188, 18, 18);
            }
        }

        int filledWidth = PROGRESS_WIDTH * collector.getProgressPercent() / 100;
        if (filledWidth > 0) {
            drawTexturedModalRect(guiLeft + PROGRESS_X, guiTop + PROGRESS_Y, 0, ySize, filledWidth, PROGRESS_HEIGHT);
        }
    }
}
