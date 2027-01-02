package com.maniak.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.EntityLivingBase;

/** The saw in both hands of a maniac who is not morphed. */
public class LayerChainsaw implements LayerRenderer<EntityLivingBase> {
    private final ModelPlayer body;
    private final ModelRenderer saw = ChainsawModel.build(new ModelBase() {
    });

    public LayerChainsaw(ModelPlayer body) {
        this.body = body;
    }

    static boolean holds(EntityLivingBase e) {
        return e.getHeldItemMainhand().getItem() == ManiakMod.chainsaw;
    }

    /** 0 while walking, 1 at a full run. */
    static float run(EntityLivingBase e, float partial) {
        float amount = e.prevLimbSwingAmount + (e.limbSwingAmount - e.prevLimbSwingAmount) * partial;
        return Math.max(0, Math.min(1, (amount - 0.35F) * 2F));
    }

    @Override
    public void doRenderLayer(EntityLivingBase e, float swing, float amount, float partial, float age,
                              float headYaw, float headPitch, float scale) {
        if (!holds(e)) return;
        Minecraft.getMinecraft().getTextureManager().bindTexture(RenderCollector.TEXTURE);
        float run = run(e, partial);
        saw.setRotationPoint(-1.5F, 10.5F - run * 3.5F, -6.5F - run * 0.5F);
        saw.rotateAngleX = 0.3F - run * 0.65F;
        body.bipedBody.postRender(scale);
        saw.render(scale * 0.9F);
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
