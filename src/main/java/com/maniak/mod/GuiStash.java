package com.maniak.mod;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;

/** The nine item lists of the creative player: what a loot spot drops and what the maniac starts with. */
public class GuiStash extends GuiContainer {
    private final String title;

    public GuiStash(EntityPlayer player, String title) {
        super(new ContainerChest(player.inventory, new InventoryBasic(title, false, 9), player));
        this.title = title;
        ySize = 133;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        Ui.dim(width, height);
        super.drawScreen(mouseX, mouseY, partial);
        renderHoveredToolTip(mouseX, mouseY);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mouseX, int mouseY) {
        Ui.window(fontRenderer, guiLeft, guiTop, xSize, ySize, title.contains("kit") ? Ui.RED : Ui.ORANGE,
                I18n.format(title));
        for (Slot slot : inventorySlots.inventorySlots) Ui.slot(guiLeft + slot.xPos, guiTop + slot.yPos);
    }
}
