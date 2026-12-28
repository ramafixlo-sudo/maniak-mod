package com.maniak.mod;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RenderPlayer;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.util.ResourceLocation;

/** Boxes attached to the player's bones, so they follow any animation of those bones. */
public class LayerAccessories implements LayerRenderer<AbstractClientPlayer> {
    private final RenderPlayer render;
    private final ModelRenderer[] parts = new ModelRenderer[Cosmetics.ALL.size()];

    public LayerAccessories(RenderPlayer render) {
        this.render = render;
        ModelPlayer model = render.getMainModel();
        for (int i = 0; i < parts.length; i++) {
            Cosmetics.Item item = Cosmetics.ALL.get(i);
            ModelRenderer p = new ModelRenderer(model, 0, 0);
            p.setTextureSize(64, 32);
            if (item.clothing) clothes(p, item.slot);
            else accessory(p, item.key);
            parts[i] = p;
        }
    }

    /** Slightly bigger than the limb, over the skin's outer layer. */
    private static void clothes(ModelRenderer p, int slot) {
        float x = -2, y = 0;
        int width = 4;
        if (slot == Cosmetics.TORSO) {
            x = -4;
            width = 8;
        } else if (slot == Cosmetics.LARM) {
            x = -1;
            y = -2;
        } else if (slot == Cosmetics.RARM) {
            x = -3;
            y = -2;
        }
        p.cubeList.add(new ModelBox(p, 0, 0, x, y, -2, width, 12, 4, 0.35F));
    }

    private static void accessory(ModelRenderer p, String key) {
        switch (key) {
            case "horns":
                p.addBox(-4.5F, -10F, -2F, 2, 3, 2);
                p.addBox(2.5F, -10F, -2F, 2, 3, 2);
                p.addBox(-5.5F, -12F, -2F, 1, 3, 1);
                p.addBox(4.5F, -12F, -2F, 1, 3, 1);
                break;
            case "mask":
                p.addBox(-4F, -7F, -4.8F, 8, 7, 1);
                break;
            case "backpack":
                p.addBox(-3.5F, 1F, 2.4F, 7, 9, 3);
                p.addBox(-2.5F, 6F, 5.4F, 5, 3, 1);
                break;
            case "headlamp":
                p.addBox(-4.5F, -7.5F, -4.5F, 9, 1, 9);
                p.addBox(-1.5F, -8.5F, -5.5F, 3, 3, 1);
                break;
            case "cap":
                p.addBox(-4.5F, -9.5F, -4.5F, 9, 3, 9);
                p.addBox(-4F, -7.5F, -7.5F, 8, 1, 3);
                break;
            case "crown":
                p.addBox(-4.5F, -10F, -4.5F, 9, 2, 1);
                p.addBox(-4.5F, -10F, 3.5F, 9, 2, 1);
                p.addBox(-4.5F, -10F, -3.5F, 1, 2, 7);
                p.addBox(3.5F, -10F, -3.5F, 1, 2, 7);
                for (int i = -4; i <= 3; i += 7) {
                    p.addBox(i, -12F, -4.5F, 1, 2, 1);
                    p.addBox(i, -12F, 3.5F, 1, 2, 1);
                }
                p.addBox(-0.5F, -12F, -4.5F, 1, 2, 1);
                break;
            case "glasses":
                p.addBox(-4F, -5F, -5F, 3, 2, 1);
                p.addBox(1F, -5F, -5F, 3, 2, 1);
                p.addBox(-1F, -4.5F, -5F, 2, 1, 1);
                break;
            default: // wings
                for (int i = 0; i < 4; i++) {
                    p.addBox(2F + i * 2.5F, -2F - i, 3F, 3, 10 - i, 1);
                    p.addBox(-5F - i * 2.5F, -2F - i, 3F, 3, 10 - i, 1);
                }
        }
    }

    private static ModelRenderer bone(ModelPlayer m, int slot) {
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
    public void doRenderLayer(AbstractClientPlayer player, float limbSwing, float limbSwingAmount, float partial,
                              float age, float headYaw, float headPitch, float scale) {
        PacketState.Entry entry = ClientProxy.state.entry(player.getName());
        // survivors only, and a Metamorph morph takes everything off until demorphed
        if (entry == null || entry.team == 0 || entry.morphed || player.isInvisible()) return;
        ModelPlayer model = render.getMainModel();
        for (int worn : entry.worn) {
            int id = worn - 1;
            if (id < 0 || id >= parts.length) continue;
            Cosmetics.Item item = Cosmetics.ALL.get(id);
            ModelRenderer bone = bone(model, item.slot);
            ModelRenderer part = parts[id];
            part.rotationPointX = bone.rotationPointX;
            part.rotationPointY = bone.rotationPointY + (player.isSneaking() ? 3.2F : 0);
            part.rotationPointZ = bone.rotationPointZ;
            part.rotateAngleX = bone.rotateAngleX;
            part.rotateAngleY = bone.rotateAngleY;
            part.rotateAngleZ = bone.rotateAngleZ;
            render.bindTexture(new ResourceLocation(ManiakMod.ID, "textures/models/" + item.texture + ".png"));
            part.render(scale);
        }
    }

    @Override
    public boolean shouldCombineTextures() {
        return false;
    }
}
