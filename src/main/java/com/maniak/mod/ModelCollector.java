package com.maniak.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.MathHelper;

/** Hunched brute in an iron cage helmet, leather apron and a burlap sack on his back. */
public class ModelCollector extends ModelBiped {
    /** Set by the renderer of a morphed player, so the sack fills when that player carries someone. */
    static boolean carrying;

    private final ModelRenderer torso, head, eye, rightArm, leftArm, rightLeg, leftLeg, sackEmpty, sackFull;

    public ModelCollector() {
        textureWidth = 128;
        textureHeight = 128;

        torso = part(0, 4, 0);
        box(torso, 0, 0, -8, -18, -4.5F, 16, 18, 9);
        box(torso, 64, 0, -6, -13, -5.6F, 12, 22, 1); // apron
        box(torso, 0, 64, -8.5F, -2, -5, 17, 3, 10); // belt
        box(torso, 0, 64, -10, -20, -5, 6, 4, 10); // shoulder plate
        for (int i = 0; i < 8; i++) box(torso, 0, 80, -7 + i * 1.9F, -17 + i * 1.6F, -6, 2, 2, 1); // chain
        box(torso, 0, 80, -2, -3, -6.2F, 3, 4, 1);

        sackEmpty = child(torso, 0, -13, 4.5F);
        box(sackEmpty, 72, 32, -5, 0, 0, 10, 14, 3);
        box(sackEmpty, 0, 80, -2, -3, 0, 4, 3, 2);
        sackFull = child(torso, 0, -15, 4.5F);
        box(sackFull, 72, 32, -7, 1, 0, 14, 15, 9);
        box(sackFull, 72, 32, -5, 16, 1, 10, 3, 7);
        box(sackFull, 0, 80, -2, -3, 2, 4, 4, 4);

        head = part(0, -13, -2);
        box(head, 32, 32, -4.5F, -10, -4.5F, 9, 10, 9);
        // cage helmet: top ring, bottom ring and bars
        box(head, 0, 64, -5.5F, -11, -5.5F, 11, 2, 11);
        box(head, 0, 64, -5.5F, -1.5F, -5.5F, 11, 2, 11);
        for (int i = -1; i <= 1; i++) box(head, 0, 80, i * 3.4F - 0.5F, -9, -5.6F, 1, 8, 1);
        box(head, 0, 80, -5.5F, -5, -5.7F, 11, 1, 1);
        for (int side = -1; side <= 1; side += 2) {
            box(head, 0, 80, side * 5 - 0.5F, -9, -0.5F, 1, 8, 1);
            box(head, 0, 80, side * 5 - 0.5F, -9, 4.5F, 1, 8, 1);
        }
        eye = child(head, 0, 0, 0);
        box(eye, 104, 64, 0.5F, -7.5F, -4.9F, 3, 2, 1);

        rightArm = arm(-1);
        leftArm = arm(1);
        rightLeg = leg(-4);
        leftLeg = leg(4);
    }

    private ModelRenderer arm(int side) {
        ModelRenderer r = part(side * 10.5F, -11, 0);
        box(r, 0, 32, -2.5F, -2, -2.5F, 5, 22, 5);
        box(r, 0, 64, -3, 9, -3, 6, 5, 6); // bracer
        box(r, 32, 32, -3.5F, 19, -3.5F, 7, 6, 7); // fist
        return r;
    }

    private ModelRenderer leg(float x) {
        ModelRenderer r = part(x, 4, 0);
        box(r, 96, 0, -3, 0, -3, 6, 20, 6);
        box(r, 64, 64, -4, 15, -5, 8, 5, 9);
        box(r, 0, 64, -3.5F, 7, -3.5F, 7, 2, 7);
        return r;
    }

    private ModelRenderer part(float x, float y, float z) {
        ModelRenderer r = new ModelRenderer(this);
        r.setRotationPoint(x, y, z);
        return r;
    }

    private ModelRenderer child(ModelRenderer parent, float x, float y, float z) {
        ModelRenderer r = part(x, y, z);
        parent.addChild(r);
        return r;
    }

    private static void box(ModelRenderer r, int u, int v, float x, float y, float z, int w, int h, int d) {
        r.setTextureOffset(u, v).addBox(x, y, z, w, h, d);
    }

    /** The hand that holds the chainsaw, for the held item layer. */
    ModelRenderer weaponArm() {
        return rightArm;
    }

    @Override
    public void render(Entity entity, float swing, float amount, float age, float headYaw, float headPitch,
                       float scale) {
        setRotationAngles(swing, amount, age, headYaw, headPitch, scale, entity);
        torso.render(scale);
        head.render(scale);
        rightArm.render(scale);
        leftArm.render(scale);
        rightLeg.render(scale);
        leftLeg.render(scale);
        // the eye burns in the dark
        float x = OpenGlHelper.lastBrightnessX, y = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GlStateManager.pushMatrix();
        head.postRender(scale);
        eye.render(scale * 1.02F);
        GlStateManager.popMatrix();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, x, y);
    }

    @Override
    public void setRotationAngles(float swing, float amount, float age, float headYaw, float headPitch,
                                  float scale, Entity entity) {
        amount = Math.min(1F, amount);
        float step = MathHelper.cos(swing * 0.55F);
        float breathe = MathHelper.sin(age * 0.07F);
        boolean saw = entity instanceof EntityLivingBase
                && ((EntityLivingBase) entity).getHeldItemMainhand().getItem() == ManiakMod.chainsaw;
        boolean scream = Minecraft.getSystemTime() < Hud.screamUntil;

        torso.rotateAngleX = 0.16F + breathe * 0.02F + amount * 0.1F + (carrying ? 0.18F : 0);
        torso.rotateAngleZ = step * 0.09F * amount;
        torso.rotateAngleY = step * 0.12F * amount;
        head.rotateAngleY = headYaw * 0.0174533F;
        head.rotateAngleX = headPitch * 0.0174533F;
        head.rotateAngleZ = 0.08F + breathe * 0.03F;

        rightLeg.rotateAngleX = step * 0.9F * amount;
        leftLeg.rotateAngleX = -step * 0.9F * amount;
        rightArm.rotateAngleX = -step * 0.6F * amount + 0.1F;
        leftArm.rotateAngleX = step * 0.6F * amount + 0.1F;
        rightArm.rotateAngleY = leftArm.rotateAngleY = 0;
        rightArm.rotateAngleZ = 0.09F + breathe * 0.04F;
        leftArm.rotateAngleZ = -0.09F - breathe * 0.04F;

        if (saw) {
            // chainsaw held low in front, shaking with the engine
            float shake = MathHelper.sin(age * 2.6F) * 0.035F;
            rightArm.rotateAngleX = -0.85F + shake + step * 0.1F * amount;
            rightArm.rotateAngleZ = 0.05F + shake;
            leftArm.rotateAngleX = -0.9F - shake;
            leftArm.rotateAngleZ = 0.45F;
        }
        if (swingProgress > 0) {
            // overhead chop
            float s = MathHelper.sin(MathHelper.sqrt(swingProgress) * (float) Math.PI);
            rightArm.rotateAngleX = -2.7F * (1 - swingProgress) - 0.3F * s;
            torso.rotateAngleY -= s * 0.35F;
            torso.rotateAngleX += s * 0.2F;
        }
        if (carrying) {
            leftArm.rotateAngleX = -2.6F;
            leftArm.rotateAngleZ = -0.35F;
            sackFull.rotateAngleZ = MathHelper.sin(age * 0.45F) * 0.09F;
            sackFull.rotateAngleX = MathHelper.sin(age * 0.31F) * 0.07F;
        }
        if (scream) {
            head.rotateAngleX = -0.6F + MathHelper.sin(age * 3F) * 0.08F;
            torso.rotateAngleX = -0.05F;
            rightArm.rotateAngleX = leftArm.rotateAngleX = -0.3F;
            rightArm.rotateAngleZ = 1.3F;
            leftArm.rotateAngleZ = -1.3F;
        }
        sackFull.showModel = carrying;
        sackEmpty.showModel = !carrying;
    }

    /** Only the head, for the jumpscare. */
    void renderHead(float scale) {
        head.rotateAngleX = head.rotateAngleY = head.rotateAngleZ = 0;
        head.setRotationPoint(0, 0, 0);
        head.render(scale);
        head.setRotationPoint(0, -13, -2);
    }
}
