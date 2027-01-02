package com.maniak.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;

import java.util.ArrayList;
import java.util.List;

/** The strip of names that slows down and stops on the new maniac. The server has already decided. */
public class GuiRoulette extends GuiScreen {
    private static final long SPIN = 4500;
    private static final int CARD = 90;
    private final List<String> names;
    private final String winner;
    private final int steps;
    private final long start = Minecraft.getSystemTime();
    private int last = -1;
    private boolean cheered;

    public GuiRoulette(List<String> names, String winner) {
        this.names = new ArrayList<String>(names);
        this.winner = winner;
        int n = Math.max(1, this.names.size());
        // enough whole turns, then on to the winner
        this.steps = n * ((30 + n - 1) / n) + Math.max(0, this.names.indexOf(winner));
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        Ui.dim(width, height);
        double t = Math.min(1, (Minecraft.getSystemTime() - start) / (double) SPIN);
        double at = steps * (1 - Math.pow(1 - t, 3));
        int current = (int) Math.floor(at + 0.5);
        if (current != last) {
            last = current;
            mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.6F));
        }
        int cx = width / 2, cy = height / 2;
        Ui.frame(cx - 160, cy - 26, 320, 52);
        Ui.stripes(cx - 80, cy - 40, 160, 4);
        Ui.big(fontRenderer, I18n.format("maniak.roulette.title"), cx, cy - 62, 2, 0xFF5555);
        Ui.inset(cx - 160, cy - 24, 320, 48);
        for (int i = current - 2; i <= current + 2; i++) {
            if (names.isEmpty()) break;
            int x = cx + (int) ((i - at) * CARD);
            int left = Math.max(cx - 160, x - CARD / 2 + 2), right = Math.min(cx + 160, x + CARD / 2 - 2);
            if (right <= left) continue;
            String name = names.get(Math.floorMod(i, names.size()));
            boolean win = t >= 1 && i == steps;
            if (win) Ui.glow(x, cy, 80, 0xFF2010, 0.7F);
            Ui.tile(left, cy - 20, right - left, 40, win ? 0xFFB01818 : 0xFF363948);
            String shown = fontRenderer.trimStringToWidth(name, CARD - 10);
            if (x - fontRenderer.getStringWidth(shown) / 2 > cx - 160 && x + fontRenderer.getStringWidth(shown) / 2 < cx + 160) {
                Hud.center(fontRenderer, shown, x, cy - 4, 0xFFFFFF);
            }
        }
        drawRect(cx - 1, cy - 30, cx + 1, cy - 20, 0xFFFFD040);
        drawRect(cx - 1, cy + 20, cx + 1, cy + 30, 0xFFFFD040);
        if (t >= 1) {
            if (!cheered) {
                cheered = true;
                mc.getSoundHandler().playSound(PositionedSoundRecord.getMasterRecord(SoundEvents.ENTITY_WITHER_SPAWN, 1F));
            }
            Ui.big(fontRenderer, I18n.format("maniak.roulette.result", winner), cx, cy + 46, 2, 0xFFFF55);
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
