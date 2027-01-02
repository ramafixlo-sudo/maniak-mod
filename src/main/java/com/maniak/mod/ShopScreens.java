package com.maniak.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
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
        int[] colors = {0xFFC9A818, 0xFF4B6B2F, 0xFF33384A, 0xFF14B8C4,
                0xFF1F3A8A, 0xFFE8E8E8, 0xFFB8452A, 0xFFE8761C, 0xFF202028, 0xFFC8CDD8, 0xFF9AA0A8, 0xFF7A3FA0, 0xFF7A1F1F, 0xFFD12F4A};
        for (int i = 0; i < Cosmetics.STYLES.length; i++) {
            if (item.key.startsWith(Cosmetics.STYLES[i])) return colors[i];
        }
        return 0xFF666666;
    }

    /** The wins shop: cases, single pieces and character upgrades. */
    public static class Store extends GuiScreen {
        private static final String[] UPGRADES = {"medic", "engineer", "runner"};
        private static final int ROWS = 6;
        private static int tab, page;
        private GuiTextField amount;

        @Override
        public void initGui() {
            buttonList.clear();
            int x = width / 2 - 150, y = height / 2 - 100;
            String[] tabs = {"cases", "items", "upgrades", "exchange"};
            for (int i = 0; i < 4; i++) {
                GuiButton b = new Ui.Button(i, x + 6 + i * 58, y + 36, 56, 20, I18n.format("maniak.shop.tab." + tabs[i]));
                b.enabled = tab != i;
                buttonList.add(b);
            }
            buttonList.add(new Ui.Button(9, x + 238, y + 36, 56, 20, I18n.format("maniak.wins.title")));
            buttonList.add(new Ui.Button(4, x + 6, y + 176, 140, 20, I18n.format("maniak.wardrobe.title")));
            buttonList.add(new Ui.Button(5, x + 154, y + 176, 140, 20, I18n.format("gui.done")));
            String typed = amount == null ? "1" : amount.getText();
            amount = new GuiTextField(0, fontRenderer, x + 100, y + 90, 100, 18);
            amount.setMaxStringLength(6);
            amount.setText(typed);
            amount.setFocused(true);
            if (tab == 3) {
                buttonList.add(new Ui.Button(30, x + 40, y + 130, 105, 20, I18n.format("maniak.shop.exchange")));
                buttonList.add(new Ui.Button(31, x + 155, y + 130, 105, 20, I18n.format("maniak.shop.exchangeall")));
            } else if (tab == 0) {
                buttonList.add(new Ui.Button(10, x + 30, y + 140, 100, 20,
                        I18n.format("maniak.shop.buy", ManiakConfig.accessoryCaseCoins)));
                buttonList.add(new Ui.Button(11, x + 170, y + 140, 100, 20,
                        I18n.format("maniak.shop.buy", ManiakConfig.clothingCaseCoins)));
            } else if (tab == 1) {
                for (int row = 0; row < ROWS; row++) {
                    int id = page * ROWS + row;
                    if (id >= Cosmetics.ALL.size()) break;
                    int price = Cosmetics.ALL.get(id).clothing ? ManiakConfig.clothingCoins : ManiakConfig.accessoryCoins;
                    buttonList.add(new Ui.Button(100 + id, x + 214, y + 60 + row * 16, 80, 16,
                            I18n.format("maniak.shop.price", price)));
                }
                buttonList.add(new Ui.Button(6, x + 6, y + 156, 30, 18, "<"));
                buttonList.add(new Ui.Button(7, x + 264, y + 156, 30, 18, ">"));
            } else if (tab == 2) {
                for (int i = 0; i < 3; i++) {
                    buttonList.add(new Ui.Button(20 + i, x + 214, y + 66 + i * 34, 80, 20,
                            I18n.format("maniak.shop.price", ManiakConfig.upgradeCoins)));
                }
            }
        }

        @Override
        public void updateScreen() {
            // grey out what is already owned or maxed
            for (GuiButton b : buttonList) {
                if (b.id >= 100) b.enabled = !Cosmetics.has(ClientProxy.state.owned, b.id - 100);
                if (b.id >= 20 && b.id < 23) b.enabled = ClientProxy.state.upgrades[b.id - 20] < 10;
            }
        }

        @Override
        protected void actionPerformed(GuiButton b) throws IOException {
            int pages = (Cosmetics.ALL.size() + ROWS - 1) / ROWS;
            if (b.id >= 100) ManiakMod.net.sendToServer(new PacketAction(PacketAction.BUY_ITEM, b.id - 100));
            else if (b.id == 30) exchange(typed());
            else if (b.id == 31) exchange(ClientProxy.state.myWins);
            else if (b.id >= 20) ManiakMod.net.sendToServer(new PacketAction(PacketAction.UPGRADE, b.id - 20));
            else if (b.id >= 10) ManiakMod.net.sendToServer(new PacketAction(PacketAction.BUY, b.id - 10));
            else if (b.id < 4) {
                tab = b.id;
                initGui();
            } else if (b.id == 9) mc.displayGuiScreen(new Screens.Wins());
            else if (b.id == 4) mc.displayGuiScreen(new Wardrobe());
            else if (b.id == 5) mc.displayGuiScreen(null);
            else {
                page = (page + (b.id == 6 ? pages - 1 : 1)) % pages;
                initGui();
            }
        }

        private int typed() {
            try {
                return Integer.parseInt(amount.getText());
            } catch (NumberFormatException e) {
                return 0;
            }
        }

        private void exchange(int wins) {
            if (wins > 0) ManiakMod.net.sendToServer(new PacketAction(PacketAction.EXCHANGE, wins));
        }

        @Override
        protected void keyTyped(char c, int key) throws IOException {
            // digits and editing keys go to the field, the rest (Escape) to the screen
            if (tab == 3 && (Character.isDigit(c) || key == 14 || key == 203 || key == 205 || key == 211)) {
                amount.textboxKeyTyped(c, key);
            } else {
                super.keyTyped(c, key);
            }
        }

        @Override
        protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
            super.mouseClicked(mouseX, mouseY, button);
            if (tab == 3 && amount != null) amount.mouseClicked(mouseX, mouseY, button);
        }

        /** A case with metal corners, a lock and a light behind it. */
        private void caseIcon(int x, int y, int color) {
            float pulse = (float) Math.sin(Minecraft.getSystemTime() / 350D + x);
            Ui.glow(x + 30, y + 20, 48, color, 0.5F + 0.2F * pulse);
            Ui.tile(x, y + 12, 60, 30, color);
            Ui.tile(x - 2, y, 64, 14, color);
            for (int side = 0; side < 2; side++) {
                Ui.tile(x + 5 + side * 44, y, 6, 42, 0xFF8A8F9E);
            }
            Ui.tile(x + 23, y + 8, 14, 13, 0xFFE0B020);
            drawRect(x + 29, y + 13, x + 31, y + 18, 0xFF201808);
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partial) {
            Ui.dim(width, height);
            int x = width / 2 - 150, y = height / 2 - 100;
            Ui.window(fontRenderer, x, y, 300, 200, Ui.BLUE, I18n.format("maniak.shop.title"));
            Ui.inset(x + 3, y + 58, 294, 115);
            Hud.center(fontRenderer, I18n.format("maniak.shop.balance", ClientProxy.state.balance, ClientProxy.state.myWins),
                    x + 150, y + 22, 0xFFD700);
            if (tab == 0) {
                caseIcon(x + 50, y + 75, 0xFF7A4FC0);
                caseIcon(x + 190, y + 75, 0xFF2E8B57);
                Hud.center(fontRenderer, I18n.format("maniak.shop.accessories"), x + 80, y + 122, 0xFFFFFF);
                Hud.center(fontRenderer, I18n.format("maniak.shop.clothes"), x + 220, y + 122, 0xFFFFFF);
            } else if (tab == 1) {
                for (int row = 0; row < ROWS; row++) {
                    int id = page * ROWS + row;
                    if (id >= Cosmetics.ALL.size()) break;
                    Ui.row(x + 6, y + 60 + row * 16, 206, 16, 0x2A2C38);
                    Ui.tile(x + 10, y + 63 + row * 16, 6, 10, color(id));
                    fontRenderer.drawStringWithShadow(fontRenderer.trimStringToWidth(name(id), 190), x + 20, y + 64 + row * 16, 0xFFFFFF);
                }
                Hud.center(fontRenderer, (page + 1) + " / " + (Cosmetics.ALL.size() + ROWS - 1) / ROWS, x + 150, y + 161, 0xAAAAAA);
            } else if (tab == 3) {
                Hud.center(fontRenderer, I18n.format("maniak.shop.rate", ManiakConfig.coinsPerWin), x + 150, y + 68, 0xFFFFFF);
                amount.drawTextBox();
                Hud.center(fontRenderer, "= " + typed() * ManiakConfig.coinsPerWin, x + 150, y + 114, 0xFFD700);
                Hud.center(fontRenderer, I18n.format("maniak.shop.oneway"), x + 150, y + 158, 0xFF7777);
            } else {
                for (int i = 0; i < 3; i++) {
                    int level = ClientProxy.state.upgrades[i];
                    int rowY = y + 62 + i * 34;
                    fontRenderer.drawStringWithShadow(I18n.format("maniak.up." + UPGRADES[i]) + "  " + level + "/10",
                            x + 8, rowY, 0xFFFFFF);
                    fontRenderer.drawString(I18n.format("maniak.up." + UPGRADES[i] + ".info"), x + 8, rowY + 21, 0x999999);
                    for (int k = 0; k < 10; k++) {
                        Ui.tile(x + 8 + k * 20, rowY + 11, 18, 7, k < level ? 0xFF33CC55 : 0xFF404050);
                    }
                }
            }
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
            Ui.dim(width, height);
            float t = Math.min(1, (Minecraft.getSystemTime() - start) / (float) TIME);
            float eased = 1 - (1 - t) * (1 - t) * (1 - t);
            int shift = (int) (WINNER * CARD * eased);
            int y = height / 2 - 30;
            Ui.frame(-16, y - 2, width + 32, 64);
            if (t >= 1) Ui.glow(width / 2, y + 30, 120, color(cards[WINNER]), 0.8F);
            for (int i = 0; i < cards.length; i++) {
                int x = width / 2 - CARD / 2 + i * CARD - shift;
                if (x > width || x < -CARD) continue;
                Ui.tile(x + 2, y, CARD - 4, 60, color(cards[i]));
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
            return Cosmetics.ALL.get(id).slot == slot && Cosmetics.has(ClientProxy.state.owned, id);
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
            Ui.dim(width, height);
            int x = left(), y = top();
            Ui.window(fontRenderer, x, y, 320, 200, Ui.PURPLE, I18n.format("maniak.wardrobe.title"));
            for (int i = 0; i < Cosmetics.SLOTS; i++) {
                Ui.row(x + 4, y + 20 + i * 20, 70, 18, i == slot ? 0x2A55CC : 0x2A2C38);
                Hud.center(fontRenderer, I18n.format("maniak.slot." + Cosmetics.SLOT_NAMES[i]), x + 39, y + 25 + i * 20, 0xFFFFFF);
            }
            PacketState.Entry me = ClientProxy.state.entry(mc.player.getName());
            int[] ids = visible();
            for (int i = 0; i < ROWS; i++) {
                if (ids[i] < 0) continue;
                boolean worn = me != null && me.worn[slot] == ids[i] + 1;
                int rowY = y + 20 + i * 18;
                Ui.row(x + 200, rowY, 116, 17, worn ? 0x2E8B57 : 0x2A2C38);
                Ui.tile(x + 203, rowY + 3, 4, 11, color(ids[i]));
                fontRenderer.drawStringWithShadow(fontRenderer.trimStringToWidth(name(ids[i]), 106), x + 208, rowY + 4, 0xFFFFFF);
            }
            if (count() == 0) {
                Hud.center(fontRenderer, I18n.format("maniak.wardrobe.empty"), x + 258, y + 90, 0x888888);
            } else if (count() > ROWS) {
                Hud.center(fontRenderer, "< " + (page + 1) + " >", x + 258, y + 186, 0xFFFFFF);
            }
            Ui.inset(x + 80, y + 20, 114, 176);
            Ui.glow(x + 137, y + 178, 56, 0x8050E0, 0.55F);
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
