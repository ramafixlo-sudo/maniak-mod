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
                GuiButton b = new Ui.Button(i, width / 2 - 152 + (i % 2) * 154, height / 2 - 36 + (i / 2) * 22, 150, 20,
                        I18n.format("maniak.panel." + LABELS[i]));
                b.enabled = mc.player.isCreative();
                buttonList.add(b);
            }
            buttonList.add(new Ui.Button(30, width / 2 - 152, height / 2 + 56, 150, 20, I18n.format("maniak.wins.title")));
            buttonList.add(new Ui.Button(31, width / 2 + 2, height / 2 + 56, 150, 20, I18n.format("gui.done")));
        }

        @Override
        protected void actionPerformed(GuiButton button) throws IOException {
            if (button.id < ACTIONS.length) ManiakMod.net.sendToServer(new PacketAction(ACTIONS[button.id], 0));
            else if (button.id == 30) mc.displayGuiScreen(new Wins());
            else mc.displayGuiScreen(null);
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partial) {
            Ui.dim(width, height);
            int x = width / 2 - 160, y = height / 2 - 86;
            Ui.window(fontRenderer, x, y, 320, 168, Ui.RED, I18n.format("maniak.panel.title"));
            PacketState s = ClientProxy.state;
            line(x + 8, y + 21, I18n.format("maniak.hud.generators", s.genDone, s.genTotal), s.genDone, s.genTotal, 0xFFB000);
            line(x + 164, y + 21, I18n.format("maniak.hud.computers", s.pcDone, s.pcTotal), s.pcDone, s.pcTotal, 0x30C050);
            super.drawScreen(mouseX, mouseY, partial);
        }

        private void line(int x, int y, String label, int done, int total, int color) {
            fontRenderer.drawStringWithShadow(label, x, y, 0xDDDDE8);
            Ui.bar(x, y + 11, 148, 5, total == 0 ? 0 : done / (float) total, color);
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
            Ui.dim(width, height);
            int x = width / 2 - 100, y = 34;
            int rows = Math.max(1, Math.min(ClientProxy.state.wins.size(), (height - 84) / 16));
            Ui.window(fontRenderer, x, y, 200, 26 + rows * 16, Ui.BLUE, I18n.format("maniak.wins.title"));
            int[] medals = {0x9A7410, 0x6E7686, 0x7A4A28};
            for (int i = 0; i < Math.min(rows, ClientProxy.state.wins.size()); i++) {
                String[] w = ClientProxy.state.wins.get(ClientProxy.state.wins.size() - 1 - i).split("\n");
                int rowY = y + 22 + i * 16;
                Ui.row(x + 4, rowY, 192, 15, i < 3 ? medals[i] : 0x2A2C38);
                fontRenderer.drawStringWithShadow((i + 1) + ". " + w[0], x + 10, rowY + 4, 0xFFFFFF);
                fontRenderer.drawStringWithShadow(w[1], x + 190 - fontRenderer.getStringWidth(w[1]), rowY + 4, 0x66FF77);
            }
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }
}
