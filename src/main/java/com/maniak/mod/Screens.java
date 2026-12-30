package com.maniak.mod;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

import java.io.IOException;

public class Screens {
    /** Admin panel. */
    public static class Panel extends GuiScreen {
        private static final String[] LABELS = {"reset", "loot", "revive", "resetwins", "botadd", "botremove",
                "lobby", "resetkeep"};
        private static final int[] ACTIONS = {PacketAction.RESET, PacketAction.REFRESH_LOOT, PacketAction.REVIVE,
                PacketAction.RESET_WINS, PacketAction.BOT_ADD, PacketAction.BOT_REMOVE,
                PacketAction.LOBBY, PacketAction.RESET_KEEP};

        @Override
        public void initGui() {
            for (int i = 0; i < LABELS.length; i++) {
                GuiButton b = new GuiButton(i, width / 2 - 152 + (i % 2) * 154, height / 2 - 36 + (i / 2) * 22, 150, 20,
                        I18n.format("maniak.panel." + LABELS[i]));
                b.enabled = mc.player.isCreative();
                buttonList.add(b);
            }
            buttonList.add(new GuiButton(30, width / 2 - 152, height / 2 + 56, 150, 20, I18n.format("maniak.wins.title")));
            buttonList.add(new GuiButton(31, width / 2 + 2, height / 2 + 56, 150, 20, I18n.format("gui.done")));
        }

        @Override
        protected void actionPerformed(GuiButton button) throws IOException {
            if (button.id < ACTIONS.length) ManiakMod.net.sendToServer(new PacketAction(ACTIONS[button.id], 0));
            else if (button.id == 30) mc.displayGuiScreen(new Wins());
            else mc.displayGuiScreen(null);
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partial) {
            drawDefaultBackground();
            int x = width / 2 - 160, y = height / 2 - 86;
            drawRect(x, y, x + 320, y + 168, 0xFF000000);
            drawRect(x + 1, y + 1, x + 319, y + 167, 0xFFC6C6C6);
            fontRenderer.drawString(I18n.format("maniak.panel.title"), x + 8, y + 8, 0x404040);
            PacketState s = ClientProxy.state;
            fontRenderer.drawString(I18n.format("maniak.hud.generators", s.genDone, s.genTotal), x + 8, y + 22, 0x404040);
            fontRenderer.drawString(I18n.format("maniak.hud.computers", s.pcDone, s.pcTotal), x + 8, y + 34, 0x404040);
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
                int rowY = y + 22 + i * 16;
                drawRect(x + 4, rowY, x + 196, rowY + 14, i % 2 == 0 ? 0x40FFFFFF : 0x20FFFFFF);
                fontRenderer.drawStringWithShadow((i + 1) + ". " + w[0], x + 8, rowY + 3, i == 0 ? 0xFFD700 : 0xFFFFFF);
                fontRenderer.drawStringWithShadow(w[1], x + 192 - fontRenderer.getStringWidth(w[1]), rowY + 3, 0x55FF55);
            }
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }
}
