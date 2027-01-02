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
            buttonList.add(new Ui.Button(i, guiLeft + 90 + i * 61, guiTop + 134, 58, 20,
                    I18n.format("maniak.inventory." + labels[i])));
        }
        PacketState.Entry me = ClientProxy.state.entry(mc.player.getName());
        if (me != null && me.team == 0) {
            buttonList.add(new Ui.Button(3, guiLeft, guiTop + 160, 86, 20, I18n.format("maniak.inventory.skin")));
        }
    }

    @Override
    protected void actionPerformed(GuiButton b) throws IOException {
        if (b.id == 3) ManiakMod.net.sendToServer(new PacketAction(PacketAction.SKIN, 0));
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
        drawRect(0, 0, width, height, 0x70000000);
        super.drawScreen(mouseX, mouseY, partial);
        renderHoveredToolTip(mouseX, mouseY);
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partial, int mouseX, int mouseY) {
        int x = guiLeft, y = guiTop;
        // still see-through, as asked, but framed in metal
        drawRect(x, y, x + 86, y + ySize, 0x90060608);
        drawRect(x + 90, y, x + xSize, y + 130, 0x90060608);
        Ui.header(fontRenderer, x, y - 14, 86, Ui.RED, "");
        Ui.header(fontRenderer, x + 90, y - 14, xSize - 90, Ui.RED, I18n.format("maniak.inventory.title"));
        Ui.stripes(x, y + ySize, 86, 3);
        Ui.stripes(x + 90, y + 130, xSize - 90, 3);
        Ui.glow(x + 43, y + 112, 40, 0xC02018, 0.5F);
        Hud.center(fontRenderer, mc.player.getName(), x + 43, y + 122, 0xFFFFFF);
        String money = I18n.format("maniak.hud.coins", ClientProxy.state.balance);
        fontRenderer.drawStringWithShadow(money, x + xSize - 8 - fontRenderer.getStringWidth(money), y + 9, 0x55FFFF);
        for (int i = 9; i <= 45; i++) {
            Slot slot = inventorySlots.inventorySlots.get(i);
            Ui.slot(x + slot.xPos, y + slot.yPos);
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
