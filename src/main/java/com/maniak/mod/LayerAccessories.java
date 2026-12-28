package com.maniak.mod;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.util.ResourceLocation;

/** Boxes attached to the head and body bones, so they follow any animation of those bones. */
public class LayerAccessories implements LayerRenderer<AbstractClientPlayer> {
    private static final String[] NAMES = {"horns", "mask", "backpack", "headlamp"};

    private final RenderPlayer render;
    private final ModelRenderer[] parts = new ModelRenderer[4];

    public LayerAccessories(RenderPlayer render) {
        this.render = render;
        ModelPlayer model = render.getMainModel();
        for (int i = 0; i < parts.length; i++) {
            parts[i] = new ModelRenderer(model, 0, 0);
            parts[i].setTextureSize(64, 32);
        }
        // horns
        parts[0].addBox(-4.5F, -10F, -2F, 2, 3, 2);
        parts[0].addBox(2.5F, -10F, -2F, 2, 3, 2);
        parts[0].addBox(-5.5F, -12F, -2F, 1, 3, 1);
        parts[0].addBox(4.5F, -12F, -2F, 1, 3, 1);
        // mask
        parts[1].addBox(-4F, -7F, -4.8F, 8, 7, 1);
        // backpack
        parts[2].addBox(-3.5F, 1F, 2.2F, 7, 9, 3);
        parts[2].addBox(-2.5F, 6F, 5.2F, 5, 3, 1);
        // head lamp
        parts[3].addBox(-4.5F, -7.5F, -4.5F, 9, 1, 9);
        parts[3].addBox(-1.5F, -8.5F, -5.5F, 3, 3, 1);
    }

    @Override
    public void doRenderLayer(AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partial,
                              float age, float headYaw, float headPitch, float scale) {
        PacketState.Entry entry = ClientProxy.state.entry(player.getName());
        if (entry == null || player.isInvisible()) return;
        ModelPlayer model = render.getMainModel();
        for (int i = 0; i < parts.length; i++) {
            if ((entry.accessories & (1 << i)) == 0) continue;
            ModelRenderer bone = i == 2 ? model.bipedBody : model.bipedHead;
            ModelRenderer part = parts[i];
            part.rotationPointX = bone.rotationPointX;
            part.rotationPointY = bone.rotationPointY + (player.isSneaking() ? 3.2F : 0);
            part.rotationPointZ = bone.rotationPointZ;
            part.rotateAngleX = bone.rotateAngleX;
            part.rotateAngleY = bone.rotateAngleY;
            part.rotateAngleZ = bone.rotateAngleZ;
            render.bindTexture(new ResourceLocation(ManiakMod.ID, "textures/models/" + NAMES[i] + ".png"));
            part.render(scale);
        }
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
