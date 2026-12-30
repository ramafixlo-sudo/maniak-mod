package com.maniak.mod;

import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.opengl.GL11;

/** Draws the ferris wheel and the coaster car out of plain coloured beams. */
public class RenderRides {
    private static void begin() {
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        Tessellator.getInstance().getBuffer().begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
    }

    private static void end() {
        Tessellator.getInstance().draw();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
    }

    /** A square bar from one point to another. */
    private static void beam(double x1, double y1, double z1, double x2, double y2, double z2, double r, int color,
                             float light) {
        double dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        dx /= len;
        dy /= len;
        dz /= len;
        double ux, uy = 0, uz;
        double flat = Math.sqrt(dx * dx + dz * dz);
        if (flat < 1.0E-4) {
            ux = 1;
            uz = 0;
        } else {
            ux = -dz / flat;
            uz = dx / flat;
        }
        double vx = uy * dz - uz * dy, vy = uz * dx - ux * dz, vz = ux * dy - uy * dx;
        double[][] c = new double[4][];
        double[][] sign = {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};
        for (int i = 0; i < 4; i++) {
            c[i] = new double[]{(ux * sign[i][0] + vx * sign[i][1]) * r, (uy * sign[i][0] + vy * sign[i][1]) * r,
                    (uz * sign[i][0] + vz * sign[i][1]) * r};
        }
        for (int i = 0; i < 4; i++) {
            double[] a = c[i], b = c[(i + 1) % 4];
            float shade = light * (i == 0 ? 1F : i == 2 ? 0.55F : 0.78F);
            vertex(x1 + a[0], y1 + a[1], z1 + a[2], color, shade);
            vertex(x1 + b[0], y1 + b[1], z1 + b[2], color, shade);
            vertex(x2 + b[0], y2 + b[1], z2 + b[2], color, shade);
            vertex(x2 + a[0], y2 + a[1], z2 + a[2], color, shade);
        }
        for (int i = 0; i < 4; i++) vertex(x1 + c[i][0], y1 + c[i][1], z1 + c[i][2], color, light * 0.7F);
        for (int i = 0; i < 4; i++) vertex(x2 + c[i][0], y2 + c[i][1], z2 + c[i][2], color, light * 0.7F);
    }

    private static void vertex(double x, double y, double z, int color, float shade) {
        BufferBuilder b = Tessellator.getInstance().getBuffer();
        b.pos(x, y, z).color((color >> 16 & 255) / 255F * shade, (color >> 8 & 255) / 255F * shade,
                (color & 255) / 255F * shade, 1F).endVertex();
    }

    public static class Ferris extends TileEntitySpecialRenderer<TileFerris> {
        private static final int[] COLORS = {0xD02828, 0xE8B020, 0x2870D0, 0x30A850, 0x9040C0, 0xE86820, 0x20B0B8, 0xD83880};

        @Override
        public void render(TileFerris te, double x, double y, double z, float partial, int destroy, float alpha) {
            IBlockState state = te.getWorld().getBlockState(te.getPos());
            if (state.getBlock() != ManiakMod.ferris) return;
            boolean on = state.getValue(BlockRide.ACTIVE), alongX = state.getValue(BlockRide.ALONG_X);
            double time = on ? te.getWorld().getTotalWorldTime() + partial : 0;
            float light = on ? 1F : 0.45F;
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + 0.5, y, z + 0.5);
            if (!alongX) GlStateManager.rotate(-90, 0, 1, 0);
            begin();
            double hub = EntityRide.HUB, r = EntityRide.RADIUS;
            for (int s = -1; s <= 1; s += 2) {
                double w = s * 1.15;
                beam(-4, 0, w * 1.4, 0, hub, w, 0.16, 0x8890A0, light);
                beam(4, 0, w * 1.4, 0, hub, w, 0.16, 0x8890A0, light);
                double rim = s * 0.75;
                for (int i = 0; i < 24; i++) {
                    double a = EntityRide.angle(time, 0) + i * Math.PI / 12, b = a + Math.PI / 12;
                    beam(Math.sin(a) * r, hub - Math.cos(a) * r, rim, Math.sin(b) * r, hub - Math.cos(b) * r, rim,
                            0.12, 0xE8E8F0, light);
                    // lamps run round the rim while the wheel is powered
                    if (on && (i + (int) (time / 8)) % 2 == 0) {
                        beam(Math.sin(a) * (r + 0.1), hub - Math.cos(a) * (r + 0.1), rim * 1.2,
                                Math.sin(a) * (r + 0.35), hub - Math.cos(a) * (r + 0.35), rim * 1.2, 0.1, 0xFFF080, 1F);
                    }
                }
                for (int i = 0; i < EntityRide.CABINS; i++) {
                    double a = EntityRide.angle(time, i);
                    beam(0, hub, rim, Math.sin(a) * r, hub - Math.cos(a) * r, rim, 0.07, 0xC0303A, light);
                }
            }
            beam(0, hub, -1.4, 0, hub, 1.4, 0.35, 0x404450, light);
            for (int i = 0; i < EntityRide.CABINS; i++) {
                double a = EntityRide.angle(time, i);
                double cx = Math.sin(a) * r, cy = hub - Math.cos(a) * r;
                int color = COLORS[i];
                beam(cx, cy, -0.85, cx, cy, 0.85, 0.06, 0x50545C, light);
                beam(cx, cy, 0, cx, cy - 0.35, 0, 0.05, 0x50545C, light);
                beam(cx - 0.65, cy - 1.3, 0, cx + 0.65, cy - 1.3, 0, 0.09, color, light); // floor
                for (int s = -1; s <= 1; s += 2) {
                    beam(cx - 0.65, cy - 0.95, s * 0.55, cx + 0.65, cy - 0.95, s * 0.55, 0.07, color, light);
                    for (int k = -1; k <= 1; k += 2) {
                        beam(cx + k * 0.65, cy - 1.3, s * 0.55, cx + k * 0.3, cy - 0.3, s * 0.3, 0.045, color, light);
                    }
                }
                beam(cx - 0.45, cy - 0.3, 0, cx + 0.45, cy - 0.3, 0, 0.12, color, light); // roof
            }
            end();
            GlStateManager.popMatrix();
        }

        @Override
        public boolean isGlobalRenderer(TileFerris te) {
            return true;
        }
    }

    public static class Cart extends Render<EntityCoaster> {
        public Cart(RenderManager manager) {
            super(manager);
        }

        @Override
        public void doRender(EntityCoaster e, double x, double y, double z, float yaw, float partial) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            GlStateManager.rotate(-e.rotationYaw, 0, 1, 0);
            begin();
            beam(0, 0.2, -0.6, 0, 0.2, 0.6, 0.1, 0x303038, 1);
            for (int s = -1; s <= 1; s += 2) {
                beam(s * 0.4, 0.45, -0.6, s * 0.4, 0.45, 0.6, 0.08, 0xC82020, 1);
                beam(s * 0.4, 0.3, -0.6, s * 0.4, 0.3, 0.6, 0.08, 0xE8B020, 1);
                beam(s * 0.45, 0.08, -0.45, s * 0.3, 0.08, -0.45, 0.1, 0x18181C, 1);
                beam(s * 0.45, 0.08, 0.45, s * 0.3, 0.08, 0.45, 0.1, 0x18181C, 1);
            }
            beam(-0.4, 0.45, 0.65, 0.4, 0.45, 0.65, 0.12, 0xC82020, 1);
            beam(-0.4, 0.7, -0.6, 0.4, 0.7, -0.6, 0.14, 0xC82020, 1);
            beam(-0.4, 0.22, 0, 0.4, 0.22, 0, 0.05, 0x50505A, 1);
            end();
            GlStateManager.popMatrix();
        }

        @Override
        protected ResourceLocation getEntityTexture(EntityCoaster e) {
            return null;
        }
    }
}
