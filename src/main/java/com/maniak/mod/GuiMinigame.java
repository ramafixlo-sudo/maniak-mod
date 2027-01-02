package com.maniak.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** 12 tasks for generators (type 0-11) and 12 for computers (12-23), built from the mechanics below. */
public class GuiMinigame extends GuiScreen {
    private static final int SPARK = 0, WIRES = 1, ORDER = 2, CODE = 3, MEMORY = 4, POPUPS = 5, PRESSURE = 6,
            SWITCHES = 7, DIALS = 8, PUMP = 9, TARGETS = 10, ODD = 11, SIMON = 12, MATH = 13, SORT = 14, TYPING = 15;
    private static final int[] GENERATOR = {SPARK, WIRES, ORDER, PRESSURE, SWITCHES, DIALS, PUMP, TARGETS, ODD, SIMON, MATH, SORT};
    private static final int[] COMPUTER = {CODE, MEMORY, POPUPS, TYPING, SIMON, MATH, ODD, TARGETS, DIALS, SWITCHES, WIRES, SORT};
    private static final int[] COLORS = {0xFFE03030, 0xFF3060E0, 0xFF30C040, 0xFFE0C020};
    private static final String LETTERS = "ABCDEFGHJKLMNPRSTUVXYZ";
    private static final int W = 200, H = 150;

    private final int type, kind;
    private final Random random = new Random();
    private long start = Minecraft.getSystemTime();
    private final List<Integer> order = new ArrayList<Integer>();
    private final List<Integer> other = new ArrayList<Integer>();
    private final int[] value = new int[9];
    private final StringBuilder word = new StringBuilder();
    private int step, selected = -1, targetX, targetY, zone, answer;
    private float level;
    private boolean finished, holding;

    public GuiMinigame(int type) {
        this.type = type;
        this.kind = type < 12 ? GENERATOR[type % 12] : COMPUTER[type % 12];
        int n = kind == ORDER ? 6 : kind == CODE ? 10 : kind == MEMORY ? 9 : kind == SORT ? 6 : 4;
        for (int i = 0; i < n; i++) {
            order.add(i);
            other.add(i);
        }
        Collections.shuffle(order, random);
        Collections.shuffle(other, random);
        zone = 30 + random.nextInt(110);
        moveTarget();
        if (kind == SWITCHES) {
            for (int i = 0; i < 6; i++) value[i] = random.nextInt(2);
            answer = 1 + random.nextInt(63);
        }
        if (kind == DIALS) {
            for (int i = 0; i < 6; i++) value[i] = 1 + random.nextInt(3);
        }
        if (kind == SIMON) {
            for (int i = 0; i < 4; i++) value[i] = random.nextInt(4);
        }
        if (kind == TYPING) {
            for (int i = 0; i < 6; i++) word.append(LETTERS.charAt(random.nextInt(LETTERS.length())));
        }
        if (kind == MATH) newSum();
        if (kind == ODD) newOdd();
    }

    private void newSum() {
        int a = 2 + random.nextInt(18), b = 2 + random.nextInt(18);
        boolean minus = random.nextBoolean();
        word.setLength(0);
        word.append(a).append(minus ? " - " : " + ").append(b).append(" = ?");
        answer = minus ? a - b : a + b;
        int right = random.nextInt(4);
        for (int i = 0; i < 4; i++) value[i] = answer + (i - right) * (1 + step);
    }

    private void newOdd() {
        answer = random.nextInt(20);
    }

    private void moveTarget() {
        targetX = 8 + random.nextInt(W - 40);
        targetY = 22 + random.nextInt(H - 62);
    }

    private long time() {
        return Minecraft.getSystemTime() - start;
    }

    private int limit() {
        return kind == SPARK ? 8000 : kind == SIMON ? 16000 : 12000;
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
        if (time() > limit()) {
            finish(false);
            return;
        }
        if (kind == PRESSURE) {
            if (holding && Mouse.isButtonDown(0)) {
                level += 0.035F;
                if (level >= 1) finish(false);
            } else if (holding) {
                holding = false;
                if (level >= 0.65F && level <= 0.85F) finish(true);
                else finish(false);
            }
        }
        if (kind == PUMP) level = Math.max(0, level - 0.018F);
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

    private void box(int x, int y, int w, int h, int color) {
        if ((color >>> 24) == 0xFF) Ui.tile(x, y, w, h, color);
        else drawRect(x, y, x + w, y + h, color);
    }

    private void text(String s, int x, int y, int color) {
        Hud.center(fontRenderer, s, x, y, color);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partial) {
        int x = left(), y = top();
        boolean pc = type >= 12;
        Ui.dim(width, height);
        Ui.window(fontRenderer, x, y, W, H, pc ? Ui.BLUE : Ui.ORANGE, I18n.format("maniak.game." + type));
        Ui.inset(x + 3, y + 19, W - 6, H - 29);
        Ui.bar(x + 4, y + H - 7, W - 8, 4, 1 - time() / (float) limit(), time() > limit() * 0.7F ? 0xFF3020 : 0xE8A020);
        switch (kind) {
            case SPARK:
                box(x + 10, y + 65, 180, 20, 0xFF101010);
                box(x + 10 + zone - 12, y + 65, 24, 20, 0xFF30A040);
                box(x + 9 + spark(), y + 60, 2, 30, 0xFFFFFFFF);
                text(step + " / 3", x + W / 2, y + 105, 0xFFFFFF);
                break;
            case WIRES:
                for (int i = 0; i < 4; i++) {
                    int rowY = y + 24 + i * 28;
                    box(x + 14, rowY, 30, 18, COLORS[order.get(i)]);
                    box(x + 156, rowY, 30, 18, COLORS[other.get(i)]);
                    if (selected == i) box(x + 14, rowY + 20, 30, 1, 0xFFFFFFFF);
                    int target = other.indexOf(order.get(i));
                    if ((step & (1 << i)) != 0) {
                        for (int k = 0; k <= 56; k++) {
                            box(x + 44 + k * 2, rowY + 8 + (target - i) * 28 * k / 56, 2, 3, COLORS[order.get(i)]);
                        }
                    }
                }
                break;
            case ORDER:
                for (int i = 0; i < 6; i++) {
                    int bx = x + 22 + (i % 3) * 56, by = y + 30 + (i / 3) * 50;
                    box(bx, by, 40, 38, order.get(i) < step ? 0xFF30A040 : 0xFF808080);
                    text(String.valueOf(order.get(i) + 1), bx + 20, by + 15, 0xFFFFFF);
                }
                break;
            case CODE: {
                StringBuilder code = new StringBuilder();
                for (int i = 0; i < 6; i++) code.append(i < step ? "* " : order.get(i) + " ");
                text(code.toString().trim(), x + W / 2, y + 24, 0xFFFF55);
                for (int i = 0; i < 10; i++) {
                    int bx = x + 24 + (i % 5) * 32, by = y + 48 + (i / 5) * 36;
                    box(bx, by, 26, 28, 0xFF606060);
                    text(String.valueOf(i), bx + 13, by + 10, 0xFFFFFF);
                }
                break;
            }
            case MEMORY:
                for (int i = 0; i < 9; i++) {
                    boolean lit = time() < 2000 && order.indexOf(i) < 4;
                    boolean found = (step & (1 << i)) != 0;
                    box(x + 52 + (i % 3) * 34, y + 24 + (i / 3) * 34, 30, 30, lit ? 0xFF30C0FF : found ? 0xFF30A040 : 0xFF707070);
                }
                break;
            case POPUPS:
                box(x + targetX, y + targetY, 32 + 30, 34, 0xFFFFFFFF);
                box(x + targetX, y + targetY, 62, 11, 0xFFB02020);
                box(x + targetX + 51, y + targetY + 1, 10, 9, 0xFF202020);
                fontRenderer.drawString("x", x + targetX + 54, y + targetY + 1, 0xFFFFFF);
                fontRenderer.drawString("VIRUS!", x + targetX + 14, y + targetY + 19, 0xB02020);
                text(step + " / 5", x + W / 2, y + H - 18, 0xFFFFFF);
                break;
            case PRESSURE:
                box(x + 80, y + 22, 40, 100, 0xFF101010);
                box(x + 80, y + 22 + 15, 40, 20, 0x8030A040);
                box(x + 84, y + 122 - (int) (level * 100), 32, (int) (level * 100), 0xFF38C8FF);
                text(I18n.format("maniak.game.hold"), x + W / 2, y + 128, 0xFFFFFF);
                break;
            case SWITCHES:
                for (int i = 0; i < 6; i++) {
                    int bx = x + 16 + i * 29;
                    box(bx, y + 34, 22, 14, (answer >> i & 1) != 0 ? 0xFF30C040 : 0xFF602020);
                    box(bx, y + 70, 22, 46, 0xFF808080);
                    box(bx + 2, value[i] == 1 ? y + 72 : y + 94, 18, 20, value[i] == 1 ? 0xFF30C040 : 0xFF602020);
                }
                break;
            case DIALS:
                for (int i = 0; i < 6; i++) {
                    int bx = x + 22 + (i % 3) * 56, by = y + 26 + (i / 3) * 52;
                    box(bx, by, 40, 40, value[i] == 0 ? 0xFF30A040 : 0xFF707070);
                    // pointer: up, right, down, left
                    int[][] tip = {{17, 3}, {31, 17}, {17, 31}, {3, 17}};
                    box(bx + 17, by + 17, 6, 6, 0xFF202020);
                    box(bx + tip[value[i]][0], by + tip[value[i]][1], 6, 6, 0xFFFFFFFF);
                }
                break;
            case PUMP:
                box(x + 20, y + 40, 160, 20, 0xFF101010);
                box(x + 22, y + 42, (int) (156 * Math.min(1, level)), 16, 0xFFFFB000);
                box(x + 60, y + 80, 80, 40, 0xFFB02020);
                text(I18n.format("maniak.game.press"), x + W / 2, y + 96, 0xFFFFFF);
                break;
            case TARGETS:
                box(x + targetX, y + targetY, 24, 24, 0xFFE03030);
                box(x + targetX + 6, y + targetY + 6, 12, 12, 0xFFFFFFFF);
                box(x + targetX + 10, y + targetY + 10, 4, 4, 0xFFE03030);
                text(step + " / 7", x + W / 2, y + H - 18, 0xFF8800);
                break;
            case ODD:
                for (int i = 0; i < 20; i++) {
                    int bx = x + 14 + (i % 5) * 35, by = y + 22 + (i / 4 / 1) * 0 + (i / 5) * 28;
                    box(bx, by, 30, 24, 0xFF707070);
                    // one tile has its mark shifted
                    box(bx + (i == answer ? 17 - step * 2 : 8), by + 8, 8, 8, 0xFF202020);
                }
                text(step + " / 3", x + W / 2, y + H - 16, 0xFF8800);
                break;
            case SIMON: {
                int shown = (int) (time() / 600) - 1;
                int flash = shown >= 0 && shown < 4 && time() % 600 < 450 ? value[shown] : -1;
                for (int i = 0; i < 4; i++) {
                    int bx = x + 45 + (i % 2) * 60, by = y + 24 + (i / 2) * 54;
                    box(bx, by, 50, 48, flash == i ? COLORS[i] : (COLORS[i] >> 2 & 0x3F3F3F) | 0xFF000000);
                }
                break;
            }
            case MATH:
                text(word.toString(), x + W / 2, y + 40, pc ? 0x66BBFF : 0xFFFF55);
                for (int i = 0; i < 4; i++) {
                    box(x + 14 + i * 45, y + 75, 38, 30, 0xFF606060);
                    text(String.valueOf(value[i]), x + 33 + i * 45, y + 86, 0xFFFFFF);
                }
                text(step + " / 3", x + W / 2, y + H - 18, 0xFF8800);
                break;
            case SORT:
                for (int i = 0; i < 6; i++) {
                    int height = 20 + order.get(i) * 16;
                    box(x + 16 + i * 29, y + 130 - height, 22, height, order.get(i) < step ? 0xFF30A040 : 0xFF4080C0);
                }
                break;
            default: // TYPING
                box(x + 10, y + 40, 180, 50, 0xFF101010);
                text("C:\\> " + word, x + W / 2, y + 50, 0x55FF55);
                text("C:\\> " + word.substring(0, step) + "_", x + W / 2, y + 70, 0xFFFFFF);
        }
    }

    private static boolean in(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == 1) {
            super.keyTyped(c, key);
            return;
        }
        if (kind != TYPING) return;
        // the key code works on any keyboard layout
        String name = org.lwjgl.input.Keyboard.getKeyName(key);
        if (name == null || name.length() != 1) return;
        if (name.charAt(0) != word.charAt(step)) finish(false);
        else if (++step >= word.length()) finish(true);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        if (button != 0) return;
        int x = left(), y = top();
        switch (kind) {
            case SPARK:
                if (time() < 300) return;
                if (Math.abs(spark() - zone) > 13) finish(false);
                else if (++step >= 3) finish(true);
                else zone = 30 + random.nextInt(110);
                break;
            case WIRES:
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
            case ORDER:
                for (int i = 0; i < 6; i++) {
                    if (!in(mx, my, x + 22 + (i % 3) * 56, y + 30 + (i / 3) * 50, 40, 38)) continue;
                    if (order.get(i) != step) finish(false);
                    else if (++step >= 6) finish(true);
                }
                break;
            case CODE:
                for (int i = 0; i < 10; i++) {
                    if (!in(mx, my, x + 24 + (i % 5) * 32, y + 48 + (i / 5) * 36, 26, 28)) continue;
                    if (order.get(step) != i) finish(false);
                    else if (++step >= 6) finish(true);
                }
                break;
            case MEMORY:
                if (time() < 2000) return;
                for (int i = 0; i < 9; i++) {
                    if (!in(mx, my, x + 52 + (i % 3) * 34, y + 24 + (i / 3) * 34, 30, 30)) continue;
                    if (order.indexOf(i) >= 4) finish(false);
                    else step |= 1 << i;
                    if (Integer.bitCount(step) >= 4) finish(true);
                }
                break;
            case POPUPS:
                if (in(mx, my, x + targetX + 49, y + targetY, 13, 12)) {
                    if (++step >= 5) finish(true);
                    else moveTarget();
                }
                break;
            case PRESSURE:
                holding = true;
                break;
            case SWITCHES: {
                int now = 0;
                for (int i = 0; i < 6; i++) {
                    if (in(mx, my, x + 16 + i * 29, y + 70, 22, 46)) value[i] ^= 1;
                    now |= value[i] << i;
                }
                if (now == answer) finish(true);
                break;
            }
            case DIALS: {
                boolean all = true;
                for (int i = 0; i < 6; i++) {
                    if (in(mx, my, x + 22 + (i % 3) * 56, y + 26 + (i / 3) * 52, 40, 40)) value[i] = (value[i] + 1) % 4;
                    all &= value[i] == 0;
                }
                if (all) finish(true);
                break;
            }
            case PUMP:
                if (in(mx, my, x + 60, y + 80, 80, 40)) level += 0.09F;
                if (level >= 1) finish(true);
                break;
            case TARGETS:
                if (in(mx, my, x + targetX, y + targetY, 24, 24)) {
                    if (++step >= 7) finish(true);
                    else moveTarget();
                }
                break;
            case ODD:
                for (int i = 0; i < 20; i++) {
                    if (!in(mx, my, x + 14 + (i % 5) * 35, y + 22 + (i / 5) * 28, 30, 24)) continue;
                    if (i != answer) finish(false);
                    else if (++step >= 3) finish(true);
                    else newOdd();
                    break;
                }
                break;
            case SIMON:
                if (time() < 3000) return;
                for (int i = 0; i < 4; i++) {
                    if (!in(mx, my, x + 45 + (i % 2) * 60, y + 24 + (i / 2) * 54, 50, 48)) continue;
                    if (value[step] != i) finish(false);
                    else if (++step >= 4) finish(true);
                }
                break;
            case MATH:
                for (int i = 0; i < 4; i++) {
                    if (!in(mx, my, x + 14 + i * 45, y + 75, 38, 30)) continue;
                    if (value[i] != answer) finish(false);
                    else if (++step >= 3) finish(true);
                    else newSum();
                    break;
                }
                break;
            case SORT:
                for (int i = 0; i < 6; i++) {
                    if (!in(mx, my, x + 16 + i * 29, y + 30, 22, 100)) continue;
                    if (order.get(i) != step) finish(false);
                    else if (++step >= 6) finish(true);
                }
                break;
            default:
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
