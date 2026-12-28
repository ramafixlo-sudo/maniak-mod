package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

/** Dropped items lie still on the floor. */
public class RenderDropped extends Render<EntityItem> {
    public RenderDropped(RenderManager manager) {
        super(manager);
    }

    @Override
    public void doRender(EntityItem entity, double x, double y, double z, float yaw, float partial) {
        ItemStack stack = entity.getItem();
        if (stack.isEmpty()) return;
        boolean block = stack.getItem() instanceof ItemBlock
                && Block.getBlockFromItem(stack.getItem()) != ManiakMod.lootSpawn;
        bindEntityTexture(entity);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y + (block ? 0.125 : 0.02), z);
        GlStateManager.rotate((entity.getEntityId() * 47) % 360, 0, 1, 0);
        if (!block) GlStateManager.rotate(90, 1, 0, 0);
        float size = block ? 0.25F : 0.5F;
        GlStateManager.scale(size, size, size);
        RenderHelper.enableStandardItemLighting();
        Minecraft.getMinecraft().getRenderItem().renderItem(stack,
                ItemCameraTransforms.TransformType.NONE);
        GlStateManager.popMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityItem entity) {
        return TextureMap.LOCATION_BLOCKS_TEXTURE;
    }
}
