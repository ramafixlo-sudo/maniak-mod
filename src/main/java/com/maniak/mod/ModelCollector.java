package com.maniak.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ModelBiped;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.math.MathHelper;

/**
 * Hunched brute in an iron cage helmet, built on a full skeleton: pelvis, belly, chest, neck, jaw,
 * shoulders, elbows, wrists, hips, knees and ankles.
 */
public class ModelCollector extends ModelBiped {
    /** Set by the renderer of a morphed player, so the sack goes when that player carries someone. */
    static boolean carrying;
    /** Skin of the morphed player being drawn, -1 while drawing anybody else. */
    static int playerSkin = -1;

    /** Arm angles that put both fists on the saw: {x, z, elbow} for right and left. */
    private static final float[][] IDLE = {{0.73F, -0.62F, -1.8F}, {-0.14F, 1.07F, -0.94F}},
            RUN = {{0.64F, -0.77F, -1.97F}, {0.16F, 1.56F, -1.41F}},
            STRIKE = {{0.41F, -0.89F, -1.94F}, {-1.81F, -1.39F, -1.49F}};
    /** Saw place for the same poses: {y, z, pitch}. */
    private static final float[][] SAW = {{5, -9, 0.25F}, {-2, -11, -0.45F}, {-6, -12, -0.9F}};

    private final ModelRenderer pelvis, belly, chest, neck, head, jaw, eye, sack, flapFront, flapBack, saw;
    private final ModelRenderer hat, beard, garland;
    private final Arm right, left;
    private final Leg rightLeg, leftLeg;
    private boolean sawOut;

    private static class Arm {
        ModelRenderer upper, fore, hand, fingers;
    }

    private static class Leg {
        ModelRenderer thigh, shin, foot;
    }

    public ModelCollector() {
        textureWidth = 128;
        textureHeight = 128;

        pelvis = part(0, 4, 0);
        box(pelvis, 0, 64, -7.5F, -3, -4.5F, 15, 4, 9); // belt
        box(pelvis, 0, 80, -2, -3, -5.4F, 4, 4, 1); // buckle
        for (int i = -1; i <= 1; i += 2) {
            box(pelvis, 0, 80, i * 6 - 0.5F, 0, -5.2F, 1, 5, 1); // hooks
            box(pelvis, 0, 80, i * 6 - 0.5F - i, 4, -5.2F, 2, 1, 1);
        }
        flapFront = child(pelvis, 0, 1, -4.6F);
        box(flapFront, 64, 0, -5, 0, 0, 4, 9, 1);
        box(flapFront, 64, 0, -0.5F, 0, 0, 6, 7, 1);
        flapBack = child(pelvis, 0, 1, 4);
        box(flapBack, 64, 0, -7, 0, 0, 14, 7, 1);

        belly = child(pelvis, 0, -2, 0);
        box(belly, 0, 0, -6.5F, -6, -4, 13, 7, 8);
        box(belly, 64, 0, -5.5F, -6, -4.8F, 11, 8, 1); // apron

        chest = child(belly, 0, -5, 0);
        box(chest, 0, 0, -8.5F, -11, -4.5F, 17, 11, 9);
        box(chest, 64, 0, -6, -7, -5.5F, 12, 7, 1); // apron bib
        box(chest, 0, 64, -10.5F, -12.5F, -5, 6, 4, 10); // shoulder plate
        box(chest, 0, 64, -11.5F, -10, -4, 2, 3, 8);
        for (int i = 0; i < 3; i++) {
            box(chest, 0, 80, -10 + i * 2, -15.5F, -3, 1, 3, 1);
            box(chest, 0, 80, -10 + i * 2, -14.5F, 1, 1, 2, 1);
        }
        for (int i = 0; i < 8; i++) box(chest, 0, 80, -6.5F + i * 1.8F, -10 + i * 1.4F, -6, 2, 2, 1); // chain
        for (int i = 0; i < 6; i++) box(chest, 0, 80, -1, -10 + i * 2.6F, 4.4F, 2, 2, 1); // spine plates
        for (int i = 0; i < 3; i++) {
            box(chest, 0, 80, -8.8F, -8 + i * 2.5F, -4.8F, 4, 1, 1); // ribs of iron
            box(chest, 0, 80, 4.8F, -8 + i * 2.5F, -4.8F, 4, 1, 1);
        }
        sack = child(chest, 0, -6, 4.5F);
        box(sack, 72, 32, -5, 0, 0.6F, 10, 12, 3);
        box(sack, 0, 80, -2, -3, 0.6F, 4, 3, 2);

        neck = child(chest, 0, -10, -1);
        box(neck, 0, 32, -2.5F, -3, -2.5F, 5, 4, 5);
        head = child(neck, 0, -2, -1);
        box(head, 32, 32, -4.5F, -9, -4.5F, 9, 8, 9);
        box(head, 0, 64, -5.5F, -10, -5.5F, 11, 2, 11); // cage helmet
        box(head, 0, 64, -5.5F, -1.5F, -5.5F, 11, 1, 11);
        for (int i = -1; i <= 1; i++) box(head, 0, 80, i * 3.4F - 0.5F, -8, -5.6F, 1, 7, 1);
        box(head, 0, 80, -5.5F, -5, -5.7F, 11, 1, 1);
        for (int side = -1; side <= 1; side += 2) {
            box(head, 0, 80, side * 5 - 0.5F, -8, -0.5F, 1, 7, 1);
            box(head, 0, 80, side * 5 - 0.5F, -8, 4.5F, 1, 7, 1);
            box(head, 0, 80, side * 6 - 1, -6, -2, 2, 3, 3); // bolts
        }
        jaw = child(head, 0, -1.5F, 1);
        box(jaw, 32, 32, -4, 0, -5.5F, 8, 3, 6);
        for (int i = 0; i < 4; i++) box(jaw, 104, 64, -3 + i * 1.8F, -1, -5.4F, 1, 1, 1); // teeth
        eye = child(head, 0, 0, 0);
        box(eye, 104, 64, 0.5F, -6.5F, -4.9F, 3, 2, 1);

        // New Year outfit
        hat = child(head, 0, -10, 0);
        box(hat, 0, 114, -5.8F, -1.5F, -5.8F, 11, 2, 11);
        box(hat, 88, 96, -4.5F, -4, -4.5F, 9, 3, 9);
        box(hat, 88, 96, -2.5F, -6.5F, -2.5F, 7, 3, 6);
        box(hat, 88, 96, 1, -7.5F, -1, 7, 2, 3);
        box(hat, 88, 96, 6, -6, -0.5F, 2, 4, 2);
        box(hat, 0, 114, 5.5F, -3, -1, 3, 3, 3); // pompom
        beard = child(jaw, 0, 0, 0);
        box(beard, 0, 114, -4.5F, 1.5F, -6.5F, 9, 3, 2);
        box(beard, 0, 114, -3, 4.5F, -6.3F, 6, 3, 2);
        box(beard, 0, 114, -1.5F, 7.5F, -6.1F, 3, 2, 1);
        garland = child(chest, 0, 0, 0);
        for (int i = 0; i < 11; i++) {
            float x = -8 + i * 1.6F, y = -8.5F + MathHelper.sin(i / 10F * (float) Math.PI) * 3.5F;
            box(garland, 64 + i % 4 * 8, 88, x - 0.5F, y, -6.6F, 1, 2, 1);
            box(garland, 64, 64, x - 0.2F, y - 1, -6.3F, 2, 1, 1);
        }

        right = arm(-1);
        left = arm(1);
        rightLeg = leg(-4);
        leftLeg = leg(4);
        saw = ChainsawModel.build(this);
        chest.addChild(saw);
    }

    private Arm arm(int side) {
        Arm a = new Arm();
        a.upper = child(chest, side * 10.5F, -8, 0);
        box(a.upper, 0, 32, -3, -3, -3, 6, 5, 6); // shoulder ball
        box(a.upper, 0, 32, -2.5F, 1, -2.5F, 5, 10, 5);
        box(a.upper, 0, 64, -3, 3, -3, 6, 2, 6); // strap
        a.fore = child(a.upper, 0, 10, 0);
        box(a.fore, 0, 32, -2.4F, -0.5F, -2.4F, 5, 9, 5);
        box(a.fore, 0, 64, -3, 2, -3, 6, 5, 6); // bracer
        box(a.fore, 0, 80, -0.5F, -2, 2.2F, 1, 3, 2); // elbow spike
        a.hand = child(a.fore, 0, 9, 0);
        box(a.hand, 32, 32, -3, 0, -3, 6, 4, 6);
        box(a.hand, 32, 32, -side * 3 - 1, 1, -1, 2, 4, 2); // thumb
        a.fingers = child(a.hand, 0, 4, 0);
        for (int i = -1; i <= 1; i++) box(a.fingers, 32, 32, i * 2.1F - 1, 0, -2.5F, 2, 4, 2);
        return a;
    }

    private Leg leg(float x) {
        Leg l = new Leg();
        l.thigh = part(x, 4, 0);
        box(l.thigh, 96, 0, -3, 0, -3, 6, 10, 6);
        box(l.thigh, 0, 64, -3.5F, 2, -3.5F, 7, 2, 7);
        l.shin = child(l.thigh, 0, 10, 0);
        box(l.shin, 96, 0, -2.9F, -0.5F, -2.9F, 6, 8, 6);
        box(l.shin, 0, 64, -3.5F, -2, -3.8F, 7, 3, 2); // knee plate
        l.foot = child(l.shin, 0, 7, 0);
        box(l.foot, 64, 64, -4, -2, -4.5F, 8, 5, 8);
        box(l.foot, 64, 64, -3.5F, 0, -6.5F, 7, 3, 2); // toe
        box(l.foot, 0, 80, -3, 0.5F, -7, 6, 1, 1);
        return l;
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

    static int skin(Entity e) {
        if (playerSkin >= 0) return playerSkin;
        return e instanceof EntityCollector ? ((EntityCollector) e).skin() : 0;
    }

    @Override
    public void render(Entity entity, float swing, float amount, float age, float headYaw, float headPitch,
                       float scale) {
        boolean newYear = skin(entity) == 1;
        hat.showModel = beard.showModel = garland.showModel = newYear;
        setRotationAngles(swing, amount, age, headYaw, headPitch, scale, entity);
        pelvis.render(scale);
        rightLeg.thigh.render(scale);
        leftLeg.thigh.render(scale);
        // the eye burns in the dark
        float x = OpenGlHelper.lastBrightnessX, y = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
        GlStateManager.pushMatrix();
        pelvis.postRender(scale);
        belly.postRender(scale);
        chest.postRender(scale);
        neck.postRender(scale);
        head.postRender(scale);
        eye.render(scale * 1.01F);
        GlStateManager.popMatrix();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, x, y);
    }

    private static void pose(Arm a, float x, float z, float elbow) {
        a.upper.rotateAngleX = x;
        a.upper.rotateAngleY = 0;
        a.upper.rotateAngleZ = z;
        a.fore.rotateAngleX = elbow;
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }

    @Override
    public void setRotationAngles(float swing, float amount, float age, float headYaw, float headPitch,
                                  float scale, Entity entity) {
        amount = Math.min(1F, amount);
        float step = MathHelper.cos(swing * 0.55F);
        float lift = MathHelper.sin(swing * 0.55F);
        float breathe = MathHelper.sin(age * 0.07F);
        sawOut = entity instanceof EntityLivingBase
                && ((EntityLivingBase) entity).getHeldItemMainhand().getItem() == ManiakMod.chainsaw;
        boolean scream = Minecraft.getSystemTime() < Hud.screamUntil;
        float run = Math.max(0, Math.min(1, (amount - 0.25F) * 2F));

        // spine: hips sway, shoulders twist against them
        pelvis.rotateAngleY = step * 0.1F * amount;
        pelvis.rotateAngleZ = step * 0.05F * amount;
        pelvis.rotationPointY = 4 + Math.abs(lift) * 0.8F * amount;
        belly.rotateAngleX = 0.1F + amount * 0.08F + breathe * 0.015F + (carrying ? 0.12F : 0);
        belly.rotateAngleY = -step * 0.08F * amount;
        chest.rotateAngleX = 0.08F + amount * 0.08F + breathe * 0.025F;
        chest.rotateAngleY = -step * 0.14F * amount;
        chest.rotateAngleZ = step * 0.04F * amount;
        neck.rotateAngleX = -0.1F - amount * 0.1F;
        neck.rotateAngleY = headYaw * 0.0087F;
        head.rotateAngleY = headYaw * 0.0087F;
        head.rotateAngleX = headPitch * 0.0174533F - 0.05F;
        head.rotateAngleZ = 0.08F + breathe * 0.03F;
        jaw.rotateAngleX = 0.1F + breathe * 0.08F;

        // legs: hips swing, knees fold on the way forward, feet stay near level
        rightLeg.thigh.rotateAngleX = step * 0.85F * amount;
        leftLeg.thigh.rotateAngleX = -step * 0.85F * amount;
        rightLeg.thigh.rotateAngleZ = 0.05F;
        leftLeg.thigh.rotateAngleZ = -0.05F;
        rightLeg.shin.rotateAngleX = (Math.max(0, lift) * 1.2F + 0.1F) * amount + 0.06F;
        leftLeg.shin.rotateAngleX = (Math.max(0, -lift) * 1.2F + 0.1F) * amount + 0.06F;
        for (Leg l : new Leg[]{rightLeg, leftLeg}) {
            l.foot.rotateAngleX = -(l.thigh.rotateAngleX + l.shin.rotateAngleX) * 0.7F;
        }
        flapFront.rotateAngleX = -Math.abs(step) * 0.55F * amount;
        flapBack.rotateAngleX = Math.abs(step) * 0.55F * amount + amount * 0.15F;

        pose(right, -step * 0.6F * amount + 0.05F, 0.12F + breathe * 0.04F, -0.35F - breathe * 0.08F - amount * 0.3F);
        pose(left, step * 0.6F * amount + 0.05F, -0.12F - breathe * 0.04F, -0.35F - breathe * 0.08F - amount * 0.3F);
        for (Arm a : new Arm[]{right, left}) {
            a.hand.rotateAngleX = -0.1F;
            a.hand.rotateAngleY = 0;
            a.fingers.rotateAngleX = -0.35F - breathe * 0.2F;
        }

        saw.showModel = sawOut;
        if (sawOut) {
            // low by the hip when walking, hoisted up when running, thrust high for a hit
            float shake = MathHelper.sin(age * 2.6F) * 0.02F;
            float hit = swingProgress > 0 ? MathHelper.sin(swingProgress * (float) Math.PI) : 0;
            float[] r = new float[3], l = new float[3], s = new float[3];
            for (int i = 0; i < 3; i++) {
                r[i] = mix(mix(IDLE[0][i], RUN[0][i], run), STRIKE[0][i], hit);
                l[i] = mix(mix(IDLE[1][i], RUN[1][i], run), STRIKE[1][i], hit);
                s[i] = mix(mix(SAW[0][i], SAW[1][i], run), SAW[2][i], hit);
            }
            pose(right, r[0] + shake, r[1], r[2]);
            pose(left, l[0] - shake, l[1], l[2]);
            saw.setRotationPoint(-3 + shake * 8, s[0], s[1]);
            saw.rotateAngleX = s[2] + shake;
            for (Arm a : new Arm[]{right, left}) a.fingers.rotateAngleX = -1.5F;
            right.hand.rotateAngleX = left.hand.rotateAngleX = 0;
        } else if (swingProgress > 0) {
            // overhead chop
            float k = MathHelper.sin(MathHelper.sqrt(swingProgress) * (float) Math.PI);
            pose(right, -2.7F * (1 - swingProgress) - 0.3F * k, 0.1F, -1.1F * (1 - swingProgress));
            chest.rotateAngleY -= k * 0.35F;
            belly.rotateAngleX += k * 0.2F;
        }
        if (carrying && !sawOut) {
            // arm stretched back, hauling the rope
            pose(left, 0.85F, -0.25F, -0.2F);
            left.fingers.rotateAngleX = -1.5F;
        }
        if (scream) {
            neck.rotateAngleX = -0.3F;
            head.rotateAngleX = -0.45F + MathHelper.sin(age * 3F) * 0.08F;
            chest.rotateAngleX = -0.1F;
            jaw.rotateAngleX = 0.75F;
            if (!sawOut) {
                pose(right, -0.3F, 1.3F, -1.2F);
                pose(left, -0.3F, -1.3F, -1.2F);
                right.fingers.rotateAngleX = left.fingers.rotateAngleX = 0.1F;
            }
        }
        // the full sack is drawn on the floor behind him by SackFx
        sack.showModel = !carrying;
    }

    /** Moves to the right palm, for the held item layer. */
    void toHand(float scale) {
        pelvis.postRender(scale);
        belly.postRender(scale);
        chest.postRender(scale);
        right.upper.postRender(scale);
        right.fore.postRender(scale);
        right.hand.postRender(scale);
    }

    /** Only the head, for the jumpscare. */
    void renderHead(float scale) {
        head.rotateAngleX = head.rotateAngleY = head.rotateAngleZ = 0;
        head.setRotationPoint(0, 0, 0);
        jaw.rotateAngleX = 0.6F;
        hat.showModel = beard.showModel = false;
        head.render(scale);
        head.setRotationPoint(0, -2, -1);
    }
}
