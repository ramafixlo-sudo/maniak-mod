package com.maniak.mod;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;

import static com.maniak.mod.RenderRides.beam;
import static com.maniak.mod.RenderRides.box;

/** The escape gate: heavy posts with hazard paint and two see-through barred doors that swing open. */
public class RenderGate extends TileEntitySpecialRenderer<TileGate> {
    private static final float SWING_MS = 3000F;

    @Override
    public void render(TileGate tile, double x, double y, double z, float partial, int destroy, float alpha) {
        IBlockState state = tile.getWorld().getBlockState(tile.getPos());
        if (state.getBlock() != ManiakMod.gate) return;
        boolean open = state.getValue(BlockGate.OPEN);
        long now = Minecraft.getSystemTime();
        if (!tile.seen) {
            tile.seen = true;
            tile.wasOpen = open;
            tile.changed = now - (long) SWING_MS;
        } else if (tile.wasOpen != open) {
            tile.wasOpen = open;
            tile.changed = now;
        }
        float t = Math.min(1, (now - tile.changed) / SWING_MS);
        t = t * t * (3 - 2 * t);
        float swing = (open ? t : 1 - t) * 105F;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5, y, z + 0.5);
        if (!state.getValue(BlockGate.XAXIS)) GlStateManager.rotate(90, 0, 1, 0);
        RenderRides.begin();
        for (int s = -1; s <= 1; s += 2) {
            box(s * 2.66 - 0.2, 0, -0.24, s * 2.66 + 0.2, 5.1, 0.24, 0x50545E, 1);
            box(s * 2.66 - 0.3, 0, -0.34, s * 2.66 + 0.3, 0.3, 0.34, 0x30333A, 1);
            box(s * 2.66 - 0.26, 5.1, -0.3, s * 2.66 + 0.26, 5.3, 0.3, 0x30333A, 1);
            for (int i = 0; i < 8; i++) {
                box(s * 2.66 - 0.215, 0.35 + i * 0.3, -0.255, s * 2.66 + 0.215, 0.65 + i * 0.3, 0.255,
                        i % 2 == 0 ? 0xE8B818 : 0x18181C, 1);
            }
        }
        box(-2.9, 5.0, -0.18, 2.9, 5.45, 0.18, 0x3C404A, 1);
        for (int i = 0; i < 14; i++) {
            beam(-2.7 + i * 0.39, 5.04, 0.19, -2.45 + i * 0.39, 5.4, 0.19, 0.035, 0xE8B818, 1);
            beam(-2.7 + i * 0.39, 5.04, -0.19, -2.45 + i * 0.39, 5.4, -0.19, 0.035, 0xE8B818, 1);
        }
        int lamp = open ? 0x30FF50 : 0xFF2828;
        for (int s = -1; s <= 1; s += 2) {
            box(s * 1.2 - 0.14, 5.45, -0.14, s * 1.2 + 0.14, 5.68, 0.14, lamp, 1);
            box(s * 1.2 - 0.18, 5.68, -0.18, s * 1.2 + 0.18, 5.74, 0.18, 0x20222A, 1);
        }
        RenderRides.end();
        door(1, swing);
        door(-1, swing);
        GlStateManager.popMatrix();
    }

    /** side 1 hangs on the right post, -1 on the left; lengths run towards the middle. */
    private void door(int side, float swing) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(side * 2.46, 0, 0);
        GlStateManager.rotate(side * swing, 0, 1, 0);
        RenderRides.begin();
        double dir = -side;
        for (double h : new double[]{0.15, 1.6, 3.2, 4.75}) {
            beam(0, h, 0, dir * 2.44, h, 0, 0.075, 0x6A707C, 1);
        }
        for (int i = 0; i <= 8; i++) {
            double bx = dir * (0.05 + i * 0.295);
            beam(bx, 0.1, 0, bx, 4.8, 0, i % 8 == 0 ? 0.08 : 0.04, 0x9AA0AC, 1);
            beam(bx, 4.8, 0, bx, 4.98, 0, 0.025, 0xC8CCD4, 1); // spike
        }
        beam(0, 0.15, 0, dir * 2.44, 1.6, 0, 0.035, 0x7A808C, 1);
        beam(0, 1.6, 0, dir * 2.44, 0.15, 0, 0.035, 0x7A808C, 1);
        beam(0, 3.2, 0, dir * 2.44, 4.75, 0, 0.035, 0x7A808C, 1);
        beam(0, 4.75, 0, dir * 2.44, 3.2, 0, 0.035, 0x7A808C, 1);
        for (double h : new double[]{0.7, 4.2}) box(-0.09, h - 0.14, -0.09, 0.09, h + 0.14, 0.09, 0x282A30, 1);
        box(dir * 2.3 - 0.12, 2.2, -0.11, dir * 2.3 + 0.12, 2.6, 0.11, 0xC89820, 1);
        RenderRides.end();
        GlStateManager.popMatrix();
    }
}
