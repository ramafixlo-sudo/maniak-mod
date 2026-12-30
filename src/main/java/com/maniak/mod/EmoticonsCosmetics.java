package com.maniak.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.Entity;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import javax.vecmath.Matrix4f;
import java.lang.reflect.Method;
import java.nio.FloatBuffer;
import java.util.List;
import java.util.Map;

/**
 * Emoticons draws players with its own skeleton and animations. Instead of replacing that, the
 * cosmetics are drawn right after it, glued to the bones it has just posed. Done by reflection,
 * so the mod does not need Emoticons to build or run.
 */
public class EmoticonsCosmetics {
    private static final FloatBuffer MATRIX = BufferUtils.createFloatBuffer(16);
    private static Method get;
    private static boolean broken;

    static void render(AbstractClientPlayer player, PacketState.Entry entry, double x, double y, double z,
                       float partial) {
        if (broken || entry.team == 0 || entry.morphed || player.isInvisible() || player.isPlayerSleeping()) return;
        boolean dressed = false;
        for (int worn : entry.worn) dressed |= worn > 0;
        if (!dressed) return;
        try {
            if (get == null) {
                get = Class.forName("mchorse.emoticons.capabilities.cosmetic.Cosmetic")
                        .getMethod("get", Entity.class);
            }
            Object cap = get.invoke(null, player);
            if (cap == null) return;
            Object animator = field(cap, "animator");
            if (animator == null) return;
            Object animation = field(animator, "animation");
            if (animation == null) return;
            List<?> meshes = (List<?>) field(animation, "meshes");
            if (meshes.isEmpty()) return;
            Object armature = meshes.get(0).getClass().getMethod("getCurrentArmature").invoke(meshes.get(0));
            Map<?, ?> bones = (Map<?, ?>) field(armature, "bones");
            Matrix4f[] matrices = (Matrix4f[]) field(armature, "matrices");
            float scale = (Float) field(field(animator, "userConfig"), "scale");
            draw(player, entry, bones, matrices, scale, x, y, z, partial);
        } catch (Exception e) {
            broken = true;
            e.printStackTrace();
        }
    }

    private static Object field(Object owner, String name) throws Exception {
        return owner.getClass().getField(name).get(owner);
    }

    private static void draw(AbstractClientPlayer player, PacketState.Entry entry, Map<?, ?> bones,
                             Matrix4f[] matrices, float scale, double x, double y, double z, float partial)
            throws Exception {
        float turn = player.renderYawOffset - player.prevRenderYawOffset;
        while (turn < -180) turn += 360;
        while (turn >= 180) turn -= 360;
        float yaw = player.prevRenderYawOffset + turn * partial;
        boolean slim = "slim".equals(player.getSkinType());
        float age = player.ticksExisted + partial;

        GlStateManager.color(1, 1, 1, 1);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableTexture2D();
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.scale(scale, scale, scale);
        GlStateManager.rotate(360 - yaw, 0, 1, 0);
        for (int worn : entry.worn) {
            int id = worn - 1;
            if (id < 0 || id >= Cosmetics.ALL.size()) continue;
            CosmeticModels.Piece piece = CosmeticModels.get(id, slim);
            Minecraft.getMinecraft().getTextureManager().bindTexture(piece.texture);
            for (CosmeticModels.Bit bit : piece.bits) {
                Object bone = bones.get(boneName(piece.slot, bit.lower));
                if (bone == null) continue;
                GlStateManager.pushMatrix();
                multiply(matrices[(Integer) field(bone, "index")]);
                // from the bind pose of the skeleton into vanilla model coordinates
                GlStateManager.translate(0, 1.5F, 0);
                GlStateManager.scale(1, -1, -1);
                bit.render(pivotX(piece.slot), pivotY(piece.slot), 0, 0, 0, 0, age);
                GlStateManager.popMatrix();
            }
        }
        GlStateManager.popMatrix();
        GlStateManager.disableRescaleNormal();
    }

    private static void multiply(Matrix4f m) {
        MATRIX.clear();
        // OpenGL wants columns first
        for (int column = 0; column < 4; column++) {
            for (int row = 0; row < 4; row++) MATRIX.put(m.getElement(row, column));
        }
        MATRIX.flip();
        GL11.glMultMatrix(MATRIX);
    }

    private static String boneName(int slot, boolean lower) {
        switch (slot) {
            case Cosmetics.HEAD:
            case Cosmetics.FACE:
                return "head";
            case Cosmetics.TORSO:
                return lower ? "body" : "low_body";
            case Cosmetics.LARM:
                return lower ? "low_left_arm" : "left_arm";
            case Cosmetics.RARM:
                return lower ? "low_right_arm" : "right_arm";
            case Cosmetics.LLEG:
                return lower ? "low_left_leg" : "left_leg";
            case Cosmetics.RLEG:
                return lower ? "low_leg_right" : "right_leg";
            default: // back
                return "low_body";
        }
    }

    private static float pivotX(int slot) {
        switch (slot) {
            case Cosmetics.LARM:
                return 5;
            case Cosmetics.RARM:
                return -5;
            case Cosmetics.LLEG:
                return 2;
            case Cosmetics.RLEG:
                return -2;
            default:
                return 0;
        }
    }

    private static float pivotY(int slot) {
        if (slot == Cosmetics.LARM || slot == Cosmetics.RARM) return 2;
        return slot == Cosmetics.LLEG || slot == Cosmetics.RLEG ? 12 : 0;
    }
}
