package com.maniak.mod;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Slot;

public class GuiBot extends GuiContainer {
    private final ContainerBot bot;

    public GuiBot(EntityPlayer player, EntityBot entity) {
        super(new ContainerBot(player, entity));
        bot = (ContainerBot) inventorySlots;
        ySize = 158;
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
        drawRect(x, y, x + xSize, y + ySize, 0xD0101014);
        drawRect(x, y, x + xSize, y + 18, 0xFF2E9E3A);
        fontRenderer.drawStringWithShadow(bot.bot.getName(), x + 8, y + 5, 0xFFFFFF);
        PacketState.Entry me = ClientProxy.state.entry(bot.bot.getName());
        if (me != null) {
            for (int i = 0; i < ManiakConfig.lives; i++) {
                Hud.heart(x + xSize - 12 * (ManiakConfig.lives - i) - 4, y + 5, !me.dead && i < me.lives);
            }
        }
        fontRenderer.drawStringWithShadow(I18n.format("maniak.bot.hint"), x + 8, y + 23, 0xAAAAAA);
        for (int i = 0; i < inventorySlots.inventorySlots.size(); i++) {
            Slot slot = inventorySlots.inventorySlots.get(i);
            drawRect(x + slot.xPos - 1, y + slot.yPos - 1, x + slot.xPos + 17, y + slot.yPos + 17, 0xFF3A3A40);
            drawRect(x + slot.xPos, y + slot.yPos, x + slot.xPos + 16, y + slot.yPos + 16, 0xFF18181C);
        }
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        for (int i = 0; i < EntityBot.SLOTS; i++) {
            if (bot.timers[i] <= 0) continue;
            String left = Integer.toString((EntityBot.DELAY - bot.timers[i] + 19) / 20);
            fontRenderer.drawStringWithShadow(left, 8 + i * 18 + 8 - fontRenderer.getStringWidth(left) / 2, 60, 0xFFD040);
        }
    }
}
