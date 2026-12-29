package com.maniak.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumParticleTypes;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Pentagrams, chains and hell fire. */
public class WorldFx {
    private static final long EXORCISE_MS = 4000, HELL_MS = 3000;

    private static class Fx {
        PacketEffect packet;
        long start;

        long age() {
            return Minecraft.getSystemTime() - start;
        }
    }

    private static final List<Fx> list = new ArrayList<Fx>();

    static void add(PacketEffect packet) {
        Fx fx = new Fx();
        fx.packet = packet;
        fx.start = Minecraft.getSystemTime();
        list.add(fx);
    }

    static void clear() {
        list.clear();
    }

    /** How deep the maniac's model has been dragged into the floor. */
    static float depth(int entityId) {
        for (Fx fx : list) {
            // rising out of the hell pentagram
            if (fx.packet.type == PacketEffect.HELL && fx.packet.value == entityId && fx.age() < 2200) {
                return (1 - fx.age() / 2200F) * 2.1F;
            }
        }
        return sink(entityId);
    }

    private static float sink(int entityId) {
        for (Fx fx : list) {
            if (fx.packet.type == PacketEffect.EXORCISE && fx.packet.value == entityId && fx.age() < EXORCISE_MS) {
                return Math.max(0, (fx.age() - 1200) / (float) (EXORCISE_MS - 1200)) * 2.1F;
            }
        }
        return 0;
    }

    static void tick(Minecraft mc) {
        for (Iterator<Fx> it = list.iterator(); it.hasNext(); ) {
            Fx fx = it.next();
            if (fx.packet.type == PacketEffect.ELECTRO) {
                electroParticles(mc, it, fx);
                continue;
            }
            if (fx.packet.type == PacketEffect.GHOST) {
                if (fx.age() > 600) it.remove();
                else for (int i = 0; i < 12; i++) {
                    mc.world.spawnParticle(i % 2 == 0 ? EnumParticleTypes.SPELL_WITCH : EnumParticleTypes.SMOKE_LARGE,
                            fx.packet.x + mc.world.rand.nextGaussian() * 0.3, fx.packet.y + mc.world.rand.nextDouble() * 1.8,
                            fx.packet.z + mc.world.rand.nextGaussian() * 0.3, 0, 0.05, 0);
                }
                continue;
            }
            boolean hell = fx.packet.type == PacketEffect.HELL;
            if (fx.age() > (hell ? HELL_MS : EXORCISE_MS)) {
                it.remove();
                continue;
            }
            for (int i = 0; i < 6; i++) {
                double a = mc.world.rand.nextDouble() * Math.PI * 2, r = mc.world.rand.nextDouble() * 1.6;
                mc.world.spawnParticle(hell ? EnumParticleTypes.FLAME : EnumParticleTypes.END_ROD,
                        fx.packet.x + Math.cos(a) * r, fx.packet.y + 0.1, fx.packet.z + Math.sin(a) * r,
                        0, hell ? 0.08 : 0.04, 0);
            }
            if (hell) {
                mc.world.spawnParticle(EnumParticleTypes.LAVA, fx.packet.x, fx.packet.y + 0.1, fx.packet.z, 0, 0, 0);
            }
        }
    }

    /** The packet's x carries the duration in ticks. */
    private static void electroParticles(Minecraft mc, Iterator<Fx> it, Fx fx) {
        Entity target = mc.world.getEntityByID(fx.packet.value);
        if (fx.age() > fx.packet.x * 50) {
            it.remove();
            return;
        }
        if (target == null) return;
        for (int i = 0; i < 14; i++) {
            mc.world.spawnParticle(i % 3 == 0 ? EnumParticleTypes.FIREWORKS_SPARK : EnumParticleTypes.CRIT_MAGIC,
                    target.posX + (mc.world.rand.nextDouble() - 0.5) * (target.width + 0.3),
                    target.posY + mc.world.rand.nextDouble() * target.height,
                    target.posZ + (mc.world.rand.nextDouble() - 0.5) * (target.width + 0.3),
                    0, 0, 0);
        }
    }

    /** Jagged lightning crawling over the body, redrawn many times a second. */
    private static void arcs(Fx fx, float partial, double vx, double vy, double vz) {
        Entity target = Minecraft.getMinecraft().world.getEntityByID(fx.packet.value);
        if (target == null) return;
        double x = target.lastTickPosX + (target.posX - target.lastTickPosX) * partial - vx;
        double y = target.lastTickPosY + (target.posY - target.lastTickPosY) * partial - vy;
        double z = target.lastTickPosZ + (target.posZ - target.lastTickPosZ) * partial - vz;
        java.util.Random random = new java.util.Random(Minecraft.getSystemTime() / 70);
        GL11.glLineWidth(3F);
        for (int bolt = 0; bolt < 9; bolt++) {
            BufferBuilder buffer = begin(GL11.GL_LINE_STRIP);
            double angle = random.nextDouble() * Math.PI * 2, height = random.nextDouble() * target.height;
            for (int i = 0; i < 6; i++) {
                angle += random.nextDouble() - 0.3;
                height = Math.max(0, Math.min(target.height, height + (random.nextDouble() - 0.5) * 0.7));
                double radius = target.width * 0.55 + random.nextDouble() * 0.25;
                buffer.pos(x + Math.cos(angle) * radius, y + height, z + Math.sin(angle) * radius)
                        .color(i % 2 == 0 ? 0.4F : 1F, 0.9F, 1F, 1F).endVertex();
            }
            Tessellator.getInstance().draw();
        }
        GL11.glLineWidth(1F);
    }

    @SubscribeEvent
    public void render(RenderWorldLastEvent e) {
        if (list.isEmpty()) return;
        Entity view = Minecraft.getMinecraft().getRenderViewEntity();
        float p = e.getPartialTicks();
        double vx = view.lastTickPosX + (view.posX - view.lastTickPosX) * p;
        double vy = view.lastTickPosY + (view.posY - view.lastTickPosY) * p;
        double vz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * p;
        GlStateManager.pushMatrix();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        for (Fx fx : list) {
            if (fx.packet.type == PacketEffect.GHOST) continue;
            if (fx.packet.type == PacketEffect.ELECTRO) {
                arcs(fx, p, vx, vy, vz);
                continue;
            }
            boolean hell = fx.packet.type == PacketEffect.HELL;
            double x = fx.packet.x - vx, y = fx.packet.y - vy + 0.04, z = fx.packet.z - vz;
            double spin = fx.age() / 900.0;
            double grow = Math.min(1, fx.age() / 600.0);
            float r = 1F, g = hell ? 0.15F : 0.9F, b = hell ? 0F : 0.4F;
            GL11.glLineWidth(5F);
            circle(x, y, z, 2.0 * grow, r, g, b);
            circle(x, y, z, 1.75 * grow, r, g, b);
            star(x, y, z, 1.75 * grow, spin, r, g, b);
            if (!hell) chains(x, y, z, fx);
        }
        GL11.glLineWidth(1F);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.popMatrix();
    }

    private static BufferBuilder begin(int mode) {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(mode, DefaultVertexFormats.POSITION_COLOR);
        return buffer;
    }

    private static void circle(double x, double y, double z, double radius, float r, float g, float b) {
        BufferBuilder buffer = begin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI / 24;
            buffer.pos(x + Math.cos(a) * radius, y, z + Math.sin(a) * radius).color(r, g, b, 1F).endVertex();
        }
        Tessellator.getInstance().draw();
    }

    private static void star(double x, double y, double z, double radius, double spin, float r, float g, float b) {
        BufferBuilder buffer = begin(GL11.GL_LINE_LOOP);
        for (int i = 0; i < 5; i++) {
            double a = spin + i * Math.PI * 4 / 5;
            buffer.pos(x + Math.cos(a) * radius, y, z + Math.sin(a) * radius).color(r, g, b, 1F).endVertex();
        }
        Tessellator.getInstance().draw();
    }

    /** Four chains rise from the circle, grab the maniac and drag him down. */
    private static void chains(double x, double y, double z, Fx fx) {
        double reach = Math.min(1, Math.max(0, (fx.age() - 500) / 700.0));
        double height = 1.3 - sink(fx.packet.value);
        for (int c = 0; c < 4; c++) {
            double a = c * Math.PI / 2 + Math.PI / 4;
            int links = 18;
            for (int i = 0; i < (int) (links * reach); i++) {
                double t = (i + 0.5) / links;
                double cx = x + Math.cos(a) * 1.75 * (1 - t);
                double cz = z + Math.sin(a) * 1.75 * (1 - t);
                double cy = y + Math.max(0, height * t + Math.sin(t * Math.PI) * 0.4);
                link(cx, cy, cz, a, i % 2 == 0);
            }
        }
    }

    private static void link(double x, double y, double z, double angle, boolean flat) {
        double ax = Math.cos(angle) * 0.09, az = Math.sin(angle) * 0.09;
        double bx = flat ? -az * 0.7 : 0, by = flat ? 0 : 0.065, bz = flat ? ax * 0.7 : 0;
        BufferBuilder buffer = begin(GL11.GL_LINE_LOOP);
        buffer.pos(x + ax + bx, y + by, z + az + bz).color(0.55F, 0.55F, 0.6F, 1F).endVertex();
        buffer.pos(x - ax + bx, y + by, z - az + bz).color(0.55F, 0.55F, 0.6F, 1F).endVertex();
        buffer.pos(x - ax - bx, y - by, z - az - bz).color(0.8F, 0.8F, 0.85F, 1F).endVertex();
        buffer.pos(x + ax - bx, y - by, z + az - bz).color(0.8F, 0.8F, 0.85F, 1F).endVertex();
        Tessellator.getInstance().draw();
    }
}
