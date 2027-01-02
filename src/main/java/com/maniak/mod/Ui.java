package com.maniak.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;

/** The look shared by every window: riveted metal, lacquered headers, glowing buttons. */
public class Ui extends Gui {
    static final int RED = 0xB01C20, BLUE = 0x2A55CC, GREEN = 0x2E9E3A, ORANGE = 0xC8761A, OLIVE = 0x66763A,
            PURPLE = 0x7A3FC0;
    private static final ResourceLocation ATLAS = new ResourceLocation(ManiakMod.ID, "textures/gui/ui.png");
    private static final Ui G = new Ui();

    private static void sprite() {
        Minecraft.getMinecraft().getTextureManager().bindTexture(ATLAS);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
    }

    private static void tint(int rgb, float alpha) {
        GlStateManager.color((rgb >> 16 & 255) / 255F, (rgb >> 8 & 255) / 255F, (rgb & 255) / 255F, alpha);
    }

    /** Part of the atlas; u, v and the size are in texture pixels. */
    private static void part(int x, int y, int w, int h, int u, int v, int uw, int vh) {
        if (w > 0 && h > 0) drawScaledCustomSizeModalRect(x, y, u, v, uw, vh, w, h, 512, 512);
    }

    /** A sprite cut in nine: the corners keep their size, the rest stretches. */
    private static void nine(int x, int y, int w, int h, int u, int v, int sw, int sh, int border) {
        int b = Math.max(1, Math.min(border, Math.min(w / 2, h / 2)));
        int t = border * 2;
        int[] xs = {x, x + b, x + w - b, x + w}, ys = {y, y + b, y + h - b, y + h};
        int[] us = {u, u + t, u + sw - t, u + sw}, vs = {v, v + t, v + sh - t, v + sh};
        for (int i = 0; i < 3; i++) {
            for (int k = 0; k < 3; k++) {
                part(xs[i], ys[k], xs[i + 1] - xs[i], ys[k + 1] - ys[k], us[i], vs[k], us[i + 1] - us[i], vs[k + 1] - vs[k]);
            }
        }
    }

    /** Darkened world with a red haze in the corners and sparks drifting up. */
    static void dim(int width, int height) {
        G.drawGradientRect(0, 0, width, height, 0xB0040408, 0xE0180406);
        sprite();
        tint(0xC01818, 0.35F);
        int r = Math.max(width, height) / 2;
        part(-r / 2, height - r / 2, r, r, 0, 200, 64, 64);
        part(width - r / 2, height - r / 2, r, r, 0, 200, 64, 64);
        long time = Minecraft.getSystemTime();
        for (int i = 0; i < 36; i++) {
            float speed = 0.012F + (i * 37 % 11) * 0.002F;
            float up = (time * speed + i * 97) % (height + 20);
            int x = (int) ((i * 149 % 997) / 997F * width + Math.sin(time / 900D + i) * 6);
            int size = 3 + i % 4;
            tint(i % 3 == 0 ? 0xFFC060 : 0xFF5030, 0.25F + 0.5F * up / height * (1 - up / (height + 20)));
            part(x, (int) (height - up), size, size, 0, 200, 64, 64);
        }
        GlStateManager.color(1, 1, 1, 1);
    }

    /** The riveted frame. The given rectangle is the free space inside it. */
    static void frame(int x, int y, int w, int h) {
        G.drawGradientRect(x - 12, y - 4, x + w + 12, y + h + 12, 0x30000000, 0x90000000);
        sprite();
        GlStateManager.color(1, 1, 1, 1);
        nine(x - 7, y - 7, w + 14, h + 14, 0, 0, 96, 96, 16);
    }

    /** A framed window with a coloured header and its title. */
    static void window(FontRenderer font, int x, int y, int w, int h, int accent, String title) {
        frame(x, y, w, h);
        header(font, x, y - 2, w, accent, title);
        stripes(x + w / 3, y + h + 2, w / 3, 3);
    }

    static void header(FontRenderer font, int x, int y, int w, int accent, String title) {
        sprite();
        tint(accent, 1);
        nine(x, y, w, 19, 100, 0, 128, 36, 6);
        GlStateManager.color(1, 1, 1, 1);
        Hud.center(font, title, x + w / 2, y + 6, 0xFFFFFF);
    }

    static void stripes(int x, int y, int w, int h) {
        sprite();
        GlStateManager.color(1, 1, 1, 1);
        for (int i = 0; i < w; i += 32) {
            int piece = Math.min(32, w - i);
            part(x + i, y, piece, h, 0, 180, piece * 2, 8);
        }
    }

    static void inset(int x, int y, int w, int h) {
        sprite();
        GlStateManager.color(1, 1, 1, 1);
        nine(x, y, w, h, 40, 100, 48, 48, 6);
    }

    /** A pocket for the item at (x, y). */
    static void slot(int x, int y) {
        sprite();
        GlStateManager.color(1, 1, 1, 1);
        part(x - 1, y - 1, 18, 18, 0, 100, 36, 36);
    }

    static void glow(int cx, int cy, int radius, int rgb, float alpha) {
        sprite();
        tint(rgb, alpha);
        part(cx - radius, cy - radius, radius * 2, radius * 2, 0, 200, 64, 64);
        GlStateManager.color(1, 1, 1, 1);
    }

    private static int shade(int rgb, int delta) {
        int r = Math.max(0, Math.min(255, (rgb >> 16 & 255) + delta));
        int g = Math.max(0, Math.min(255, (rgb >> 8 & 255) + delta));
        int b = Math.max(0, Math.min(255, (rgb & 255) + delta));
        return r << 16 | g << 8 | b;
    }

    /** A raised glossy block of any colour. */
    static void tile(int x, int y, int w, int h, int argb) {
        int alpha = argb & 0xFF000000, rgb = argb & 0xFFFFFF;
        if (w < 5 || h < 5) {
            drawRect(x, y, x + w, y + h, argb);
            return;
        }
        drawRect(x, y, x + w, y + h, alpha | shade(rgb, -80));
        G.drawGradientRect(x + 1, y + 1, x + w - 1, y + h - 1, alpha | shade(rgb, 38), alpha | shade(rgb, -34));
        drawRect(x + 1, y + 1, x + w - 1, y + 2, 0x60FFFFFF);
        drawRect(x + 2, y + 2, x + w - 2, y + 1 + h / 3, 0x18FFFFFF);
        drawRect(x + 1, y + h - 2, x + w - 1, y + h - 1, 0x50000000);
    }

    /** A line of a list with a bright edge on the left. */
    static void row(int x, int y, int w, int h, int rgb) {
        tile(x, y, w, h, 0xE0000000 | rgb);
        drawRect(x + 1, y + 1, x + 3, y + h - 1, 0xFF000000 | shade(rgb, 110));
    }

    /** A progress bar with a light running along it. */
    static void bar(int x, int y, int w, int h, float part, int rgb) {
        drawRect(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF6A6E80);
        drawRect(x, y, x + w, y + h, 0xF0101016);
        int filled = (int) (w * Math.max(0, Math.min(1, part)));
        if (filled <= 0) return;
        G.drawGradientRect(x, y, x + filled, y + h, 0xFF000000 | shade(rgb, 60), 0xFF000000 | shade(rgb, -50));
        drawRect(x, y, x + filled, y + Math.max(1, h / 3), 0x38FFFFFF);
        int at = (int) (Minecraft.getSystemTime() / 9 % (w + 60)) - 16;
        if (at >= 0 && at + 16 <= filled) {
            sprite();
            GlStateManager.color(1, 1, 1, 1);
            part(x + at, y, 16, h, 70, 200, 32, 16);
        }
        drawRect(x + filled - 1, y, x + filled, y + h, 0xB0FFFFFF);
    }

    static void big(FontRenderer font, String text, int x, int y, float scale, int color) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, 0);
        GlStateManager.scale(scale, scale, 1);
        Hud.center(font, text, 0, 0, color);
        GlStateManager.popMatrix();
    }

    /** Replaces the stone button of the game. */
    static class Button extends GuiButton {
        private float over;

        Button(int id, int x, int y, int w, int h, String label) {
            super(id, x, y, w, h, label);
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY, float partial) {
            if (!visible) return;
            hovered = mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
            over += ((enabled && hovered ? 1 : 0) - over) * 0.25F;
            if (over > 0.02F) glow(x + width / 2, y + height / 2, width / 2 + 10, 0xFF3020, 0.45F * over);
            sprite();
            GlStateManager.color(1, 1, 1, 1);
            nine(x, y, width, height, 100, enabled ? 40 : 128, 128, 40, 6);
            if (over > 0.02F) {
                GlStateManager.color(1, 1, 1, over);
                nine(x, y, width, height, 100, 84, 128, 40, 6);
                GlStateManager.color(1, 1, 1, 1);
            }
            mouseDragged(mc, mouseX, mouseY);
            FontRenderer font = mc.fontRenderer;
            Hud.center(font, font.trimStringToWidth(displayString, width - 4), x + width / 2, y + (height - 8) / 2,
                    !enabled ? 0x86868E : hovered ? 0xFFE9A8 : 0xFFFFFF);
        }
    }
}
