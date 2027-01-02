package com.maniak.mod;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

import java.io.IOException;

/** Lobby window. Click a name (admin) to make that player the maniac. */
public class GuiLobby extends GuiScreen {
    static PacketLobby state = new PacketLobby();
    private static final int ROWS = 8;
    private int page;

    private int left() {
        return width / 2 - 130;
    }

    private int top() {
        return height / 2 - 128;
    }

    @Override
    public void initGui() {
        buttonList.clear();
        int x = left(), y = top();
        buttonList.add(new Ui.Button(0, x + 8, y + 182, 120, 20, ""));
        buttonList.add(new Ui.Button(1, x + 132, y + 182, 120, 20, I18n.format("maniak.lobby.random")));
        buttonList.add(new Ui.Button(2, x + 132, y + 158, 120, 20, I18n.format("maniak.lobby.cancel")));
        buttonList.add(new Ui.Button(3, x + 8, y + 158, 120, 20, "< >"));
        buttonList.add(new Ui.Button(4, x + 8, y + 206, 244, 20, ""));
        if (mc.player.isCreative()) {
            buttonList.add(new Ui.Button(5, x + 8, y + 236, 244, 20, I18n.format("maniak.lobby.kit")));
        }
    }

    private boolean iAmReady() {
        int i = state.names.indexOf(mc.player.getName());
        return i >= 0 && state.ready.get(i);
    }

    @Override
    protected void actionPerformed(GuiButton b) throws IOException {
        if (b.id == 0) ManiakMod.net.sendToServer(new PacketAction(PacketAction.LOBBY_READY, 0));
        if (b.id == 1) ManiakMod.net.sendToServer(new PacketAction(PacketAction.LOBBY_MANIAC, -1));
        if (b.id == 2) ManiakMod.net.sendToServer(new PacketAction(PacketAction.LOBBY_CANCEL, 0));
        if (b.id == 4) ManiakMod.net.sendToServer(new PacketAction(PacketAction.LOBBY_WANT, 0));
        if (b.id == 5) ManiakMod.net.sendToServer(new PacketAction(PacketAction.KIT, 0));
        if (b.id == 3) page = (page + 1) % Math.max(1, (state.names.size() + ROWS - 1) / ROWS);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        int row = (mouseY - top() - 36) / 15;
        int i = page * ROWS + row;
        if (mouseX >= left() + 8 && mouseX < left() + 252 && mouseY >= top() + 36 && row < ROWS && i < state.names.size()) {
            ManiakMod.net.sendToServer(new PacketAction(PacketAction.LOBBY_MANIAC, i));
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        Ui.dim(width, height);
        int x = left(), y = top();
        Ui.window(fontRenderer, x, y, 260, mc.player.isCreative() ? 260 : 234, Ui.RED, I18n.format("maniak.lobby.title"));
        Ui.inset(x + 4, y + 33, 252, ROWS * 15 + 5);
        fontRenderer.drawStringWithShadow(I18n.format("maniak.lobby.hint"), x + 8, y + 23, 0x999999);
        int count = 0;
        for (boolean r : state.ready) if (r) count++;
        for (int row = 0; row < ROWS && page * ROWS + row < state.names.size(); row++) {
            int i = page * ROWS + row;
            String name = state.names.get(i);
            boolean killer = name.equals(state.maniac);
            int rowY = y + 36 + row * 15;
            if (killer) Ui.glow(x + 130, rowY + 7, 140, 0xFF2010, 0.18F);
            Ui.row(x + 8, rowY, 244, 14, killer ? 0x8B1010 : 0x2A2C38);
            fontRenderer.drawStringWithShadow(killer ? "\u2620 " + name : state.wants.get(i) ? "\u2605 " + name : name, x + 12, rowY + 3, 0xFFFFFF);
            String mark = I18n.format(state.ready.get(i) ? "maniak.lobby.ready" : "maniak.lobby.waiting");
            fontRenderer.drawStringWithShadow(mark, x + 248 - fontRenderer.getStringWidth(mark), rowY + 3,
                    state.ready.get(i) ? 0x55FF55 : 0xAAAAAA);
        }
        buttonList.get(0).displayString = I18n.format(iAmReady() ? "maniak.lobby.unready" : "maniak.lobby.press",
                count, state.names.size());
        int me = state.names.indexOf(mc.player.getName());
        buttonList.get(4).displayString = I18n.format(me >= 0 && state.wants.get(me)
                ? "maniak.lobby.unwant" : "maniak.lobby.want");
        super.drawScreen(mouseX, mouseY, partial);
        Ui.bar(x + 8, y + 229, 244, 2, state.names.isEmpty() ? 0 : count / (float) state.names.size(), 0x30C050);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
