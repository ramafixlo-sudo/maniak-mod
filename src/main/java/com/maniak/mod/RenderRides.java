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
    static void begin() {
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        Tessellator.getInstance().getBuffer().begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
    }

    static void end() {
        Tessellator.getInstance().draw();
        GlStateManager.enableCull();
        GlStateManager.enableLighting();
        GlStateManager.enableTexture2D();
    }

    /** A square bar from one point to another. */
    static void beam(double x1, double y1, double z1, double x2, double y2, double z2, double r, int color,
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
            // lit hub star
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4 - time * 0.02;
                for (int s = -1; s <= 1; s += 2) {
                    beam(0, hub, s * 1.45, Math.sin(a) * 1.1, hub - Math.cos(a) * 1.1, s * 1.45, 0.06,
                            COLORS[i], on ? 1F : 0.5F);
                }
            }
            stairs(state, alongX, light, on, time);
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

        /** Deck, steps, hand rails and a lamp arch in front of the lowest cabin. */
        private void stairs(IBlockState state, boolean alongX, float light, boolean on, double time) {
            // in the wheel's own frame the stairs lie along z
            double d = BlockRide.stairs(state).getAxisDirection().getOffset();
            if (!alongX) d = -d;
            beam(-1.5, 0.94, d * 1.0, 1.5, 0.94, d * 1.0, 0.06, 0xA87840, light);
            for (int i = 0; i < 6; i++) {
                double z = d * (0.55 + i * 0.19);
                beam(-1.5, 0.95, z, 1.5, 0.95, z, 0.05, i % 2 == 0 ? 0xB08050 : 0x8C6438, light);
            }
            for (int i = 0; i < 2; i++) {
                beam(-1.5, 0.45, d * (1.75 + i * 0.5), 1.5, 0.45, d * (1.75 + i * 0.5), 0.07, 0x9A7048, light);
            }
            for (int s = -1; s <= 1; s += 2) {
                double x = s * 1.5;
                beam(x, 0, d * 0.6, x, 1.9, d * 0.6, 0.07, 0x50545C, light);
                beam(x, 0, d * 1.45, x, 1.9, d * 1.45, 0.07, 0x50545C, light);
                beam(x, 0, d * 2.45, x, 1.3, d * 2.45, 0.07, 0x50545C, light);
                beam(x, 1.85, d * 0.6, x, 1.85, d * 1.45, 0.05, 0xD02828, light);
                beam(x, 1.85, d * 1.45, x, 1.25, d * 2.45, 0.05, 0xD02828, light);
                beam(x, 1.9, d * 1.45, x, 2.9, d * 1.45, 0.07, 0x50545C, light);
            }
            beam(-1.5, 2.9, d * 1.45, 1.5, 2.9, d * 1.45, 0.1, 0xD02828, light);
            for (int i = 0; i < 9; i++) {
                boolean lit = on && (i + (int) (time / 6)) % 3 != 0;
                double x = -1.28 + i * 0.32;
                beam(x, 2.74, d * 1.45, x, 2.64, d * 1.45, 0.06, lit ? 0xFFF080 : 0x807040, lit ? 1F : light);
            }
        }

        @Override
        public boolean isGlobalRenderer(TileFerris te) {
            return true;
        }
    }

    /** A box from one corner to the other, built from a fat beam. */
    static void box(double x1, double y1, double z1, double x2, double y2, double z2, int color, float light) {
        double[][] f = {
                {x1, y1, z1, x2, y1, z1, x2, y2, z1, x1, y2, z1}, {x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2},
                {x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1}, {x2, y1, z1, x2, y1, z2, x2, y2, z2, x2, y2, z1},
                {x1, y2, z1, x2, y2, z1, x2, y2, z2, x1, y2, z2}, {x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2}};
        float[] shade = {0.8F, 0.8F, 0.65F, 0.65F, 1F, 0.5F};
        for (int i = 0; i < 6; i++) {
            for (int k = 0; k < 4; k++) vertex(f[i][k * 3], f[i][k * 3 + 1], f[i][k * 3 + 2], color, shade[i] * light);
        }
    }

    /** One car of the coaster train; the first one has a nose and lamps. */
    public static class Cart extends Render<EntityCoaster> {
        private static final int[] BODY = {0xC81E28, 0xE8A818, 0x1E64C8, 0x28A048, 0x8030B8, 0xE06018};

        public Cart(RenderManager manager) {
            super(manager);
        }

        @Override
        public void doRender(EntityCoaster e, double x, double y, double z, float yaw, float partial) {
            int color = BODY[e.car() % BODY.length];
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            GlStateManager.rotate(-e.rotationYaw, 0, 1, 0);
            GlStateManager.rotate(e.prevRotationPitch + (e.rotationPitch - e.prevRotationPitch) * partial, 1, 0, 0);
            begin();
            box(-0.38, 0.12, -0.58, 0.38, 0.24, 0.58, 0x2A2C34, 1); // chassis
            for (int s = -1; s <= 1; s += 2) {
                box(s * 0.36 - 0.07, 0.24, -0.56, s * 0.36 + 0.07, 0.52, 0.5, color, 1); // sides
                beam(s * 0.45, 0.4, -0.55, s * 0.45, 0.4, 0.5, 0.025, 0xF0F0F0, 1); // stripe
                beam(s * 0.4, 0.55, -0.5, s * 0.4, 0.55, 0.4, 0.04, 0xD8DCE8, 1); // chrome rim
                for (int k = -1; k <= 1; k += 2) {
                    box(s * 0.44 - 0.06, -0.04, k * 0.36 - 0.13, s * 0.44 + 0.06, 0.2, k * 0.36 + 0.13, 0x141418, 1);
                    box(s * 0.5 - 0.02, 0.05, k * 0.36 - 0.04, s * 0.5 + 0.02, 0.11, k * 0.36 + 0.04, 0xC0C4D0, 1);
                }
            }
            box(-0.38, 0.24, -0.6, 0.38, 0.85, -0.46, color, 1); // seat back
            box(-0.28, 0.24, -0.46, 0.28, 0.34, 0.1, 0x1A1A20, 1); // cushion
            box(-0.3, 0.85, -0.6, 0.3, 0.95, -0.46, 0x1A1A20, 1);
            beam(-0.36, 0.62, 0.2, 0.36, 0.62, 0.2, 0.035, 0xD8DCE8, 1); // lap bar
            box(-0.38, 0.24, 0.45, 0.38, 0.56, 0.62, color, 1);
            beam(0, 0.16, 0.6, 0, 0.16, 0.8, 0.05, 0x50545C, 1); // coupling
            if (e.car() == 0) {
                box(-0.3, 0.2, 0.62, 0.3, 0.48, 0.82, color, 1);
                box(-0.2, 0.22, 0.82, 0.2, 0.4, 0.95, 0xD8DCE8, 1);
                for (int s = -1; s <= 1; s += 2) box(s * 0.24 - 0.06, 0.38, 0.8, s * 0.24 + 0.06, 0.48, 0.86, 0xFFF4A0, 1);
            }
            end();
            GlStateManager.popMatrix();
        }

        @Override
        protected ResourceLocation getEntityTexture(EntityCoaster e) {
            return null;
        }
    }

    public static class Heli extends Render<EntityHeli> {
        public Heli(RenderManager manager) {
            super(manager);
        }

        @Override
        public void doRender(EntityHeli e, double x, double y, double z, float yaw, float partial) {
            double time = e.ticksExisted + partial;
            GlStateManager.pushMatrix();
            GlStateManager.translate(x, y, z);
            begin();
            int body = 0x3C4A34, dark = 0x22281E, metal = 0x8A909C, glass = 0x6AB8E0;
            // skids
            for (int s = -1; s <= 1; s += 2) {
                beam(s * 1.25, 0.08, -1.6, s * 1.25, 0.08, 1.7, 0.08, metal, 1);
                beam(s * 1.25, 0.08, 1.7, s * 1.25, 0.35, 2.1, 0.08, metal, 1);
                beam(s * 1.25, 0.08, -0.8, s * 0.8, 0.55, -0.8, 0.07, metal, 1);
                beam(s * 1.25, 0.08, 0.9, s * 0.8, 0.55, 0.9, 0.07, metal, 1);
            }
            box(-1.2, 0.45, -1.4, 1.2, 0.65, 1.5, dark, 1); // floor
            box(-1.2, 1.85, -1.4, 1.2, 2.15, 1.3, body, 1); // roof
            box(-1.2, 0.65, -1.5, 1.2, 1.85, -1.25, body, 1); // back wall
            for (int s = -1; s <= 1; s += 2) {
                // open doors with a frame, a low side and a slid back door panel
                box(s * 1.12 - 0.08, 0.65, -1.25, s * 1.12 + 0.08, 0.95, 1.2, body, 1);
                box(s * 1.12 - 0.08, 0.95, 0.9, s * 1.12 + 0.08, 1.85, 1.05, body, 1);
                box(s * 1.26 - 0.04, 0.7, -1.4, s * 1.26 + 0.04, 1.8, -0.55, 0x4A5A40, 1);
                box(s * 1.31 - 0.02, 1.25, -1.25, s * 1.31 + 0.02, 1.65, -0.7, glass, 1);
                beam(s * 1.24, 1.0, -0.5, s * 1.24, 1.0, 0.85, 0.03, 0xE8C020, 1);
            }
            // nose with windows
            box(-1.05, 0.55, 1.5, 1.05, 1.15, 2.1, body, 1);
            box(-0.8, 0.65, 2.1, 0.8, 1.0, 2.45, body, 1);
            box(-1.0, 1.15, 1.45, 1.0, 1.75, 1.85, glass, 1);
            box(-0.85, 1.75, 1.3, 0.85, 1.9, 1.65, glass, 1);
            beam(0, 1.1, 1.9, 0, 1.9, 1.5, 0.05, body, 1);
            // engine and mast
            box(-0.65, 2.15, -0.9, 0.65, 2.55, 0.5, dark, 1);
            box(-0.75, 2.2, -0.7, -0.65, 2.45, 0.1, metal, 1);
            box(0.65, 2.2, -0.7, 0.75, 2.45, 0.1, metal, 1);
            beam(0, 2.55, 0, 0, 2.95, 0, 0.1, metal, 1);
            // tail boom, fin and rear rotor
            beam(0, 1.55, -1.5, 0, 1.75, -3.4, 0.28, body, 1);
            beam(0, 1.75, -3.4, 0, 1.85, -4.9, 0.16, body, 1);
            box(-0.06, 1.8, -5.15, 0.06, 2.9, -4.6, body, 1);
            box(-0.9, 1.75, -4.3, 0.9, 1.85, -3.9, dark, 1);
            double tail = time * 1.7;
            for (int i = 0; i < 3; i++) {
                double a = tail + i * Math.PI * 2 / 3;
                beam(0.2, 2.2, -4.85, 0.2, 2.2 + Math.sin(a) * 0.75, -4.85 + Math.cos(a) * 0.75, 0.05, 0xD8D8D8, 1);
            }
            // main rotor
            double spin = time * 0.95;
            for (int i = 0; i < 4; i++) {
                double a = spin + i * Math.PI / 2, ca = Math.cos(a), sa = Math.sin(a);
                beam(0, 2.95, 0, ca * 3.2, 2.93, sa * 3.2, 0.07, dark, 1);
                beam(ca * 3.2, 2.93, sa * 3.2, ca * 3.7, 2.92, sa * 3.7, 0.075, 0xE8C020, 1);
            }
            // blinking lamps
            if ((e.ticksExisted / 6) % 2 == 0) {
                box(-0.08, 2.9, -5.0, 0.08, 3.05, -4.84, 0xFF2020, 1);
                box(-0.1, 0.35, 1.8, 0.1, 0.45, 2.0, 0xFF2020, 1);
            }
            end();
            GlStateManager.popMatrix();
        }

        @Override
        protected ResourceLocation getEntityTexture(EntityHeli e) {
            return null;
        }
    }

    /** A wall-sized screen on a stand with seven segment digits. */
    public static class Monitor extends TileEntitySpecialRenderer<TileMonitor> {
        private static final int[] SEGMENTS = {0x3F, 0x06, 0x5B, 0x4F, 0x66, 0x6D, 0x7D, 0x07, 0x7F, 0x6F};

        @Override
        public void render(TileMonitor te, double x, double y, double z, float partial, int destroy, float alpha) {
            IBlockState state = te.getWorld().getBlockState(te.getPos());
            if (state.getBlock() != ManiakMod.monitor) return;
            int code = ClientProxy.state.code;
            long time = te.getWorld().getTotalWorldTime();
            GlStateManager.pushMatrix();
            GlStateManager.translate(x + 0.5, y, z + 0.5);
            GlStateManager.rotate(-state.getValue(BlockMonitor.FACING).getHorizontalAngle(), 0, 1, 0);
            begin();
            // foot, pole, casing
            box(-0.9, 0, -0.35, 0.9, 0.12, 0.35, 0x2A2C34, 1);
            box(-0.14, 0.12, -0.14, 0.14, 1.1, 0.14, 0x50545C, 1);
            box(-2.0, 1.0, -0.2, 2.0, 3.3, 0.1, 0x22242A, 1);
            box(-2.08, 1.0, -0.14, -2.0, 3.3, 0.18, 0x80848E, 1);
            box(2.0, 1.0, -0.14, 2.08, 3.3, 0.18, 0x80848E, 1);
            box(-2.08, 3.3, -0.14, 2.08, 3.4, 0.18, 0x80848E, 1);
            box(-2.08, 0.92, -0.14, 2.08, 1.0, 0.18, 0x80848E, 1);
            box(-1.85, 1.15, 0.1, 1.85, 3.15, 0.11, code < 0 ? 0x180606 : 0x04180A, 1);
            for (int i = 0; i < 12; i++) {
                double ly = 1.2 + (i * 0.17 + time * 0.01) % 1.9;
                box(-1.85, ly, 0.111, 1.85, ly + 0.012, 0.112, code < 0 ? 0x401010 : 0x0C3818, 1);
            }
            for (int i = 0; i < 4; i++) {
                // until the jobs are done the digits are noise
                int digit = code < 0 ? (int) (Math.abs((time / 4 + i * 7) * 2654435761L) >> 8) % 10
                        : code / (int) Math.pow(10, 3 - i) % 10;
                digit(-1.62 + i * 0.86, 1.45, SEGMENTS[Math.abs(digit)], code < 0 ? 0x902020 : 0x40FF70);
            }
            box(1.78, 1.04, 0.1, 1.86, 1.1, 0.2, code < 0 ? 0xFF2020 : 0x20FF40, 1);
            end();
            GlStateManager.popMatrix();
        }

        private void digit(double x, double y, int bits, int color) {
            double w = 0.56, h = 0.66, t = 0.11;
            double[][] seg = {
                    {t, 2 * h, w - t, 2 * h + t}, {w - t, h + t, w, 2 * h}, {w - t, t, w, h}, {t, 0, w - t, t},
                    {0, t, t, h}, {0, h + t, t, 2 * h}, {t, h, w - t, h + t}};
            for (int i = 0; i < 7; i++) {
                if ((bits >> i & 1) != 0) box(x + seg[i][0], y + seg[i][1], 0.112, x + seg[i][2], y + seg[i][3], 0.14, color, 1);
            }
        }
    }
}
