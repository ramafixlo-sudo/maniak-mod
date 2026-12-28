package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.MovementInput;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.InputUpdateEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import org.lwjgl.input.Keyboard;

public class ClientProxy extends CommonProxy {
    static PacketState state = new PacketState();
    static float work;
    static boolean workComputer;
    static long workTime;
    /** Dropped item under the crosshair. */
    static EntityItem aimed;

    private final KeyBinding winsKey = new KeyBinding("key.maniak.shop", Keyboard.KEY_K, "Maniak");
    private final KeyBinding wardrobeKey = new KeyBinding("key.maniak.wardrobe", Keyboard.KEY_G, "Maniak");
    private final KeyBinding crawlKey = new KeyBinding("key.maniak.crawl", Keyboard.KEY_Z, "Maniak");
    private boolean rotated;

    @Override
    public void preInit() {
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new Hud());
        MinecraftForge.EVENT_BUS.register(new WorldFx());
        RenderingRegistry.registerEntityRenderingHandler(EntitySeat.class, manager -> new Render<EntitySeat>(manager) {
            @Override
            public void doRender(EntitySeat e, double x, double y, double z, float yaw, float partial) {
            }

            @Override
            protected ResourceLocation getEntityTexture(EntitySeat e) {
                return null;
            }
        });
        RenderingRegistry.registerEntityRenderingHandler(EntityItem.class, RenderDropped::new);
    }

    @Override
    public void init() {
        ClientRegistry.registerKeyBinding(winsKey);
        ClientRegistry.registerKeyBinding(wardrobeKey);
        ClientRegistry.registerKeyBinding(crawlKey);
        for (RenderPlayer render : Minecraft.getMinecraft().getRenderManager().getSkinMap().values()) {
            render.addLayer(new LayerAccessories(render));
        }
    }

    @Override
    public void openPanel() {
        Minecraft.getMinecraft().displayGuiScreen(new Screens.Panel());
    }

    @Override
    public boolean isCrawling(EntityPlayer player) {
        PacketState.Entry e = state.entry(player.getName());
        return e != null && e.crawl;
    }

    @Override
    public void state(final PacketState message) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            state = message;
            if (message.work >= 0) {
                work = message.work;
                workComputer = message.computer;
                workTime = Minecraft.getSystemTime();
            }
        });
    }

    @Override
    public void effect(final PacketEffect m) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            if (m.type == PacketEffect.GAME) {
                mc.displayGuiScreen(new GuiMinigame(m.value));
            } else if (m.type == PacketEffect.SCREAM) {
                Hud.screamUntil = Minecraft.getSystemTime() + 1500;
            } else if (m.type == PacketEffect.CASE) {
                mc.displayGuiScreen(new ShopScreens.Opening(m.value, m.x > 0, m.y > 0));
            } else if (m.type == PacketEffect.HURT) {
                if (mc.currentScreen instanceof GuiMinigame) mc.displayGuiScreen(null);
            } else {
                WorldFx.add(m);
            }
        });
    }

    @SubscribeEvent
    public void models(ModelRegistryEvent e) {
        for (Block b : ManiakMod.itemBlocks()) model(Item.getItemFromBlock(b), 0, b.getRegistryName().toString());
        for (Item i : ManiakMod.plainItems()) model(i, 0, i.getRegistryName().toString());
        model(ManiakMod.stunner, 1, ManiakMod.ID + ":stunner_dead");
    }

    private static void model(Item item, int meta, String name) {
        ModelLoader.setCustomModelResourceLocation(item, meta, new ModelResourceLocation(name, "inventory"));
    }

    @SubscribeEvent
    public void disconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent e) {
        state = new PacketState();
        workTime = 0;
        WorldFx.clear();
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (e.phase != TickEvent.Phase.END || mc.player == null) return;
        aimed = findItem(mc);
        if (state.playing && state.exhausted) mc.player.setSprinting(false);
        WorldFx.tick(mc);
    }

    /** Items cannot be targeted in vanilla, so trace them ourselves. */
    private static EntityItem findItem(Minecraft mc) {
        if (mc.player.isSpectator()) return null;
        Vec3d eye = mc.player.getPositionEyes(1F);
        double reach = 4;
        RayTraceResult wall = mc.world.rayTraceBlocks(eye, eye.add(mc.player.getLook(1F).scale(reach)), false, true, false);
        if (wall != null) reach = eye.distanceTo(wall.hitVec) + 0.3;
        Vec3d end = eye.add(mc.player.getLook(1F).scale(reach));
        EntityItem best = null;
        double bestDistance = reach;
        for (EntityItem item : mc.world.getEntitiesWithinAABB(EntityItem.class,
                mc.player.getEntityBoundingBox().grow(5))) {
            AxisAlignedBB box = item.getEntityBoundingBox().grow(0.12, 0.05, 0.12);
            RayTraceResult hit = box.calculateIntercept(eye, end);
            if (hit != null && eye.distanceTo(hit.hitVec) < bestDistance) {
                best = item;
                bestDistance = eye.distanceTo(hit.hitVec);
            }
        }
        return best;
    }

    @SubscribeEvent
    public void mouse(MouseEvent e) {
        if (e.getButton() == 1 && e.isButtonstate() && aimed != null && Minecraft.getMinecraft().currentScreen == null) {
            ManiakMod.net.sendToServer(new PacketAction(PacketAction.PICKUP, aimed.getEntityId()));
            e.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void key(InputEvent.KeyInputEvent e) {
        if (winsKey.isPressed()) Minecraft.getMinecraft().displayGuiScreen(new ShopScreens.Store());
        if (wardrobeKey.isPressed()) Minecraft.getMinecraft().displayGuiScreen(new ShopScreens.Wardrobe());
        if (crawlKey.isPressed()) ManiakMod.net.sendToServer(new PacketAction(PacketAction.CRAWL, 0));
    }

    @SubscribeEvent
    public void movement(InputUpdateEvent e) {
        MovementInput input = e.getMovementInput();
        boolean downed = state.playing && state.downSeconds > 0;
        if (downed || state.frozen) {
            input.moveForward = 0;
            input.moveStrafe = 0;
            input.jump = false;
        }
        if (state.playing && state.lives <= 1) input.jump = false;
        if (isCrawling(e.getEntityPlayer())) {
            input.jump = false;
            input.sneak = false;
            input.moveForward *= 0.5F;
            input.moveStrafe *= 0.5F;
        }
    }

    /** Camera sway while crawling. */
    @SubscribeEvent
    public void camera(EntityViewRenderEvent.CameraSetup e) {
        Entity view = e.getEntity();
        if (view instanceof EntityPlayer && isCrawling((EntityPlayer) view)) {
            EntityPlayer p = (EntityPlayer) view;
            e.setRoll(e.getRoll() + (float) Math.sin(p.distanceWalkedModified * 5) * 4F);
        }
    }

    /** Hidden players are not drawn; downed and crawling ones lie flat. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void renderPre(RenderPlayerEvent.Pre e) {
        EntityPlayer p = e.getEntityPlayer();
        if (p.getRidingEntity() instanceof EntitySeat) {
            e.setCanceled(true);
            return;
        }
        PacketState.Entry entry = state.entry(p.getName());
        boolean prone = entry != null && (entry.downed || entry.crawl);
        float sink = WorldFx.sink(p.getEntityId());
        rotated = prone || sink > 0;
        if (!rotated) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(e.getX(), e.getY() - sink, e.getZ());
        if (prone) {
            float yaw = ((AbstractClientPlayer) p).renderYawOffset;
            GlStateManager.translate(0, 0.25, 0);
            GlStateManager.rotate(-yaw, 0, 1, 0);
            GlStateManager.rotate(90, 1, 0, 0);
            GlStateManager.translate(0, -0.9, 0);
            GlStateManager.rotate(yaw, 0, 1, 0);
        }
        GlStateManager.translate(-e.getX(), -e.getY(), -e.getZ());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void renderPost(RenderPlayerEvent.Post e) {
        if (rotated) {
            GlStateManager.popMatrix();
            rotated = false;
        }
    }
}
