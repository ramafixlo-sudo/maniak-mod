package com.maniak.mod;

import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.entity.RenderLivingBase;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.entity.layers.LayerBipedArmor;
import net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;

/** A player-shaped body that can stand, crawl or lie wounded. Also draws the test bots. */
public class RenderBody extends RenderLivingBase<EntityLivingBase> {
    public RenderBody(RenderManager manager, boolean slim) {
        super(manager, new Pose(slim), 0.5F);
        addLayer(new LayerBipedArmor(this));
        addLayer(new LayerHeldItem(this) {
            @Override
            public void doRenderLayer(EntityLivingBase e, float swing, float amount, float partial, float age,
                                      float yaw, float pitch, float scale) {
                if (!LayerChainsaw.holds(e)) super.doRenderLayer(e, swing, amount, partial, age, yaw, pitch, scale);
            }
        });
        addLayer(new LayerChainsaw((ModelPlayer) mainModel));
        addLayer(new LayerAccessories(this, (ModelPlayer) mainModel));
    }

    private static boolean downed(Entity e) {
        PacketState.Entry entry = ClientProxy.state.entry(e.getName());
        return entry != null && (entry.downed || e instanceof EntityBot && entry.dead);
    }

    private static boolean crawling(Entity e) {
        PacketState.Entry entry = ClientProxy.state.entry(e.getName());
        return entry != null && entry.crawl;
    }

    @Override
    public void doRender(EntityLivingBase e, double x, double y, double z, float yaw, float partial) {
        // a bot in the sack is not seen, and a hooked one is pulled up
        int capture = SackFx.capture(e);
        if (e instanceof EntityBot && capture == Capture.SACK && !SackFx.drawingVictim) return;
        ((ModelPlayer) mainModel).isSneak = e.isSneaking();
        GlStateManager.pushMatrix();
        // bots sink into the floor here; players are shifted by the caller
        if (e instanceof EntityBot) {
            double sink = WorldFx.depth(e.getEntityId()) + (capture == Capture.HOOK ? SackFx.sinking(e) : 0);
            GlStateManager.translate(0, -sink, 0);
        }
        super.doRender(e, x, y, z, yaw, partial);
        GlStateManager.popMatrix();
    }

    @Override
    protected void applyRotations(EntityLivingBase e, float age, float yaw, float partial) {
        super.applyRotations(e, age, yaw, partial);
        if (downed(e) || crawling(e) || SackFx.drawingVictim) {
            GlStateManager.translate(0, 0.2F, 0);
            GlStateManager.rotate(-90, 1, 0, 0);
            GlStateManager.translate(0, -0.9F, 0);
        }
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GlStateManager.scale(0.9375F, 0.9375F, 0.9375F);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityLivingBase e) {
        if (e instanceof AbstractClientPlayer) return ((AbstractClientPlayer) e).getLocationSkin();
        return DefaultPlayerSkin.getDefaultSkinLegacy();
    }

    /** Vanilla walking plus crawl and wounded poses. */
    private static class Pose extends ModelPlayer {
        Pose(boolean slim) {
            super(0F, slim);
        }

        @Override
        public void setRotationAngles(float swing, float amount, float age, float headYaw, float headPitch,
                                      float scale, Entity e) {
            super.setRotationAngles(swing, amount, age, headYaw, headPitch, scale, e);
            boolean crawl = crawling(e), down = downed(e);
            if (e instanceof EntityLivingBase && LayerChainsaw.holds((EntityLivingBase) e) && !crawl && !down) {
                // one hand low on the rear handle, the other reaching to the hoop on top
                float run = Math.max(0, Math.min(1, (amount - 0.35F) * 2F));
                bipedRightArm.rotateAngleX = -0.39F - run * 0.3F;
                bipedRightArm.rotateAngleY = 0;
                bipedRightArm.rotateAngleZ = -0.47F - run * 0.08F;
                bipedLeftArm.rotateAngleX = -0.77F - run * 0.25F;
                bipedLeftArm.rotateAngleY = 0;
                bipedLeftArm.rotateAngleZ = 0.89F + run * 0.35F;
                copy();
                return;
            }
            boolean hooked = SackFx.capture(e) == Capture.HOOK;
            boolean stuffed = SackFx.drawingVictim;
            if (!crawl && !down && !hooked && !stuffed) return;
            if (hooked || stuffed) {
                // limp: hanging from the hook, or kicking on the way into the sack
                float kick = (float) Math.sin(age * (stuffed ? 1.1F : 0.09F)) * (stuffed ? 0.6F : 0.12F);
                bipedRightArm.rotateAngleX = stuffed ? -2.8F + kick : 0.15F + kick;
                bipedLeftArm.rotateAngleX = stuffed ? -2.8F - kick : 0.15F - kick;
                bipedRightArm.rotateAngleZ = 0.2F;
                bipedLeftArm.rotateAngleZ = -0.2F;
                bipedRightLeg.rotateAngleX = kick;
                bipedLeftLeg.rotateAngleX = -kick;
                bipedRightLeg.rotateAngleZ = 0.05F;
                bipedLeftLeg.rotateAngleZ = -0.05F;
                bipedHead.rotateAngleX = hooked ? 0.6F : -0.2F;
                bipedHead.rotateAngleZ = hooked ? 0.35F : 0;
                copy();
                return;
            }
            float move = down ? 0 : Math.min(1F, amount * 3F);
            float wave = (float) Math.sin(swing * 0.9F) * move;
            float breathe = down ? (float) Math.sin(age * 0.12F) * 0.08F : 0;
            // arms reach forward and pull in turn, legs push
            bipedRightArm.rotateAngleX = -2.6F + wave * 0.6F + breathe;
            bipedLeftArm.rotateAngleX = -2.6F - wave * 0.6F - breathe;
            bipedRightArm.rotateAngleZ = down ? 0.5F : 0.15F + wave * 0.15F;
            bipedLeftArm.rotateAngleZ = down ? -0.2F : -0.15F + wave * 0.15F;
            bipedRightLeg.rotateAngleX = -wave * 0.45F;
            bipedLeftLeg.rotateAngleX = wave * 0.45F;
            bipedRightLeg.rotateAngleZ = down ? 0.15F : 0.05F;
            bipedLeftLeg.rotateAngleZ = down ? -0.1F : -0.05F;
            bipedHead.rotateAngleX = down ? -0.35F : -1.25F;
            bipedHead.rotateAngleZ = down ? 0.4F : 0;
            copy();
        }

        private void copy() {
            ModelBase.copyModelAngles(bipedHead, bipedHeadwear);
            ModelBase.copyModelAngles(bipedRightArm, bipedRightArmwear);
            ModelBase.copyModelAngles(bipedLeftArm, bipedLeftArmwear);
            ModelBase.copyModelAngles(bipedRightLeg, bipedRightLegwear);
            ModelBase.copyModelAngles(bipedLeftLeg, bipedLeftLegwear);
        }
    }
}
