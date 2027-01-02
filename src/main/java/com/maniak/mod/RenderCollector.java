package com.maniak.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.block.model.ItemCameraTransforms;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

public class RenderCollector extends RenderLiving<EntityCollector> {
    static final ResourceLocation TEXTURE = new ResourceLocation(ManiakMod.ID, "textures/entity/collector.png");
    private static final ResourceLocation NEW_YEAR =
            new ResourceLocation(ManiakMod.ID, "textures/entity/collector_newyear.png");

    public RenderCollector(RenderManager manager) {
        super(manager, new ModelCollector(), 0.8F);
        final ModelCollector model = (ModelCollector) mainModel;
        addLayer(new LayerRenderer<EntityCollector>() {
            @Override
            public void doRenderLayer(EntityCollector e, float limbSwing, float limbSwingAmount, float partial,
                                      float age, float headYaw, float headPitch, float scale) {
                ItemStack stack = e.getHeldItemMainhand();
                // the chainsaw is part of the body model, held in both hands
                if (stack.isEmpty() || stack.getItem() == ManiakMod.chainsaw) return;
                GlStateManager.pushMatrix();
                model.toHand(0.0625F);
                GlStateManager.translate(0, 0.12F, -0.05F);
                GlStateManager.rotate(-90, 1, 0, 0);
                GlStateManager.rotate(180, 0, 1, 0);
                GlStateManager.scale(1.5F, 1.5F, 1.5F);
                Minecraft.getMinecraft().getItemRenderer().renderItemSide(e, stack,
                        ItemCameraTransforms.TransformType.THIRD_PERSON_RIGHT_HAND, false);
                GlStateManager.popMatrix();
            }

            @Override
            public boolean shouldCombineTextures() {
                return false;
            }
        });
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityCollector e) {
        return ModelCollector.skin(e) == 1 ? NEW_YEAR : TEXTURE;
    }
}
