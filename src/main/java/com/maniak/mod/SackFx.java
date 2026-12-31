package com.maniak.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Client show of the capture: the wounded body slides into the sack, the maniac drags the sack over the floor,
 * and on the hook the body is pulled up.
 */
public class SackFx {
    static final long STUFF = 1600, LIFT = 1200;
    /** Set while the victim is drawn on the way into the sack. */
    static boolean drawingVictim;

    private static final Map<String, Vec3d> lying = new HashMap<String, Vec3d>();
    private static final Map<String, Long> grabbed = new HashMap<String, Long>();
    private static final Map<String, Long> hung = new HashMap<String, Long>();
    private static final Map<String, Vec3d> sacks = new HashMap<String, Vec3d>();
    private final Sack sack = new Sack();
    private RenderBody body;

    static int capture(Entity e) {
        PacketState.Entry entry = ClientProxy.state.entry(e.getName());
        return entry == null ? Capture.FREE : entry.capture;
    }

    /** How far below the hook the body still is while being lifted. */
    static double sinking(Entity e) {
        Long start = hung.get(e.getName());
        if (start == null) return 0;
        double t = (Minecraft.getSystemTime() - start) / (double) LIFT;
        return t >= 1 ? 0 : (1 - t) * (1 - t) * 1.6;
    }

    private static List<EntityLivingBase> people(Minecraft mc) {
        List<EntityLivingBase> list = new ArrayList<EntityLivingBase>(mc.world.playerEntities);
        for (Entity e : mc.world.loadedEntityList) {
            if (e instanceof EntityBot) list.add((EntityBot) e);
        }
        return list;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (event.phase != TickEvent.Phase.END) return;
        if (mc.world == null) {
            lying.clear();
            grabbed.clear();
            hung.clear();
            sacks.clear();
            return;
        }
        long now = Minecraft.getSystemTime();
        for (EntityLivingBase e : people(mc)) {
            PacketState.Entry entry = ClientProxy.state.entry(e.getName());
            if (entry == null) continue;
            String name = e.getName();
            if (entry.capture == Capture.SACK) {
                if (!grabbed.containsKey(name)) grabbed.put(name, now);
            } else {
                if (entry.capture == Capture.HOOK && grabbed.containsKey(name)) hung.put(name, now);
                grabbed.remove(name);
                if (entry.capture != Capture.HOOK) hung.remove(name);
                if (entry.downed) lying.put(name, e.getPositionVector());
            }
        }
    }

    private static Vec3d lerp(Entity e, float partial) {
        return new Vec3d(e.lastTickPosX + (e.posX - e.lastTickPosX) * partial,
                e.lastTickPosY + (e.posY - e.lastTickPosY) * partial,
                e.lastTickPosZ + (e.posZ - e.lastTickPosZ) * partial);
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        float partial = event.getPartialTicks();
        List<EntityPlayer> carriers = new ArrayList<EntityPlayer>();
        for (EntityPlayer p : mc.world.playerEntities) {
            if (capture(p) == Capture.CARRIER && !p.isSpectator()) carriers.add(p);
        }
        Set<String> seen = new HashSet<String>();
        for (EntityPlayer p : carriers) seen.add(p.getName());
        sacks.keySet().retainAll(seen);
        if (carriers.isEmpty()) return;

        double vx = mc.getRenderManager().viewerPosX, vy = mc.getRenderManager().viewerPosY,
                vz = mc.getRenderManager().viewerPosZ;
        long now = Minecraft.getSystemTime();
        mc.entityRenderer.enableLightmap();
        for (EntityPlayer p : carriers) {
            Vec3d at = lerp(p, partial);
            double yaw = Math.toRadians(p.prevRenderYawOffset + (p.renderYawOffset - p.prevRenderYawOffset) * partial);
            Vec3d back = new Vec3d(Math.sin(yaw), 0, -Math.cos(yaw));
            // the victim this maniac is busy with
            EntityLivingBase victim = null;
            for (EntityLivingBase e : people(mc)) {
                if (e != p && grabbed.containsKey(e.getName())
                        && (victim == null || p.getDistanceSq(e) < p.getDistanceSq(victim))) victim = e;
            }
            double stuffing = victim == null ? 1 : (now - grabbed.get(victim.getName())) / (double) STUFF;

            // the sack trails behind like a weight on a rope
            Vec3d pos = sacks.get(p.getName());
            Vec3d rest = at.add(back.scale(1.4));
            if (pos == null || pos.squareDistanceTo(at) > 36 || stuffing < 1) pos = rest;
            Vec3d pull = new Vec3d(pos.x - at.x, 0, pos.z - at.z);
            double length = pull.lengthVector();
            if (length > 1.7 || length < 1.0) {
                Vec3d dir = length < 0.05 ? back : pull.scale(1 / length);
                pull = dir.scale(Math.max(1.0, Math.min(1.7, length)));
            }
            // swings back behind the maniac when he turns
            pull = pull.add(back.scale(1.4).subtract(pull).scale(0.02));
            pos = new Vec3d(at.x + pull.x, at.y, at.z + pull.z);
            sacks.put(p.getName(), pos);

            light(mc, pos);
            double wiggle = Math.sin(now * 0.011) * Math.sin(now * 0.0023);
            double height = 0.9 + 0.55;
            boolean big = ClientProxy.state.entry(p.getName()).morphed;
            double handY = big ? 1.5 : 0.85;
            double angle = Math.toDegrees(Math.atan2(-(at.x - pos.x), at.z - pos.z));

            GlStateManager.pushMatrix();
            GlStateManager.translate(pos.x - vx, pos.y - vy, pos.z - vz);
            GlStateManager.rotate((float) -angle, 0, 1, 0);
            GlStateManager.rotate((float) (wiggle * 9), 0, 0, 1);
            double open = stuffing < 1 ? 1 + Math.sin(stuffing * Math.PI) * 0.15 : 1;
            GlStateManager.scale(open, open, open);
            RenderHelper.enableStandardItemLighting();
            mc.getTextureManager().bindTexture(RenderCollector.TEXTURE);
            sack.render(stuffing < 1 ? (float) Math.max(0.3, stuffing) : 1F);
            GlStateManager.popMatrix();

            // rope from the maniac's hand to the neck of the sack
            Vec3d toSack = pos.subtract(at);
            Vec3d hand = at.add(toSack.scale(0.3 / Math.max(0.3, toSack.lengthVector()))).addVector(0, handY, 0);
            Vec3d neck = pos.add(at.subtract(pos).scale(0.55 / Math.max(0.55, toSack.lengthVector()))).addVector(0, 0.35, 0);
            RenderRides.begin();
            RenderRides.beam(hand.x - vx, hand.y - vy, hand.z - vz, neck.x - vx, neck.y - vy, neck.z - vz, 0.035,
                    0x8A6A3A, 1F);
            RenderRides.end();

            if (victim != null && stuffing < 1) {
                Vec3d from = lying.containsKey(victim.getName()) ? lying.get(victim.getName()) : at;
                Vec3d mouth = pos.add(at.subtract(pos).scale(0.4)).addVector(0, height - 1.0, 0);
                double t = stuffing * stuffing * (3 - 2 * stuffing);
                Vec3d v = from.add(mouth.subtract(from).scale(t)).addVector(0, Math.sin(t * Math.PI) * 0.7, 0);
                double size = t < 0.55 ? 1 : 1 - (t - 0.55) * 1.9;
                if (body == null) body = new RenderBody(mc.getRenderManager(), false);
                drawingVictim = true;
                GlStateManager.pushMatrix();
                GlStateManager.translate(v.x - vx, v.y - vy, v.z - vz);
                GlStateManager.scale(size, size, size);
                RenderHelper.enableStandardItemLighting();
                body.doRender(victim, 0, 0, 0, victim.rotationYaw, partial);
                GlStateManager.popMatrix();
                drawingVictim = false;
            }
        }
        RenderHelper.disableStandardItemLighting();
        mc.entityRenderer.disableLightmap();
    }

    private static void light(Minecraft mc, Vec3d pos) {
        int light = mc.world.getCombinedLight(new BlockPos(pos.x, pos.y + 0.5, pos.z), 0);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
    }

    /** A lumpy burlap sack lying on the floor, neck towards +z. Uses the burlap of the Collector's texture. */
    private static class Sack extends ModelBase {
        private final ModelRenderer all;

        Sack() {
            textureWidth = 128;
            textureHeight = 128;
            all = new ModelRenderer(this);
            box(72, 32, -7, 0, -10, 14, 9, 15);
            box(72, 32, -5, 8, -8, 10, 3, 10);
            box(72, 32, -6, 1, -13, 12, 7, 3);
            box(72, 32, -4, 1, 5, 8, 6, 4);
            box(0, 80, -2, 2, 9, 4, 4, 2);
            box(72, 32, -3, 3, 11, 6, 3, 3);
        }

        private void box(int u, int v, float x, float y, float z, int w, int h, int d) {
            all.setTextureOffset(u, v).addBox(x, y, z, w, h, d);
        }

        /** fill: 0..1, how full the sack is */
        void render(float fill) {
            GlStateManager.pushMatrix();
            GlStateManager.scale(1.2F, 1.2F * (0.3F + 0.7F * fill), 1.2F);
            all.render(0.0625F);
            GlStateManager.popMatrix();
        }
    }
}
