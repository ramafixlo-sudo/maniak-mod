package com.maniak.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.EntityLivingBase;

import java.io.IOException;
import java.util.Random;

public class ShopScreens {
    private static String name(int id) {
        Cosmetics.Item item = Cosmetics.ALL.get(id);
        if (!item.clothing) return I18n.format("maniak.cos." + item.key);
        String style = item.key.substring(0, item.key.indexOf('_'));
        return I18n.format("maniak.style." + style) + ": " + I18n.format("maniak.slot." + Cosmetics.SLOT_NAMES[item.slot]);
    }

    private static int color(int id) {
        Cosmetics.Item item = Cosmetics.ALL.get(id);
        if (!item.clothing) return 0xFF7A4FC0;
        int[] colors = {0xFFC9A818, 0xFF4B6B2F, 0xFF33384A, 0xFF14B8C4};
        for (int i = 0; i < Cosmetics.STYLES.length; i++) {
            if (item.key.startsWith(Cosmetics.STYLES[i])) return colors[i];
        }
        return 0xFF666666;
    }

    /** The wins shop: two cases. */
    public static class Store extends GuiScreen {
        @Override
        public void initGui() {
            int x = width / 2, y = height / 2;
            buttonList.add(new GuiButton(1, x - 110, y + 14, 100, 20,
                    I18n.format("maniak.shop.buy", ManiakConfig.accessoryCasePrice)));
            buttonList.add(new GuiButton(2, x + 10, y + 14, 100, 20,
                    I18n.format("maniak.shop.buy", ManiakConfig.clothingCasePrice)));
            buttonList.add(new GuiButton(3, x - 110, y + 46, 107, 20, I18n.format("maniak.wardrobe.title")));
            buttonList.add(new GuiButton(4, x + 3, y + 46, 107, 20, I18n.format("maniak.wins.title")));
        }

        @Override
        protected void actionPerformed(GuiButton b) throws IOException {
            if (b.id <= 2) ManiakMod.net.sendToServer(new PacketAction(PacketAction.BUY, b.id - 1));
            else if (b.id == 3) mc.displayGuiScreen(new Wardrobe());
            else mc.displayGuiScreen(new Screens.Wins());
        }

        private void caseIcon(int x, int y, int color) {
            drawRect(x, y, x + 60, y + 40, color);
            drawRect(x, y, x + 60, y + 12, 0x60FFFFFF);
            drawRect(x, y + 11, x + 60, y + 13, 0xFF202020);
            drawRect(x + 25, y + 8, x + 35, y + 19, 0xFFFFD700);
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partial) {
            drawDefaultBackground();
            int x = width / 2, y = height / 2;
            drawRect(x - 120, y - 80, x + 120, y + 74, 0xF0101018);
            drawRect(x - 120, y - 80, x + 120, y - 62, 0xFF2A55CC);
            Hud.center(fontRenderer, I18n.format("maniak.shop.title"), x, y - 75, 0xFFFFFF);
            Hud.center(fontRenderer, I18n.format("maniak.shop.balance", ClientProxy.state.balance), x, y - 56, 0xFFD700);
            caseIcon(x - 90, y - 40, 0xFF7A4FC0);
            caseIcon(x + 30, y - 40, 0xFF2E8B57);
            Hud.center(fontRenderer, I18n.format("maniak.shop.accessories"), x - 60, y + 3, 0xFFFFFF);
            Hud.center(fontRenderer, I18n.format("maniak.shop.clothes"), x + 60, y + 3, 0xFFFFFF);
            super.drawScreen(mouseX, mouseY, partial);
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }

    /** Roulette that stops on the item the server already picked. */
    public static class Opening extends GuiScreen {
        private static final int CARD = 74, WINNER = 30, TIME = 3500;
        private final int[] cards = new int[WINNER + 6];
        private final boolean duplicate;
        private final long start = Minecraft.getSystemTime();

        public Opening(int id, boolean duplicate, boolean clothing) {
            this.duplicate = duplicate;
            Random random = new Random();
            for (int i = 0; i < cards.length; i++) {
                do {
                    cards[i] = random.nextInt(Cosmetics.ALL.size());
                } while (Cosmetics.ALL.get(cards[i]).clothing != clothing);
            }
            cards[WINNER] = id;
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partial) {
            drawDefaultBackground();
            float t = Math.min(1, (Minecraft.getSystemTime() - start) / (float) TIME);
            float eased = 1 - (1 - t) * (1 - t) * (1 - t);
            int shift = (int) (WINNER * CARD * eased);
            int y = height / 2 - 30;
            drawRect(0, y - 4, width, y + 64, 0xE0000000);
            for (int i = 0; i < cards.length; i++) {
                int x = width / 2 - CARD / 2 + i * CARD - shift;
                if (x > width || x < -CARD) continue;
                drawRect(x + 2, y, x + CARD - 2, y + 60, color(cards[i]));
                String[] words = name(cards[i]).split(": ");
                for (int line = 0; line < words.length; line++) {
                    Hud.center(fontRenderer, fontRenderer.trimStringToWidth(words[line], CARD - 6),
                            x + CARD / 2, y + 20 + line * 11, 0xFFFFFF);
                }
            }
            drawRect(width / 2 - 1, y - 8, width / 2 + 1, y + 68, 0xFFFFD700);
            if (t >= 1) {
                Hud.center(fontRenderer, name(cards[WINNER]), width / 2, y + 76, 0xFFD700);
                Hud.center(fontRenderer, I18n.format(duplicate ? "maniak.shop.duplicate" : "maniak.shop.new"),
                        width / 2, y + 90, duplicate ? 0xAAAAAA : 0x55FF55);
            }
        }

        @Override
        protected void mouseClicked(int x, int y, int button) throws IOException {
            if (Minecraft.getSystemTime() - start > TIME) mc.displayGuiScreen(new Store());
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }

    /** Drag the model to turn it; click an owned piece to put it on or off. */
    public static class Wardrobe extends GuiScreen {
        private static final int ROWS = 9;
        private float angle = 20;
        private int slot, page, lastX;
        private boolean dragging;

        private int left() {
            return width / 2 - 160;
        }

        private int top() {
            return height / 2 - 100;
        }

        private int count() {
            int n = 0;
            for (int i = 0; i < Cosmetics.ALL.size(); i++) if (owned(i)) n++;
            return n;
        }

        private boolean owned(int id) {
            return Cosmetics.ALL.get(id).slot == slot && (ClientProxy.state.owned & (1L << id)) != 0;
        }

        private int[] visible() {
            int[] ids = new int[ROWS];
            java.util.Arrays.fill(ids, -1);
            int n = 0;
            for (int i = 0; i < Cosmetics.ALL.size(); i++) {
                if (!owned(i)) continue;
                if (n >= page * ROWS && n < (page + 1) * ROWS) ids[n - page * ROWS] = i;
                n++;
            }
            return ids;
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partial) {
            drawDefaultBackground();
            int x = left(), y = top();
            drawRect(x, y, x + 320, y + 200, 0xF0101018);
            drawRect(x, y, x + 320, y + 16, 0xFF2A55CC);
            Hud.center(fontRenderer, I18n.format("maniak.wardrobe.title"), x + 160, y + 4, 0xFFFFFF);
            for (int i = 0; i < Cosmetics.SLOTS; i++) {
                drawRect(x + 4, y + 20 + i * 20, x + 74, y + 38 + i * 20, i == slot ? 0xFF2A55CC : 0xFF303040);
                Hud.center(fontRenderer, I18n.format("maniak.slot." + Cosmetics.SLOT_NAMES[i]), x + 39, y + 25 + i * 20, 0xFFFFFF);
            }
            PacketState.Entry me = ClientProxy.state.entry(mc.player.getName());
            int[] ids = visible();
            for (int i = 0; i < ROWS; i++) {
                if (ids[i] < 0) continue;
                boolean worn = me != null && me.worn[slot] == ids[i] + 1;
                int rowY = y + 20 + i * 18;
                drawRect(x + 200, rowY, x + 316, rowY + 16, worn ? 0xFF2E8B57 : 0xFF303040);
                drawRect(x + 201, rowY + 1, x + 205, rowY + 15, color(ids[i]));
                fontRenderer.drawStringWithShadow(fontRenderer.trimStringToWidth(name(ids[i]), 106), x + 208, rowY + 4, 0xFFFFFF);
            }
            if (count() == 0) {
                Hud.center(fontRenderer, I18n.format("maniak.wardrobe.empty"), x + 258, y + 90, 0x888888);
            } else if (count() > ROWS) {
                Hud.center(fontRenderer, "< " + (page + 1) + " >", x + 258, y + 186, 0xFFFFFF);
            }
            drawRect(x + 80, y + 20, x + 194, y + 196, 0xFF202030);
            if (me != null && (me.team == 0 || me.morphed)) {
                Hud.center(fontRenderer, I18n.format("maniak.msg.survivoronly"), x + 137, y + 24, 0xFF5555);
            }
            model(x + 137, y + 180, 70, mc.player);
        }

        private void model(int x, int y, int scale, EntityLivingBase e) {
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.enableColorMaterial();
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, 100);
            GlStateManager.scale(-scale, scale, scale);
            GlStateManager.rotate(180, 0, 0, 1);
            float body = e.renderYawOffset, yaw = e.rotationYaw, pitch = e.rotationPitch;
            float head = e.rotationYawHead, previous = e.prevRotationYawHead;
            RenderHelper.enableStandardItemLighting();
            e.renderYawOffset = e.rotationYaw = e.rotationYawHead = e.prevRotationYawHead = angle;
            e.rotationPitch = 0;
            RenderManager manager = Minecraft.getMinecraft().getRenderManager();
            manager.setPlayerViewY(180);
            manager.setRenderShadow(false);
            manager.renderEntity(e, 0, 0, 0, 0, 1, false);
            manager.setRenderShadow(true);
            e.renderYawOffset = body;
            e.rotationYaw = yaw;
            e.rotationPitch = pitch;
            e.rotationYawHead = head;
            e.prevRotationYawHead = previous;
            GlStateManager.popMatrix();
            RenderHelper.disableStandardItemLighting();
            GlStateManager.disableRescaleNormal();
            GlStateManager.setActiveTexture(OpenGlHelper.lightmapTexUnit);
            GlStateManager.disableTexture2D();
            GlStateManager.setActiveTexture(OpenGlHelper.defaultTexUnit);
        }

        @Override
        protected void mouseClicked(int mx, int my, int button) throws IOException {
            int x = left(), y = top();
            if (mx >= x + 80 && mx < x + 194 && my >= y + 20 && my < y + 196) {
                dragging = true;
                lastX = mx;
            }
            for (int i = 0; i < Cosmetics.SLOTS; i++) {
                if (mx >= x + 4 && mx < x + 74 && my >= y + 20 + i * 20 && my < y + 38 + i * 20) {
                    slot = i;
                    page = 0;
                }
            }
            if (mx >= x + 200 && mx < x + 316) {
                int[] ids = visible();
                int row = (my - y - 20) / 18;
                if (my >= y + 20 && row < ROWS && ids[row] >= 0) {
                    ManiakMod.net.sendToServer(new PacketAction(PacketAction.EQUIP, ids[row]));
                }
                if (my >= y + 183 && count() > ROWS) page = (page + 1) % ((count() + ROWS - 1) / ROWS);
            }
        }

        @Override
        protected void mouseClickMove(int mx, int my, int button, long time) {
            if (dragging) {
                angle -= (mx - lastX) * 2;
                lastX = mx;
            }
        }

        @Override
        protected void mouseReleased(int mx, int my, int state) {
            dragging = false;
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }
}
