package com.maniak.mod;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

import java.io.IOException;

public class Screens {
    /** Admin panel. */
    public static class Panel extends GuiScreen {
        @Override
        public void initGui() {
            GuiButton reset = new GuiButton(1, width / 2 - 80, height / 2 - 14, 160, 20, I18n.format("maniak.panel.reset"));
            GuiButton wins = new GuiButton(2, width / 2 - 80, height / 2 + 10, 160, 20, I18n.format("maniak.panel.resetwins"));
            reset.enabled = wins.enabled = mc.player.isCreative();
            buttonList.add(reset);
            buttonList.add(wins);
            buttonList.add(new GuiButton(3, width / 2 - 80, height / 2 + 34, 160, 20, I18n.format("maniak.wins.title")));
            buttonList.add(new GuiButton(0, width / 2 - 80, height / 2 + 58, 160, 20, I18n.format("gui.done")));
        }

        @Override
        protected void actionPerformed(GuiButton button) throws IOException {
            if (button.id == 1) ManiakMod.net.sendToServer(new PacketAction(PacketAction.RESET, 0));
            else if (button.id == 2) ManiakMod.net.sendToServer(new PacketAction(PacketAction.RESET_WINS, 0));
            else if (button.id == 3) mc.displayGuiScreen(new Wins());
            else mc.displayGuiScreen(null);
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partial) {
            drawDefaultBackground();
            int x = width / 2 - 98, y = height / 2 - 68;
            drawRect(x, y, x + 196, y + 152, 0xFF000000);
            drawRect(x + 1, y + 1, x + 195, y + 151, 0xFFC6C6C6);
            fontRenderer.drawString(I18n.format("maniak.panel.title"), x + 8, y + 8, 0x404040);
            PacketState s = ClientProxy.state;
            fontRenderer.drawString(I18n.format("maniak.hud.generators", s.genDone, s.genTotal), x + 8, y + 24, 0x404040);
            fontRenderer.drawString(I18n.format("maniak.hud.computers", s.pcDone, s.pcTotal), x + 8, y + 37, 0x404040);
            super.drawScreen(mouseX, mouseY, partial);
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }

    /** Leaderboard of the "wins" objective. */
    public static class Wins extends GuiScreen {
        @Override
        public void drawScreen(int mouseX, int mouseY, float partial) {
            drawDefaultBackground();
            int x = width / 2 - 100, y = 30;
            int rows = Math.max(1, Math.min(ClientProxy.state.wins.size(), (height - 80) / 16));
            drawRect(x, y, x + 200, y + 26 + rows * 16, 0xF0101018);
            drawRect(x, y, x + 200, y + 18, 0xFF2A55CC);
            Hud.center(fontRenderer, I18n.format("maniak.wins.title"), width / 2, y + 5, 0xFFFFFF);
            for (int i = 0; i < Math.min(rows, ClientProxy.state.wins.size()); i++) {
                String[] w = ClientProxy.state.wins.get(ClientProxy.state.wins.size() - 1 - i).split("\n");
                int level = Math.max(0, Math.min(ManiakConfig.maxUpgradeLevel, Integer.parseInt(w[1])));
                int rowY = y + 22 + i * 16;
                drawRect(x + 4, rowY, x + 196, rowY + 14, i % 2 == 0 ? 0x40FFFFFF : 0x20FFFFFF);
                fontRenderer.drawStringWithShadow((i + 1) + ". " + w[0], x + 8, rowY + 3, i == 0 ? 0xFFD700 : 0xFFFFFF);
                String right = w[1] + "  " + I18n.format("maniak.wins.level", level);
                fontRenderer.drawStringWithShadow(right, x + 192 - fontRenderer.getStringWidth(right), rowY + 3, 0x55FF55);
            }
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }
}
