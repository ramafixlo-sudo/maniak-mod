package com.maniak.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import org.lwjgl.input.Keyboard;

import java.io.IOException;

/** Radio set with a keypad for the four digit code. */
public class GuiRadio extends GuiScreen {
    private String typed = "";

    @Override
    public void initGui() {
        buttonList.clear();
        int x = width / 2 - 49, y = height / 2 - 38;
        String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "C", "0", "OK"};
        for (int i = 0; i < keys.length; i++) {
            buttonList.add(new Ui.Button(i, x + i % 3 * 34, y + i / 3 * 24, 30, 20, keys[i]));
        }
    }

    private void press(String key) {
        if (key.equals("C")) {
            typed = "";
        } else if (key.equals("OK")) {
            if (typed.length() == 4) {
                ManiakMod.net.sendToServer(new PacketAction(PacketAction.RADIO, Integer.parseInt(typed)));
                mc.displayGuiScreen(null);
            }
        } else if (typed.length() < 4) {
            typed += key;
        }
    }

    @Override
    protected void actionPerformed(GuiButton b) throws IOException {
        press(b.displayString);
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (c >= '0' && c <= '9') press(String.valueOf(c));
        else if (key == Keyboard.KEY_BACK && !typed.isEmpty()) typed = typed.substring(0, typed.length() - 1);
        else if (key == Keyboard.KEY_RETURN) press("OK");
        else super.keyTyped(c, key);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        Ui.dim(width, height);
        int x = width / 2, y = height / 2;
        Ui.window(fontRenderer, x - 70, y - 100, 140, 166, Ui.OLIVE, I18n.format("maniak.radio.title"));
        Ui.inset(x - 60, y - 78, 120, 32);
        long time = Minecraft.getSystemTime();
        for (int i = 0; i < 52; i++) {
            // static on the air
            int h = 1 + (int) (Math.abs(Math.sin(time / 90D + i * 1.7) * Math.sin(time / 230D + i)) * 7);
            drawRect(x - 52 + i * 2, y - 49 - h, x - 51 + i * 2, y - 49, 0x8030E060);
        }
        Ui.glow(x, y - 66, 60, 0x30FF70, 0.22F);
        StringBuilder shown = new StringBuilder();
        for (int i = 0; i < 4; i++) shown.append(i < typed.length() ? typed.charAt(i) : '_').append(' ');
        Ui.big(fontRenderer, shown.toString().trim(), x, y - 72, 2, 0x60FF90);
        super.drawScreen(mouseX, mouseY, partial);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
