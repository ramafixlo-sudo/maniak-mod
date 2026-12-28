package com.maniak.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Generator games: 0 spark timing, 1 wires, 2 valves by number.
 * Computer games: 3 password, 4 memory grid, 5 close virus windows.
 */
public class GuiMinigame extends GuiScreen {
    private static final int[] WIRES = {0xFFE03030, 0xFF3060E0, 0xFF30C040, 0xFFE0C020};
    private static final int W = 200, H = 150;

    private final int type;
    private final Random random = new Random();
    private final long start = Minecraft.getSystemTime();
    private final List<Integer> order = new ArrayList<Integer>();
    private final List<Integer> other = new ArrayList<Integer>();
    private int step, selected = -1, popupX, popupY, zone;
    private boolean finished;

    public GuiMinigame(int type) {
        this.type = type;
        int n = type == 2 ? 6 : type == 3 ? 10 : type == 4 ? 9 : 4;
        for (int i = 0; i < n; i++) {
            order.add(i);
            other.add(i);
        }
        Collections.shuffle(order, random);
        Collections.shuffle(other, random);
        zone = 30 + random.nextInt(110);
        movePopup();
    }

    private void movePopup() {
        popupX = random.nextInt(W - 70);
        popupY = 22 + random.nextInt(H - 66);
    }

    private long time() {
        return Minecraft.getSystemTime() - start;
    }

    private int limit() {
        return type == 0 ? 8000 : 12000;
    }

    private void finish(boolean success) {
        if (finished) return;
        finished = true;
        ManiakMod.net.sendToServer(new PacketAction(PacketAction.GAME, success ? 1 : 0));
        mc.displayGuiScreen(null);
    }

    @Override
    public void onGuiClosed() {
        // closing with Escape counts as a failure
        if (!finished) {
            finished = true;
            ManiakMod.net.sendToServer(new PacketAction(PacketAction.GAME, 0));
        }
    }

    @Override
    public void updateScreen() {
        if (time() > limit()) finish(false);
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H) / 2;
    }

    /** Position of the slider on the spark game, 0..180. */
    private int spark() {
        long t = time() % 1800;
        return (int) (t < 900 ? t / 5 : (1800 - t) / 5);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        int x = left(), y = top();
        boolean pc = type >= 3;
        drawRect(x, y, x + W, y + H, pc ? 0xF0D4D0C8 : 0xF0303030);
        drawRect(x + 1, y + 1, x + W - 1, y + 14, pc ? 0xFF0A50C8 : 0xFF8A5A00);
        fontRenderer.drawString(I18n.format("maniak.game." + type), x + 4, y + 4, 0xFFFFFF);
        drawRect(x + 2, y + H - 6, x + 2 + (int) ((W - 4) * Math.max(0, 1 - time() / (float) limit())), y + H - 2, 0xFFE04030);
        switch (type) {
            case 0:
                drawRect(x + 10, y + 65, x + 190, y + 85, 0xFF101010);
                drawRect(x + 10 + zone - 12, y + 65, x + 10 + zone + 12, y + 85, 0xFF30A040);
                drawRect(x + 9 + spark(), y + 60, x + 11 + spark(), y + 90, 0xFFFFFFFF);
                Hud.center(fontRenderer, step + " / 3", x + W / 2, y + 105, 0xFFFFFF);
                break;
            case 1:
                for (int i = 0; i < 4; i++) {
                    int rowY = y + 24 + i * 28;
                    drawRect(x + 14, rowY, x + 44, rowY + 18, WIRES[order.get(i)]);
                    drawRect(x + 156, rowY, x + 186, rowY + 18, WIRES[other.get(i)]);
                    if (selected == i) drawHorizontalLine(x + 14, x + 43, rowY + 20, 0xFFFFFFFF);
                    int target = other.indexOf(order.get(i));
                    if ((step & (1 << i)) != 0) {
                        for (int k = 0; k <= 56; k++) {
                            int lx = x + 44 + k * 2;
                            int ly = rowY + 8 + (target - i) * 28 * k / 56;
                            drawRect(lx, ly, lx + 2, ly + 3, WIRES[order.get(i)]);
                        }
                    }
                }
                break;
            case 2:
                for (int i = 0; i < 6; i++) {
                    int bx = x + 22 + (i % 3) * 56, by = y + 30 + (i / 3) * 50;
                    drawRect(bx, by, bx + 40, by + 38, order.get(i) < step ? 0xFF30A040 : 0xFF808080);
                    Hud.center(fontRenderer, String.valueOf(order.get(i) + 1), bx + 20, by + 15, 0xFFFFFF);
                }
                break;
            case 3: {
                StringBuilder code = new StringBuilder();
                for (int i = 0; i < 6; i++) code.append(i < step ? "* " : order.get(i) + " ");
                Hud.center(fontRenderer, code.toString().trim(), x + W / 2, y + 24, 0xFFFF55);
                for (int i = 0; i < 10; i++) {
                    int bx = x + 24 + (i % 5) * 32, by = y + 48 + (i / 5) * 36;
                    drawRect(bx, by, bx + 26, by + 28, 0xFF606060);
                    Hud.center(fontRenderer, String.valueOf(i), bx + 13, by + 10, 0xFFFFFF);
                }
                break;
            }
            case 4:
                for (int i = 0; i < 9; i++) {
                    int bx = x + 52 + (i % 3) * 34, by = y + 24 + (i / 3) * 34;
                    boolean lit = time() < 2000 && order.indexOf(i) < 4;
                    boolean found = (step & (1 << i)) != 0;
                    drawRect(bx, by, bx + 30, by + 30, lit ? 0xFF30C0FF : found ? 0xFF30A040 : 0xFF707070);
                }
                break;
            default:
                drawRect(x + popupX, y + popupY, x + popupX + 70, y + popupY + 36, 0xFFFFFFFF);
                drawRect(x + popupX, y + popupY, x + popupX + 70, y + popupY + 11, 0xFFB02020);
                drawRect(x + popupX + 59, y + popupY + 1, x + popupX + 69, y + popupY + 10, 0xFF202020);
                fontRenderer.drawString("x", x + popupX + 62, y + popupY + 1, 0xFFFFFF);
                fontRenderer.drawString("VIRUS!", x + popupX + 18, y + popupY + 20, 0xB02020);
                Hud.center(fontRenderer, step + " / 5", x + W / 2, y + H - 18, 0x404040);
        }
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        if (button != 0) return;
        int x = left(), y = top();
        switch (type) {
            case 0:
                if (time() < 300) return;
                if (Math.abs(spark() - zone) > 13) finish(false);
                else if (++step >= 3) finish(true);
                else zone = 30 + random.nextInt(110);
                break;
            case 1:
                for (int i = 0; i < 4; i++) {
                    int rowY = y + 24 + i * 28;
                    if (in(mx, my, x + 14, rowY, 30, 18)) selected = i;
                    if (selected >= 0 && in(mx, my, x + 156, rowY, 30, 18)) {
                        if (!other.get(i).equals(order.get(selected))) finish(false);
                        else step |= 1 << selected;
                        selected = -1;
                        if (step == 15) finish(true);
                    }
                }
                break;
            case 2:
                for (int i = 0; i < 6; i++) {
                    if (!in(mx, my, x + 22 + (i % 3) * 56, y + 30 + (i / 3) * 50, 40, 38)) continue;
                    if (order.get(i) != step) finish(false);
                    else if (++step >= 6) finish(true);
                }
                break;
            case 3:
                for (int i = 0; i < 10; i++) {
                    if (!in(mx, my, x + 24 + (i % 5) * 32, y + 48 + (i / 5) * 36, 26, 28)) continue;
                    if (order.get(step) != i) finish(false);
                    else if (++step >= 6) finish(true);
                }
                break;
            case 4:
                if (time() < 2000) return;
                for (int i = 0; i < 9; i++) {
                    if (!in(mx, my, x + 52 + (i % 3) * 34, y + 24 + (i / 3) * 34, 30, 30)) continue;
                    if (order.indexOf(i) >= 4) finish(false);
                    else step |= 1 << i;
                    if (Integer.bitCount(step) >= 4) finish(true);
                }
                break;
            default:
                if (in(mx, my, x + popupX + 57, y + popupY, 13, 12)) {
                    if (++step >= 5) finish(true);
                    else movePopup();
                }
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
