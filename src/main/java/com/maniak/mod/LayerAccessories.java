package com.maniak.mod;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.layers.LayerRenderer;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

/** Boxes attached to the player's bones, so they follow any animation of those bones. */
public class LayerAccessories implements LayerRenderer<EntityLivingBase> {
    private final RenderLivingBase<?> render;
    private final ModelBiped body;
    private final ModelRenderer[] parts = new ModelRenderer[Cosmetics.ALL.size()];

    public LayerAccessories(RenderLivingBase<?> render, ModelBiped model) {
        this.render = render;
        this.body = model;
        for (int i = 0; i < parts.length; i++) {
            Cosmetics.Item item = Cosmetics.ALL.get(i);
            ModelRenderer p = new ModelRenderer(model, 0, 0);
            p.setTextureSize(64, 32);
            if (item.clothing) clothes(p, item.slot, Cosmetics.detailed(item));
            else accessory(p, item.key);
            parts[i] = p;
        }
    }

    /** Slightly bigger than the limb, over the skin's outer layer. */
    private static void clothes(ModelRenderer p, int slot, boolean detailed) {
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
        int u = !detailed || slot == Cosmetics.TORSO ? 0 : slot == Cosmetics.LARM || slot == Cosmetics.RARM ? 24 : 40;
        p.cubeList.add(new ModelBox(p, u, 0, x, y, -2, width, 12, 4, 0.35F));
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
            case "tophat":
                box(p, false, -4F, -15F, -4F, 8, 7, 8);
                box(p, false, -5.5F, -8.6F, -5.5F, 11, 1, 11);
                box(p, true, -4.5F, -10.5F, -4.5F, 9, 2, 9);
                break;
            case "halo":
                box(p, false, -4F, -12.5F, -4F, 8, 1, 1);
                box(p, false, -4F, -12.5F, 3F, 8, 1, 1);
                box(p, false, -4F, -12.5F, -3F, 1, 1, 6);
                box(p, false, 3F, -12.5F, -3F, 1, 1, 6);
                break;
            case "catears":
                for (int side = -1; side <= 1; side += 2) {
                    box(p, false, side * 3F - 1.5F, -10F, -1.5F, 3, 2, 2);
                    box(p, false, side * 3.5F - 0.5F, -11.5F, -1.5F, 1, 2, 2);
                    box(p, true, side * 3F - 0.5F, -9.5F, -2F, 1, 2, 1);
                }
                break;
            case "bunnyears":
                for (int side = -1; side <= 1; side += 2) {
                    box(p, false, side * 2F - 1F, -16F, -0.5F, 2, 8, 1);
                    box(p, true, side * 2F - 0.5F, -15F, -0.9F, 1, 6, 1);
                }
                break;
            case "helmet":
                box(p, false, -4.5F, -9.5F, -4.5F, 9, 3, 9);
                box(p, false, -4.5F, -6.5F, 1.5F, 9, 5, 3);
                box(p, false, -4.6F, -6.5F, -3F, 1, 3, 5);
                box(p, false, 3.6F, -6.5F, -3F, 1, 3, 5);
                box(p, true, -0.5F, -10.5F, -4.6F, 1, 2, 9);
                break;
            case "headphones":
                box(p, false, -4.5F, -9.5F, -1F, 9, 1, 2);
                box(p, false, -5F, -9F, -1F, 1, 4, 2);
                box(p, false, 4F, -9F, -1F, 1, 4, 2);
                box(p, true, -6F, -6F, -2F, 2, 4, 4);
                box(p, true, 4F, -6F, -2F, 2, 4, 4);
                break;
            case "santa":
                box(p, true, -4.5F, -9F, -4.5F, 9, 2, 9);
                box(p, false, -4F, -12F, -4F, 8, 3, 8);
                box(p, false, -2F, -14F, -1F, 5, 2, 5);
                box(p, false, 1F, -15F, 2F, 3, 2, 3);
                box(p, true, 2F, -14F, 4F, 3, 3, 3);
                break;
            case "witch":
                box(p, false, -6.5F, -8.5F, -6.5F, 13, 1, 13);
                box(p, false, -3.5F, -11F, -3.5F, 7, 3, 7);
                box(p, false, -2.5F, -14F, -2F, 5, 3, 5);
                box(p, false, -1.5F, -16F, 0F, 3, 2, 3);
                box(p, false, -0.5F, -17F, 2F, 1, 2, 2);
                box(p, true, -4F, -10F, -4F, 8, 1, 8);
                break;
            case "antlers":
                for (int side = -1; side <= 1; side += 2) {
                    box(p, false, side * 3F - 0.5F, -13F, -0.5F, 1, 5, 1);
                    box(p, false, side * 4F - 1F, -13F, -0.5F, 2, 1, 1);
                    box(p, false, side * 5F - 0.5F, -16F, -0.5F, 1, 4, 1);
                    box(p, false, side * 6F - 0.5F, -12F, -0.5F, 1, 1, 1);
                    box(p, false, side * 2F - 0.5F, -15F, -0.5F, 1, 3, 1);
                }
                break;
            case "chef":
                box(p, true, -4F, -10F, -4F, 8, 2, 8);
                box(p, false, -3.5F, -13F, -3.5F, 7, 3, 7);
                box(p, false, -5F, -16F, -5F, 10, 3, 10);
                break;
            default: // wings
                for (int i = 0; i < 4; i++) {
                    p.addBox(2F + i * 2.5F, -2F - i, 3F, 3, 10 - i, 1);
                    p.addBox(-5F - i * 2.5F, -2F - i, 3F, 3, 10 - i, 1);
                }
        }
    }

    /** Rows 0-19 of the texture are the main colour, rows 20+ the trim. */
    private static void box(ModelRenderer p, boolean trim, float x, float y, float z, int w, int h, int d) {
        p.setTextureOffset(0, trim ? 20 : 0).addBox(x, y, z, w, h, d);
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
        for (int worn : entry.worn) {
            int id = worn - 1;
            if (id < 0 || id >= parts.length) continue;
            Cosmetics.Item item = Cosmetics.ALL.get(id);
            ModelRenderer bone = bone(body, item.slot);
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
