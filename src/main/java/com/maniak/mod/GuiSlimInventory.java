package com.maniak.mod;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;

import java.io.IOException;
import java.util.List;

/**
 * Dark see-through inventory without crafting and armour. It keeps the player's own container, so
 * clicks work as usual; only the slot positions are moved while it is open.
 */
public class GuiSlimInventory extends GuiContainer {
    private final int[] oldX, oldY;

    public GuiSlimInventory(EntityPlayer player) {
        super(player.inventoryContainer);
        List<Slot> slots = inventorySlots.inventorySlots;
        oldX = new int[slots.size()];
        oldY = new int[slots.size()];
        xSize = 270;
        ySize = 156;
        for (int i = 0; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            oldX[i] = slot.xPos;
            oldY[i] = slot.yPos;
            if (i >= 9 && i < 36) {
                slot.xPos = 98 + (i - 9) % 9 * 18;
                slot.yPos = 24 + (i - 9) / 9 * 18;
            } else if (i >= 36 && i < 45) {
                slot.xPos = 98 + (i - 36) * 18;
                slot.yPos = 88;
            } else if (i == 45) {
                slot.xPos = 98;
                slot.yPos = 109;
            } else {
                slot.xPos = slot.yPos = -2000; // crafting and armour
            }
        }
    }

    @Override
    public void initGui() {
        super.initGui();
        String[] labels = {"shop", "wardrobe", "lobby"};
        for (int i = 0; i < labels.length; i++) {
            buttonList.add(new GuiButton(i, guiLeft + 90 + i * 61, guiTop + 134, 58, 20,
                    I18n.format("maniak.inventory." + labels[i])));
        }
    }

    @Override
    protected void actionPerformed(GuiButton b) throws IOException {
        if (b.id == 0) mc.displayGuiScreen(new ShopScreens.Store());
        if (b.id == 1) mc.displayGuiScreen(new ShopScreens.Wardrobe());
        if (b.id == 2) ManiakMod.net.sendToServer(new PacketAction(PacketAction.LOBBY, 0));
    }

    @Override
    public void onGuiClosed() {
        List<Slot> slots = inventorySlots.inventorySlots;
        for (int i = 0; i < oldX.length && i < slots.size(); i++) {
            slots.get(i).xPos = oldX[i];
            slots.get(i).yPos = oldY[i];
        }
        super.onGuiClosed();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        drawRect(0, 0, width, height, 0x60000000);
        super.drawScreen(mouseX, mouseY, partial);
        renderHoveredToolTip(mouseX, mouseY);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mouseX, int mouseY) {
        int x = guiLeft, y = guiTop;
        drawRect(x, y, x + 86, y + ySize, 0xB0000000);
        drawRect(x + 90, y, x + xSize, y + 130, 0xB0000000);
        drawRect(x, y, x + 86, y + 2, 0xFFB01818);
        drawRect(x + 90, y, x + xSize, y + 2, 0xFFB01818);
        Hud.center(fontRenderer, mc.player.getName(), x + 43, y + 122, 0xFFFFFF);
        String money = I18n.format("maniak.hud.coins", ClientProxy.state.balance);
        fontRenderer.drawStringWithShadow(money, x + xSize - 8 - fontRenderer.getStringWidth(money), y + 9, 0x55FFFF);
        fontRenderer.drawStringWithShadow(I18n.format("maniak.inventory.title"), x + 98, y + 9, 0xCCCCCC);
        for (int i = 9; i <= 45; i++) {
            Slot slot = inventorySlots.inventorySlots.get(i);
            drawRect(x + slot.xPos - 1, y + slot.yPos - 1, x + slot.xPos + 17, y + slot.yPos + 17, 0xFF3A3A40);
            drawRect(x + slot.xPos, y + slot.yPos, x + slot.xPos + 16, y + slot.yPos + 16, 0xE0101014);
        }
        PacketState.Entry me = ClientProxy.state.entry(mc.player.getName());
        if (me != null && me.team == 1) {
            for (int i = 0; i < ManiakConfig.lives; i++) {
                Hud.heart(x + 43 - ManiakConfig.lives * 6 + i * 12, y + 8, !me.dead && i < me.lives);
            }
        }
        GlStateManager.color(1, 1, 1, 1);
        GuiInventory.drawEntityOnScreen(x + 43, y + 112, 42, x + 43 - mouseX, y + 50 - mouseY, mc.player);
    }
}
