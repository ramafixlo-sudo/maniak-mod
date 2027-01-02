package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.EnumHand;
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
import net.minecraftforge.fml.common.Loader;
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

    private final KeyBinding shopKey = new KeyBinding("key.maniak.shop", Keyboard.KEY_K, "Maniak");
    private final KeyBinding wardrobeKey = new KeyBinding("key.maniak.wardrobe", Keyboard.KEY_G, "Maniak");
    private final KeyBinding crawlKey = new KeyBinding("key.maniak.crawl", Keyboard.KEY_Z, "Maniak");
    private final KeyBinding lobbyKey = new KeyBinding("key.maniak.lobby", Keyboard.KEY_L, "Maniak");
    private static final KeyBinding skinKey = new KeyBinding("maniak.key.skin", Keyboard.KEY_J, "Maniak");
    private final KeyBinding attackKey = new KeyBinding("key.maniak.attack", Keyboard.KEY_R, "Maniak");

    /** Own player model, used when another mod would hide our poses or cosmetics. */
    private RenderBody normal, slim;
    private boolean pushed;

    @Override
    public void preInit() {
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new Hud());
        MinecraftForge.EVENT_BUS.register(new WorldFx());
        MinecraftForge.EVENT_BUS.register(new SackFx());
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
        RenderingRegistry.registerEntityRenderingHandler(EntityCollector.class, RenderCollector::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityHookSeat.class, manager -> new Render<EntityHookSeat>(manager) {
            @Override
            public void doRender(EntityHookSeat e, double x, double y, double z, float yaw, float partial) {
            }

            @Override
            protected ResourceLocation getEntityTexture(EntityHookSeat e) {
                return null;
            }
        });
        RenderingRegistry.registerEntityRenderingHandler(EntityCoaster.class, RenderRides.Cart::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityHeli.class, RenderRides.Heli::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityRide.class, manager -> new Render<EntityRide>(manager) {
            @Override
            public void doRender(EntityRide e, double x, double y, double z, float yaw, float partial) {
            }

            @Override
            protected ResourceLocation getEntityTexture(EntityRide e) {
                return null;
            }
        });
        RenderingRegistry.registerEntityRenderingHandler(EntityBot.class, manager -> new RenderBody(manager, false));
    }

    @Override
    public void init() {
        ClientRegistry.registerKeyBinding(shopKey);
        ClientRegistry.registerKeyBinding(wardrobeKey);
        ClientRegistry.registerKeyBinding(crawlKey);
        ClientRegistry.registerKeyBinding(attackKey);
        ClientRegistry.registerKeyBinding(lobbyKey);
        ClientRegistry.registerKeyBinding(skinKey);
        ClientRegistry.bindTileEntitySpecialRenderer(TileGate.class, new RenderGate());
        ClientRegistry.bindTileEntitySpecialRenderer(TileFerris.class, new RenderRides.Ferris());
        ClientRegistry.bindTileEntitySpecialRenderer(TileMonitor.class, new RenderRides.Monitor());
        for (RenderPlayer render : Minecraft.getMinecraft().getRenderManager().getSkinMap().values()) {
            render.addLayer(new LayerAccessories(render, render.getMainModel()));
        }
    }

    @Override
    public void lobby(final PacketLobby message) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            boolean opened = message.open && !GuiLobby.state.open;
            GuiLobby.state = message;
            if (!message.roll.isEmpty()) {
                mc.displayGuiScreen(new GuiRoulette(message.names, message.roll));
                return;
            }
            if (mc.currentScreen instanceof GuiLobby) {
                if (!message.open) mc.displayGuiScreen(null);
            } else if (message.open && (opened || message.show)) {
                mc.displayGuiScreen(new GuiLobby());
            }
        });
    }

    @SubscribeEvent
    public void inventory(net.minecraftforge.client.event.GuiOpenEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null || mc.player.isCreative() || mc.player.isSpectator()
                || !(e.getGui() instanceof net.minecraft.client.gui.inventory.GuiInventory)) return;
        e.setGui(new GuiSlimInventory(mc.player));
    }

    /** The creative windows have see-through textures of our own; make sure they blend. */
    @SubscribeEvent
    public void blend(net.minecraftforge.client.event.GuiScreenEvent.BackgroundDrawnEvent e) {
        if (e.getGui() instanceof net.minecraft.client.gui.inventory.GuiContainerCreative) GlStateManager.enableBlend();
    }

    @Override
    public void openMacro(net.minecraft.util.math.BlockPos pos) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.displayGuiScreen(new GuiMacro(pos, mc.world.getTileEntity(pos)));
    }

    @Override
    public Object gui(int id, EntityPlayer player, net.minecraft.entity.Entity target) {
        if (id != GuiHandler.BOT) return new GuiStash(player, id == GuiHandler.LOOT ? "maniak.loot.title" : "maniak.kit.title");
        return target instanceof EntityBot ? new GuiBot(player, (EntityBot) target) : null;
    }

    @Override
    public void openRadio() {
        Minecraft.getMinecraft().displayGuiScreen(new GuiRadio());
    }

    @Override
    public void openWardrobe() {
        Minecraft.getMinecraft().displayGuiScreen(new ShopScreens.Wardrobe());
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
            } else if (m.type == PacketEffect.BANNER) {
                Hud.bannerDone = m.value;
                Hud.bannerTotal = (int) m.x;
                Hud.bannerStart = Minecraft.getSystemTime();
            } else if (m.type == PacketEffect.INTRO) {
                Intro.start = Minecraft.getSystemTime();
                mc.displayGuiScreen(null);
            } else if (m.type == PacketEffect.PEPPER) {
                Hud.pepperUntil = Minecraft.getSystemTime() + 6000;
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
        Minecraft mc = Minecraft.getMinecraft();
        if (shopKey.isPressed()) mc.displayGuiScreen(new ShopScreens.Store());
        if (wardrobeKey.isPressed()) mc.displayGuiScreen(new ShopScreens.Wardrobe());
        if (lobbyKey.isPressed()) ManiakMod.net.sendToServer(new PacketAction(PacketAction.LOBBY, 0));
        if (skinKey.isPressed()) ManiakMod.net.sendToServer(new PacketAction(PacketAction.SKIN, 0));
        if (attackKey.isPressed() && mc.player != null && mc.player.isSpectator()) {
            ManiakMod.net.sendToServer(new PacketAction(PacketAction.SPECTATE, 0));
        }
        if (crawlKey.isPressed()) ManiakMod.net.sendToServer(new PacketAction(PacketAction.CRAWL, 0));
        if (attackKey.isPressed() && mc.player != null) {
            PacketState.Entry me = state.entry(mc.player.getName());
            if (me != null && (me.capture == Capture.SACK || me.capture == Capture.HOOK)) {
                ManiakMod.net.sendToServer(new PacketAction(PacketAction.ESCAPE, 0));
            } else if (me != null && me.team == 1 && state.frozen) {
                ManiakMod.net.sendToServer(new PacketAction(PacketAction.ESCAPE, 0));
            } else if (me != null && me.team == 0) {
                mc.player.swingArm(EnumHand.MAIN_HAND);
                ManiakMod.net.sendToServer(new PacketAction(PacketAction.ATTACK, 0));
            }
        }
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

    /** Camera sway: gentle when walking, stronger when running, widest when crawling. */
    @SubscribeEvent
    public void camera(EntityViewRenderEvent.CameraSetup e) {
        Entity view = e.getEntity();
        if (!(view instanceof EntityPlayer) || Minecraft.getMinecraft().gameSettings.thirdPersonView != 0) return;
        EntityPlayer p = (EntityPlayer) view;
        PacketState.Entry entry = state.entry(p.getName());
        if (entry == null || entry.team > 1 || p.isSpectator() || p.isRiding()) return;
        boolean crawl = entry.crawl;
        double distance = p.prevDistanceWalkedModified
                + (p.distanceWalkedModified - p.prevDistanceWalkedModified) * e.getRenderPartialTicks();
        float amount = p.prevLimbSwingAmount + (p.limbSwingAmount - p.prevLimbSwingAmount) * (float) e.getRenderPartialTicks();
        float strength = crawl ? 4F : p.isSprinting() ? 2.5F : 1.2F;
        float moving = Math.min(1F, amount * (crawl ? 4F : 1.3F));
        double wave = distance * (crawl ? 5 : Math.PI);
        e.setRoll(e.getRoll() + (float) Math.sin(wave) * strength * moving);
        e.setPitch(e.getPitch() + (float) Math.abs(Math.cos(wave)) * strength * 0.4F * moving);
    }

    /**
     * Emoticons replaces the player model from this same event, so poses and cosmetics must be handled
     * before it: we draw the player ourselves and cancel.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void renderPre(RenderPlayerEvent.Pre e) {
        AbstractClientPlayer p = (AbstractClientPlayer) e.getEntityPlayer();
        if (p.getRidingEntity() instanceof EntitySeat) {
            e.setCanceled(true);
            return;
        }
        PacketState.Entry entry = state.entry(p.getName());
        boolean morphed = entry != null && entry.morphed;
        ModelCollector.carrying = entry != null && entry.capture == Capture.CARRIER;
        // whoever is in the sack is not seen
        if (entry != null && entry.capture == Capture.SACK) {
            e.setCanceled(true);
            return;
        }
        boolean prone = entry != null && (entry.downed || entry.crawl);
        boolean hooked = entry != null && entry.capture == Capture.HOOK;
        float depth = WorldFx.depth(p.getEntityId());
        // standing and dressed players stay with Emoticons and its animations
        ModelCollector.playerSkin = entry != null ? entry.skin : -1;
        // a maniac with the saw needs both arms on it, which only our own body can do
        boolean sawing = entry != null && entry.team == 0 && !morphed && !p.isSpectator() && LayerChainsaw.holds(p);
        if (!prone && !hooked && !sawing && depth <= 0) return;

        GlStateManager.pushMatrix();
        GlStateManager.translate(0, -depth - (hooked ? SackFx.sinking(p) : 0), 0);
        if (!morphed && !p.isSpectator()) {
            if (normal == null) {
                normal = new RenderBody(Minecraft.getMinecraft().getRenderManager(), false);
                slim = new RenderBody(Minecraft.getMinecraft().getRenderManager(), true);
            }
            RenderBody body = "slim".equals(p.getSkinType()) ? slim : normal;
            body.doRender(p, e.getX(), e.getY(), e.getZ(), p.rotationYaw, e.getPartialRenderTick());
            GlStateManager.popMatrix();
            e.setCanceled(true);
        } else {
            // a morph draws itself; we only shift it
            pushed = true;
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public void renderCanceled(RenderPlayerEvent.Pre e) {
        AbstractClientPlayer p = (AbstractClientPlayer) e.getEntityPlayer();
        PacketState.Entry entry = state.entry(p.getName());
        // Emoticons has just drawn this player in its own way: dress its skeleton
        if (e.isCanceled() && entry != null && !entry.downed && !entry.crawl && entry.capture != Capture.SACK
                && entry.capture != Capture.HOOK && !(entry.team == 0 && LayerChainsaw.holds(p)) && Loader.isModLoaded("emoticons")
                && !(p.getRidingEntity() instanceof EntitySeat)) {
            EmoticonsCosmetics.render(p, entry, e.getX(), e.getY(), e.getZ(), e.getPartialRenderTick());
        }
        if (pushed && e.isCanceled()) {
            GlStateManager.popMatrix();
            pushed = false;
        }
        // a morph mod draws inside this event, so it is done with the skin by now
        if (e.isCanceled()) ModelCollector.playerSkin = -1;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void renderPost(RenderPlayerEvent.Post e) {
        ModelCollector.playerSkin = -1;
        if (pushed) {
            GlStateManager.popMatrix();
            pushed = false;
        }
    }
}
