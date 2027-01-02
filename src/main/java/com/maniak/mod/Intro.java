package com.maniak.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.resources.I18n;

/** Round intro: a truck drives through the night, then the loading screen. */
public class Intro {
    private static final long DRIVE = 6000, LOAD = 4000;
    static long start;

    static boolean draw(FontRenderer font, int w, int h) {
        long age = Minecraft.getSystemTime() - start;
        if (start == 0 || age > DRIVE + LOAD) return false;
        if (age > DRIVE) {
            loading(font, w, h, (age - DRIVE) / (float) LOAD);
            return true;
        }
        int road = h * 3 / 4;
        for (int i = 0; i < 8; i++) {
            Gui.drawRect(0, road * i / 8, w, road * (i + 1) / 8, 0xFF000000 | (6 + i * 2) << 16 | (8 + i * 3) << 8 | (22 + i * 6));
        }
        circle(w - 60, 38, 16, 0xFFE8E4C8);
        // two layers of forest sliding past at different speeds
        trees(w, road, (int) (age / 40), 34, 46, 0xFF0C1A18);
        trees(w, road, (int) (age / 14), 58, 30, 0xFF050B0A);
        Gui.drawRect(0, road, w, h, 0xFF1C1C20);
        for (int x = -(int) (age / 4 % 60); x < w; x += 60) Gui.drawRect(x, road + 22, x + 30, road + 26, 0xFFC8B850);

        int x = (int) (-140 + (w / 2F + 80) * Math.min(1F, age / 2500F)) + (age > 5000 ? (int) ((age - 5000) / 2) : 0);
        int bump = (int) (age / 130 % 2);
        int y = road + 14 + bump;
        for (int i = 0; i < 70; i += 2) Gui.drawRect(x + 130 + i * 2, y - 22 - i / 6, x + 134 + i * 2, y - 14 + i / 5, (60 - i / 2) << 24 | 0xFFF0A0);
        Gui.drawRect(x, y - 52, x + 88, y - 8, 0xFF5A4632); // cargo box
        for (int i = 8; i < 88; i += 12) Gui.drawRect(x + i, y - 50, x + i + 2, y - 10, 0xFF3E3022);
        Gui.drawRect(x + 90, y - 40, x + 130, y - 8, 0xFF7A1C1C); // cab
        Gui.drawRect(x + 100, y - 36, x + 122, y - 22, 0xFF8FB4C8);
        Gui.drawRect(x + 127, y - 20, x + 132, y - 14, 0xFFFFF0A0);
        Gui.drawRect(x - 2, y - 10, x + 132, y - 6, 0xFF101010);
        for (int wheel : new int[]{18, 46, 108}) {
            circle(x + wheel, y - 4, 10, 0xFF050505);
            circle(x + wheel, y - 4, 4, 0xFF808088);
        }
        Gui.drawRect(0, 0, w, 24, 0xFF000000);
        Gui.drawRect(0, h - 18, w, h, 0xFF000000);
        Hud.center(font, I18n.format("maniak.intro.drive"), w / 2, h - 13, 0xDDDDDD);
        return true;
    }

    private static void loading(FontRenderer font, int w, int h, float done) {
        Gui.drawRect(0, 0, w, h, 0xFF000000);
        Ui.dim(w, h);
        Ui.frame(w / 2 - 100, h / 2 - 26, 200, 44);
        Ui.stripes(w / 2 - 60, h / 2 - 40, 120, 4);
        Hud.center(font, I18n.format("maniak.intro.loading", (int) (done * 100)), w / 2, h / 2 - 16, 0xFFFFFF);
        Ui.bar(w / 2 - 90, h / 2, 180, 9, done, 0xC01C20);
    }

    private static void trees(int w, int ground, int shift, int tall, int gap, int color) {
        for (int x = -(shift % gap) - gap; x < w + gap; x += gap) {
            int height = tall + ((x + shift) / gap * 37 % 17);
            for (int row = 0; row < height; row += 3) {
                int half = 2 + (height - row) % 15 / 2 + (height - row) / 6;
                Gui.drawRect(x - Math.max(1, (height - row) / 3), ground - row - 3, x + Math.min(half, (height - row) / 3 + 1), ground - row, color);
            }
        }
    }

    private static void circle(int x, int y, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.sqrt(r * r - dy * dy);
            Gui.drawRect(x - dx, y + dy, x + dx, y + dy + 1, color);
        }
    }
}
