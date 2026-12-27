package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.resources.I18n;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.IRenderFactory;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;

import java.io.IOException;

public class ClientProxy extends CommonProxy {
    private static PacketState state = new PacketState();
    private static float work;
    private static boolean workComputer;
    private static long workTime;

    @Override
    public void preInit() {
        MinecraftForge.EVENT_BUS.register(this);
        RenderingRegistry.registerEntityRenderingHandler(EntitySeat.class, new IRenderFactory<EntitySeat>() {
            @Override
            public Render<? super EntitySeat> createRenderFor(RenderManager manager) {
                return new Render<EntitySeat>(manager) {
                    @Override
                    public void doRender(EntitySeat e, double x, double y, double z, float yaw, float partial) {
                    }

                    @Override
                    protected ResourceLocation getEntityTexture(EntitySeat e) {
                        return null;
                    }
                };
            }
        });
    }

    @Override
    public void openPanel() {
        Minecraft.getMinecraft().displayGuiScreen(new PanelGui());
    }

    @Override
    public void state(final PacketState message) {
        Minecraft.getMinecraft().addScheduledTask(new Runnable() {
            @Override
            public void run() {
                state = message;
                if (message.work >= 0) {
                    work = message.work;
                    workComputer = message.computer;
                    workTime = Minecraft.getSystemTime();
                }
            }
        });
    }

    @SubscribeEvent
    public void models(ModelRegistryEvent e) {
        Block[] blocks = {ManiakMod.generator, ManiakMod.computer, ManiakMod.locker};
        for (Block b : blocks) model(Item.getItemFromBlock(b));
        Item[] items = {ManiakMod.gatePlacer, ManiakMod.panel, ManiakMod.stunner, ManiakMod.toolbox, ManiakMod.hackchip};
        for (Item i : items) model(i);
    }

    private static void model(Item item) {
        ModelLoader.setCustomModelResourceLocation(item, 0,
                new ModelResourceLocation(item.getRegistryName(), "inventory"));
    }

    @SubscribeEvent
    public void disconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent e) {
        state = new PacketState();
        workTime = 0;
    }

    /** Players hidden in lockers are not drawn at all (no armor, items or name). */
    @SubscribeEvent
    public void hide(RenderPlayerEvent.Pre e) {
        if (e.getEntityPlayer().getRidingEntity() instanceof EntitySeat) e.setCanceled(true);
    }

    @SubscribeEvent
    public void vanillaTab(RenderGameOverlayEvent.Pre e) {
        if (e.getType() == RenderGameOverlayEvent.ElementType.PLAYER_LIST) e.setCanceled(true);
    }

    @SubscribeEvent
    public void hud(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        int w = e.getResolution().getScaledWidth();
        int h = e.getResolution().getScaledHeight();
        topBar(mc.fontRenderer, w);
        if (Minecraft.getSystemTime() - workTime < 400) {
            int x = w / 2 - 60, y = h / 2 + 20;
            Gui.drawRect(x - 1, y - 1, x + 121, y + 9, 0xC0000000);
            Gui.drawRect(x, y, x + (int) (120 * work), y + 8, workComputer ? 0xFF33CC55 : 0xFFFFB000);
            center(mc.fontRenderer, I18n.format(workComputer ? "maniak.hud.hacking" : "maniak.hud.repairing",
                    (int) (work * 100)), w / 2, y + 12, 0xFFFFFF);
        }
        if (mc.gameSettings.keyBindPlayerList.isKeyDown()) tab(mc.fontRenderer, w);
    }

    /** Generators first; once all are repaired, one numbered cell per computer. */
    private static void topBar(FontRenderer font, int screen) {
        boolean gens = state.genDone < state.genTotal;
        int total = gens ? state.genTotal : state.pcTotal;
        int done = gens ? state.genDone : state.pcDone;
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

    private static void tab(FontRenderer font, int screen) {
        int width = 130, top = 32;
        for (int column = 0; column < 2; column++) {
            boolean alive = column == 0;
            int x = screen / 2 + (alive ? -width - 4 : 4);
            int count = 0;
            for (PacketState.Entry p : state.players) if (p.alive == alive) count++;
            Gui.drawRect(x, top, x + width, top + 13, 0xE0000000);
            center(font, I18n.format(alive ? "maniak.tab.alive" : "maniak.tab.dead", count),
                    x + width / 2, top + 3, alive ? 0x55FF55 : 0xFF5555);
            int y = top + 15;
            for (PacketState.Entry p : state.players) {
                if (p.alive != alive) continue;
                // dead players get a darker bar
                int color = alive ? p.color : (p.color >> 1) & 0x7F7F7F;
                Gui.drawRect(x, y, x + width, y + 12, 0xFF000000 | color);
                font.drawStringWithShadow(p.name, x + 4, y + 2, alive ? 0xFFFFFF : 0xAAAAAA);
                y += 14;
            }
        }
    }

    private static void center(FontRenderer font, String text, int x, int y, int color) {
        font.drawStringWithShadow(text, x - font.getStringWidth(text) / 2, y, color);
    }

    /** Control panel with the reset button. */
    private static class PanelGui extends GuiScreen {
        @Override
        public void initGui() {
            GuiButton reset = new GuiButton(1, width / 2 - 80, height / 2 + 18, 160, 20, I18n.format("maniak.panel.reset"));
            reset.enabled = mc.player.isCreative();
            buttonList.add(reset);
            buttonList.add(new GuiButton(0, width / 2 - 80, height / 2 + 42, 160, 20, I18n.format("gui.done")));
        }

        @Override
        protected void actionPerformed(GuiButton button) throws IOException {
            if (button.id == 1) ManiakMod.net.sendToServer(new PacketAction());
            else mc.displayGuiScreen(null);
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partial) {
            drawDefaultBackground();
            int x = width / 2 - 98, y = height / 2 - 68;
            drawRect(x, y, x + 196, y + 140, 0xFF000000);
            drawRect(x + 1, y + 1, x + 195, y + 139, 0xFFC6C6C6);
            fontRenderer.drawString(I18n.format("maniak.panel.title"), x + 8, y + 8, 0x404040);
            fontRenderer.drawString(I18n.format("maniak.hud.generators", state.genDone, state.genTotal),
                    x + 8, y + 30, 0x404040);
            fontRenderer.drawString(I18n.format("maniak.hud.computers", state.pcDone, state.pcTotal),
                    x + 8, y + 44, 0x404040);
            super.drawScreen(mouseX, mouseY, partial);
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }
}
