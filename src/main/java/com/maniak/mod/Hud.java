package com.maniak.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public class Hud {
    static long screamUntil, pepperUntil, bannerStart;
    static int bannerDone, bannerTotal;
    private static ModelCollector scare;

    private int stage = -1;
    private String oldTask = "";
    private String task = "";
    private long changed;

    @SubscribeEvent
    public void pre(RenderGameOverlayEvent.Pre e) {
        RenderGameOverlayEvent.ElementType t = e.getType();
        if (t == RenderGameOverlayEvent.ElementType.PLAYER_LIST) e.setCanceled(true);
        if (ClientProxy.state.playing && (t == RenderGameOverlayEvent.ElementType.HEALTH
                || t == RenderGameOverlayEvent.ElementType.FOOD || t == RenderGameOverlayEvent.ElementType.ARMOR)) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void post(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        FontRenderer font = mc.fontRenderer;
        PacketState s = ClientProxy.state;
        int w = e.getResolution().getScaledWidth();
        int h = e.getResolution().getScaledHeight();

        topBar(font, s, w);
        if (!mc.player.isSpectator() && mc.currentScreen == null) counter(font, s, w);
        RayTraceResult look = mc.objectMouseOver;
        if (mc.currentScreen == null && look != null && look.typeOfHit == RayTraceResult.Type.BLOCK
                && mc.world.getBlockState(look.getBlockPos()).getBlock() == ManiakMod.wardrobe) {
            center(font, I18n.format("maniak.hud.wardrobe"), w / 2, h / 2 + 8, 0xFFFF55);
        }
        if (s.tasks) task(font, s);
        if (s.playing) vitals(font, s, w, h);
        if (ClientProxy.aimed != null && mc.currentScreen == null) {
            String name = ClientProxy.aimed.getItem().getDisplayName();
            center(font, I18n.format("maniak.hud.pickup", name), w / 2, h / 2 + 8, 0xFFFFFF);
        }
        if (Minecraft.getSystemTime() - ClientProxy.workTime < 400) workWindow(font, w, h);
        if (mc.gameSettings.keyBindPlayerList.isKeyDown()) tab(font, s, w);
        long time = Minecraft.getSystemTime();
        banner(font, w, h, time - bannerStart);
        if (time < screamUntil) jumpscare(w, h, 1500 - (screamUntil - time));
        if (time < pepperUntil) {
            int alpha = (int) Math.min(230, (pepperUntil - time) / 20);
            Gui.drawRect(0, 0, w, h, alpha << 24 | 0xC8501E);
        }
        if (s.hookSeconds > 0) {
            center(font, I18n.format("maniak.hud.hooked", s.hookSeconds), w / 2, h / 2 - 30, 0xFF5555);
        }
        PacketState.Entry me = s.entry(mc.player.getName());
        if (me != null && me.capture == Capture.SACK) {
            Gui.drawRect(0, 0, w, h, 0xC8100A04);
            center(font, I18n.format("maniak.hud.sack"), w / 2, h / 2 - 30, 0xFFAA55);
        }
        Intro.draw(font, w, h);
    }

    /** "Generators repaired: N of M" sliding open across the screen. */
    private static void banner(FontRenderer font, int w, int h, long age) {
        if (bannerStart == 0 || age > 4000) return;
        float open = Math.min(1F, Math.min(age, 4000 - age) / 350F);
        int half = (int) (w / 2 * open), y = h / 4;
        Gui.drawRect(w / 2 - half, y, w / 2 + half, y + 42, 0xC0000000);
        Gui.drawRect(w / 2 - half, y, w / 2 + half, y + 2, 0xFFFFB000);
        Gui.drawRect(w / 2 - half, y + 40, w / 2 + half, y + 42, 0xFFFFB000);
        if (open < 1) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(w / 2F, y + 7, 0);
        GlStateManager.scale(2, 2, 1);
        center(font, I18n.format("maniak.banner.generators", bannerDone, bannerTotal), 0, 0, 0xFFD040);
        GlStateManager.popMatrix();
        center(font, I18n.format(bannerDone >= bannerTotal ? "maniak.banner.computers" : "maniak.banner.left",
                bannerTotal - bannerDone), w / 2, y + 28, 0xFFFFFF);
    }

    /** Wins and coins in the top right corner. */
    private static void counter(FontRenderer font, PacketState s, int w) {
        String wins = I18n.format("maniak.hud.wins", s.myWins), coins = I18n.format("maniak.hud.coins", s.balance);
        int width = Math.max(font.getStringWidth(wins), font.getStringWidth(coins)) + 10;
        Gui.drawRect(w - width - 3, 3, w - 3, 27, 0x90000000);
        font.drawStringWithShadow(wins, w - width + 2, 6, 0xFFD700);
        font.drawStringWithShadow(coins, w - width + 2, 16, 0x55FFFF);
    }

    private static void topBar(FontRenderer font, PacketState s, int screen) {
        boolean gens = s.genDone < s.genTotal;
        int total = gens ? s.genTotal : s.pcTotal;
        int done = gens ? s.genDone : s.pcDone;
        if (total == 0) return;
        int width = 200, x = screen / 2 - width / 2, y = 14;
        center(font, I18n.format(gens ? "maniak.hud.generators" : "maniak.hud.computers", done, total),
                screen / 2, 3, done == total ? 0x55FF55 : 0xFFFFFF);
        Gui.drawRect(x - 1, y - 1, x + width + 1, y + 11, 0xC0000000);
        for (int i = 0; i < total; i++) {
            int a = x + i * width / total;
            int b = x + (i + 1) * width / total - 1;
            Gui.drawRect(a, y, b, y + 10, i < done ? (gens ? 0xFFFFB000 : 0xFF33CC55) : 0xFF444444);
            if (!gens) {
                String label = I18n.format("maniak.hud.pc", i + 1);
                if (font.getStringWidth(label) < b - a) center(font, label, (a + b) / 2, y + 1, 0xFFFFFF);
            }
        }
    }

    /** Task card: the old one slides out to the left, the new one slides in. */
    private void task(FontRenderer font, PacketState s) {
        int now = s.genDone < s.genTotal ? 0 : s.pcDone < s.pcTotal ? 1 : 2;
        String text = now == 0 ? I18n.format("maniak.task.generators", s.genDone, s.genTotal)
                : now == 1 ? I18n.format("maniak.task.computers", s.pcDone, s.pcTotal)
                : I18n.format("maniak.task.escape");
        if (now != stage) {
            oldTask = task;
            stage = now;
            changed = Minecraft.getSystemTime();
        }
        task = text;
        float t = (Minecraft.getSystemTime() - changed) / 500F;
        boolean leaving = t < 1 && !oldTask.isEmpty();
        float shown = leaving ? 1 - t : Math.min(1, oldTask.isEmpty() ? t : t - 1);
        shown = shown * shown * (3 - 2 * shown);
        String label = leaving ? oldTask : task;
        int width = Math.max(font.getStringWidth(label), font.getStringWidth(I18n.format("maniak.task.title"))) + 12;
        int x = (int) ((width + 8) * (shown - 1)) + 4;
        Gui.drawRect(x, 40, x + width, 66, 0xC0101010);
        Gui.drawRect(x, 40, x + 2, 66, 0xFFFFB000);
        font.drawStringWithShadow(I18n.format("maniak.task.title"), x + 6, 43, 0xFFB000);
        font.drawStringWithShadow(label, x + 6, 54, 0xFFFFFF);
    }

    static void heart(int x, int y, boolean full) {
        int color = full ? 0xFFE0242C : 0xFF3A3A3A;
        Gui.drawRect(x + 1, y, x + 4, y + 1, color);
        Gui.drawRect(x + 5, y, x + 8, y + 1, color);
        Gui.drawRect(x, y + 1, x + 9, y + 4, color);
        Gui.drawRect(x + 1, y + 4, x + 8, y + 5, color);
        Gui.drawRect(x + 2, y + 5, x + 7, y + 6, color);
        Gui.drawRect(x + 3, y + 6, x + 6, y + 7, color);
        Gui.drawRect(x + 4, y + 7, x + 5, y + 8, color);
    }

    private static void vitals(FontRenderer font, PacketState s, int w, int h) {
        int x = w / 2 - 91, y = h - 42;
        Gui.drawRect(x - 3, y - 4, x + 80, y + 11, 0x90000000);
        font.drawStringWithShadow(I18n.format("maniak.hud.downs", s.downs), x, y - 14, s.downs > 0 ? 0xFFFFFF : 0xFF5555);
        for (int i = 0; i < ManiakConfig.lives; i++) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + i * 16, y - 2, 0);
            GlStateManager.scale(1.5, 1.5, 1);
            heart(0, 0, i < s.lives);
            GlStateManager.popMatrix();
        }
        int sx = w / 2 + 11;
        Gui.drawRect(sx - 1, y + 1, sx + 81, y + 7, 0xC0000000);
        Gui.drawRect(sx, y + 2, sx + s.stamina * 80 / 100, y + 6, s.exhausted ? 0xFF888888 : 0xFF38C8FF);
        if (s.downSeconds > 0) {
            center(font, I18n.format("maniak.hud.downed", s.downSeconds), w / 2, h / 2 - 30, 0xFF5555);
        }
    }

    /** Home-made "windows" style progress window. */
    private static void workWindow(FontRenderer font, int w, int h) {
        int x = w / 2 - 70, y = h / 2 + 22;
        boolean pc = ClientProxy.workComputer;
        Gui.drawRect(x, y, x + 140, y + 34, 0xF0D4D0C8);
        Gui.drawRect(x + 1, y + 1, x + 139, y + 12, pc ? 0xFF0A50C8 : 0xFF8A5A00);
        Gui.drawRect(x + 129, y + 2, x + 137, y + 11, 0xFFD04030);
        font.drawString(I18n.format(pc ? "maniak.hud.hacking" : "maniak.hud.repairing",
                (int) (ClientProxy.work * 100)), x + 4, y + 3, 0xFFFFFF);
        Gui.drawRect(x + 6, y + 18, x + 134, y + 28, 0xFF404040);
        Gui.drawRect(x + 7, y + 19, x + 7 + (int) (126 * ClientProxy.work), y + 27, pc ? 0xFF33CC55 : 0xFFFFB000);
    }

    private static void tab(FontRenderer font, PacketState s, int screen) {
        String[] titles = {"Maniak", "Survivor", "Winners", "maniak.tab.other"};
        int[] colors = {0x7A0000, 0x2E9E3A, 0x2A55CC, 0x666666};
        int width = 170, x = screen / 2 - width / 2, y = 32;
        for (int team = 0; team < 4; team++) {
            boolean any = false;
            for (PacketState.Entry p : s.players) any |= p.team == team;
            if (!any) continue;
            Gui.drawRect(x, y, x + width, y + 12, 0xE0000000);
            center(font, team == 3 ? I18n.format(titles[team]) : titles[team], x + width / 2, y + 2, 0xFFFFFF);
            y += 13;
            for (PacketState.Entry p : s.players) {
                if (p.team != team) continue;
                int color = p.dead ? (colors[team] >> 1) & 0x7F7F7F : colors[team];
                Gui.drawRect(x, y, x + width, y + 12, 0xFF000000 | color);
                String name = p.dead ? "\u2620 \u00a7m" + p.name : p.downed ? "\u26a0 " + p.name : p.name;
                font.drawStringWithShadow(name, x + 4, y + 2, p.dead ? 0xAAAAAA : 0xFFFFFF);
                if (team == 1) {
                    String downs = "\u25bc" + p.downs;
                    font.drawStringWithShadow(downs, x + width - 12 * ManiakConfig.lives - 4 - font.getStringWidth(downs),
                            y + 2, 0xFFD080);
                    for (int i = 0; i < ManiakConfig.lives; i++) {
                        heart(x + width - 12 * (ManiakConfig.lives - i), y + 2, !p.dead && i < p.lives);
                    }
                }
                y += 13;
            }
            y += 3;
        }
    }

    static void center(FontRenderer font, String text, int x, int y, int color) {
        font.drawStringWithShadow(text, x - font.getStringWidth(text) / 2, y, color);
    }

    /** The maniac's head shoots up from under the screen and lunges at the player. */
    private void jumpscare(int w, int h, long age) {
        if (scare == null) scare = new ModelCollector();
        float rise = Math.min(1F, age / 180F);
        float lunge = 1 + Math.max(0, age - 500) / 1500F;
        float shake = (float) Math.sin(age / 18.0) * 5;
        Gui.drawRect(0, 0, w, h, 0x90200000);
        Minecraft.getMinecraft().getTextureManager().bindTexture(RenderCollector.TEXTURE);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.pushMatrix();
        float size = h / 13F * lunge;
        GlStateManager.translate(w / 2F + shake, h * 1.7F - rise * h * 0.85F, 500);
        GlStateManager.scale(size, size, size);
        GlStateManager.rotate(180, 0, 1, 0); // the face looks out of the screen
        GlStateManager.enableRescaleNormal();
        GlStateManager.disableLighting();
        GlStateManager.enableDepth();
        GlStateManager.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT);
        scare.renderHead(1F);
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
    }
}
