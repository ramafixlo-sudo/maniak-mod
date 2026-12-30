package com.maniak.mod;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.EntityLivingBase;

/** Cosmetics on the vanilla skeleton: boxes follow the player's bones. */
public class LayerAccessories implements LayerRenderer<EntityLivingBase> {
    private final RenderLivingBase<?> render;
    private final ModelBiped body;

    public LayerAccessories(RenderLivingBase<?> render, ModelBiped model) {
        this.render = render;
        this.body = model;
    }

    private static ModelRenderer bone(ModelBiped m, int slot) {
        switch (slot) {
            case Cosmetics.HEAD:
            case Cosmetics.FACE:
                return m.bipedHead;
            case Cosmetics.LARM:
                return m.bipedLeftArm;
            case Cosmetics.RARM:
                return m.bipedRightArm;
            case Cosmetics.LLEG:
                return m.bipedLeftLeg;
            case Cosmetics.RLEG:
                return m.bipedRightLeg;
            default:
                return m.bipedBody;
        }
    }

    @Override
    public void doRenderLayer(EntityLivingBase player, float limbSwing, float limbSwingAmount, float partial,
                              float age, float headYaw, float headPitch, float scale) {
        PacketState.Entry entry = ClientProxy.state.entry(player.getName());
        // survivors only, and a Metamorph morph takes everything off until demorphed
        if (entry == null || entry.team == 0 || entry.morphed || player.isInvisible()) return;
        boolean slim = player instanceof AbstractClientPlayer
                && "slim".equals(((AbstractClientPlayer) player).getSkinType());
        for (int worn : entry.worn) {
            int id = worn - 1;
            if (id < 0 || id >= Cosmetics.ALL.size()) continue;
            CosmeticModels.Piece piece = CosmeticModels.get(id, slim);
            ModelRenderer bone = bone(body, piece.slot);
            render.bindTexture(piece.texture);
            for (CosmeticModels.Bit bit : piece.bits) {
                bit.render(bone.rotationPointX, bone.rotationPointY + (player.isSneaking() ? 3.2F : 0),
                        bone.rotationPointZ, bone.rotateAngleX, bone.rotateAngleY, bone.rotateAngleZ, age);
            }
        }
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
