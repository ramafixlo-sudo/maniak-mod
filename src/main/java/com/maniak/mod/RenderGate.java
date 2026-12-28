package com.maniak.mod;

import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.ResourceLocation;

/** Frame and two hinged doors that swing open smoothly. */
public class RenderGate extends TileEntitySpecialRenderer<TileGate> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(ManiakMod.ID, "textures/models/gate.png");
    private static final float SWING_MS = 3000F;

    private final ModelBase model = new ModelBase() {
    };
    private final ModelRenderer frame = part(), left = part(), right = part();

    private ModelRenderer part() {
        ModelRenderer p = new ModelRenderer(model, 0, 0);
        p.setTextureSize(128, 128);
        return p;
    }

    public RenderGate() {
        // units are 1/16 block, origin is the middle of the floor, +y is up
        frame.addBox(-46, 0, -4, 6, 86, 8);
        frame.addBox(40, 0, -4, 6, 86, 8);
        frame.addBox(-46, 80, -5, 92, 8, 10);
        // doors, origin at their hinges
        left.addBox(0, 0, -2, 40, 80, 4);
        for (int y = 8; y <= 68; y += 20) left.addBox(2, y, -3, 36, 4, 6);
        left.addBox(33, 34, -4, 3, 12, 8);
        right.addBox(-40, 0, -2, 40, 80, 4);
        for (int y = 8; y <= 68; y += 20) right.addBox(-38, y, -3, 36, 4, 6);
        right.addBox(-36, 34, -4, 3, 12, 8);
    }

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

        bindTexture(TEXTURE);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x + 0.5, y, z + 0.5);
        if (!state.getValue(BlockGate.XAXIS)) GlStateManager.rotate(90, 0, 1, 0);
        GlStateManager.disableCull();
        GlStateManager.color(1, 1, 1, 1);
        frame.render(0.0625F);
        door(left, -2.5F, swing);
        door(right, 2.5F, -swing);
        GlStateManager.enableCull();
        GlStateManager.popMatrix();
    }

    private void door(ModelRenderer door, float hinge, float angle) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(hinge, 0, 0);
        GlStateManager.rotate(angle, 0, 1, 0);
        door.render(0.0625F);
        GlStateManager.popMatrix();
    }
}
