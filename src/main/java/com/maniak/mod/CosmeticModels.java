package com.maniak.mod;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelBox;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.util.ResourceLocation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Geometry of every cosmetic, in vanilla pixel coordinates around the bone's pivot. Each box set is
 * tied to the upper or lower half of a limb, so it can follow bending skeletons too.
 */
public class CosmeticModels {
    public static final float SCALE = 0.0625F;
    private static final int PLAIN = 0, WING_LEFT = 1, WING_RIGHT = 2, HALO = 3;
    /** Texture areas: accessories have three colours, clothing keeps two swatches for its extras. */
    private static final int[][] HAT = {{0, 0}, {0, 20}, {40, 20}};
    private static final int[][] CLOTH = {{0, 16}, {32, 16}};

    public static class Bit {
        public final ModelRenderer renderer;
        public final boolean lower;
        private final boolean glow;
        private final int anim;

        private Bit(boolean lower, boolean glow, int anim) {
            this.renderer = new ModelRenderer(DUMMY, 0, 0);
            renderer.setTextureSize(64, 32);
            this.lower = lower;
            this.glow = glow;
            this.anim = anim;
        }

        /** Draws with the renderer's pivot at the given bone pivot. */
        public void render(float x, float y, float z, float rx, float ry, float rz, float age) {
            renderer.rotationPointX = x;
            renderer.rotationPointY = y;
            renderer.rotationPointZ = z;
            renderer.rotateAngleX = rx;
            renderer.rotateAngleY = ry;
            renderer.rotateAngleZ = rz;
            if (anim == WING_LEFT || anim == WING_RIGHT) {
                float flap = 0.35F + (float) Math.sin(age * 0.18F) * 0.25F;
                renderer.rotateAngleY += anim == WING_LEFT ? -flap : flap;
            } else if (anim == HALO) {
                renderer.rotationPointY += (float) Math.sin(age * 0.1F) * 0.6F;
                renderer.rotateAngleY += age * 0.03F;
            }
            if (glow) {
                float bx = OpenGlHelper.lastBrightnessX, by = OpenGlHelper.lastBrightnessY;
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240, 240);
                GlStateManager.disableLighting();
                renderer.render(SCALE);
                GlStateManager.enableLighting();
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, bx, by);
            } else {
                renderer.render(SCALE);
            }
        }
    }

    public static class Piece {
        public final List<Bit> bits = new ArrayList<Bit>();
        public final int slot;
        public final ResourceLocation texture;
        private final int[][] colors;

        private Piece(Cosmetics.Item item) {
            slot = item.slot;
            texture = new ResourceLocation(ManiakMod.ID, "textures/models/" + item.texture + ".png");
            colors = item.clothing ? CLOTH : HAT;
        }

        private Bit bit(boolean lower, boolean glow, int anim) {
            for (Bit b : bits) if (b.lower == lower && b.glow == glow && b.anim == anim) return b;
            Bit b = new Bit(lower, glow, anim);
            bits.add(b);
            return b;
        }

        private void cube(Bit bit, int u, int v, float x, float y, float z, int w, int h, int d, float inflate) {
            bit.renderer.cubeList.add(new ModelBox(bit.renderer, u, v, x, y, z, w, h, d, inflate));
        }

        private void to(Bit bit, int color, float x, float y, float z, int w, int h, int d) {
            cube(bit, colors[color][0], colors[color][1], x, y, z, w, h, d, 0);
        }

        private void box(int color, float x, float y, float z, int w, int h, int d) {
            to(bit(false, false, PLAIN), color, x, y, z, w, h, d);
        }

        private void low(int color, float x, float y, float z, int w, int h, int d, float inflate) {
            cube(bit(true, false, PLAIN), colors[color][0], colors[color][1], x, y, z, w, h, d, inflate);
        }

        private void up(int color, float x, float y, float z, int w, int h, int d, float inflate) {
            cube(bit(false, false, PLAIN), colors[color][0], colors[color][1], x, y, z, w, h, d, inflate);
        }

        private void glow(int color, float x, float y, float z, int w, int h, int d) {
            to(bit(false, true, PLAIN), color, x, y, z, w, h, d);
        }
    }

    private static final ModelBase DUMMY = new ModelBase() {
    };
    private static final Map<Integer, Piece> CACHE = new HashMap<Integer, Piece>();

    public static Piece get(int id, boolean slim) {
        int key = id * 2 + (slim ? 1 : 0);
        Piece piece = CACHE.get(key);
        if (piece == null) {
            Cosmetics.Item item = Cosmetics.ALL.get(id);
            piece = new Piece(item);
            if (item.clothing) clothes(piece, item.key.substring(0, item.key.indexOf('_')), slim);
            else accessory(piece, item.key);
            CACHE.put(key, piece);
        }
        return piece;
    }

    private static boolean is(String style, String list) {
        return (" " + list + " ").contains(" " + style + " ");
    }

    private static void clothes(Piece p, String s, boolean slim) {
        int slot = p.slot;
        if (slot == Cosmetics.TORSO) {
            // two halves, so the shirt bends at the waist
            p.cube(p.bit(false, false, PLAIN), 0, 0, -4, 0, -2, 8, 6, 4, 0.36F);
            p.cube(p.bit(true, false, PLAIN), 0, 6, -4, 6, -2, 8, 6, 4, 0.35F);
            if (!is(s, "hoodie medic")) {
                p.low(0, -4, 10, -2, 8, 1, 4, 0.55F);
                p.low(1, -1, 10, -3, 2, 1, 1, 0.15F);
            }
            if (is(s, "suit police pirate ninja hazmat astronaut firefighter")) p.up(0, -4, 0, -2, 8, 1, 4, 0.6F);
            if (is(s, "police")) {
                p.up(1, 1, 3, -3, 2, 2, 1, -0.05F);
                p.up(0, -3, 2, -3, 1, 3, 1, 0);
            } else if (is(s, "knight")) {
                p.up(0, -3, 1, -3, 6, 5, 1, 0.1F);
                p.up(1, -1, 2, -4, 2, 3, 1, -0.2F);
            } else if (is(s, "astronaut")) {
                p.up(0, -3, 1, 2, 6, 7, 3, 0.1F);
                p.glow(1, 1.5F, 3, -3, 1, 1, 1);
            } else if (is(s, "hazmat")) {
                p.up(1, -3, 1, 2, 2, 7, 2, 0.2F);
                p.up(1, 1, 1, 2, 2, 7, 2, 0.2F);
            } else if (is(s, "hoodie")) {
                p.up(0, -3, -1, 2, 6, 4, 2, 0.2F);
                p.low(0, -3, 7, -3, 6, 3, 1, 0);
            } else if (is(s, "ninja")) {
                p.up(1, 2, -3, 2, 1, 4, 1, 0);
                p.up(0, 1, 1, 2, 1, 3, 1, 0.1F);
                p.up(0, 0, 3, 2, 1, 3, 1, 0.1F);
                p.low(0, -1, 6, 2, 1, 3, 1, 0.1F);
            } else if (is(s, "pirate")) {
                p.low(1, -4, 9, -2, 8, 1, 4, 0.6F);
                p.low(1, -3, 10, -3, 1, 4, 1, 0);
            } else if (is(s, "medic")) {
                p.up(1, -1, 3, -3, 2, 4, 1, -0.1F);
                p.up(1, -2, 4, -3, 4, 2, 1, -0.12F);
            } else if (is(s, "firefighter")) {
                p.up(1, -3, 1, 2, 2, 8, 2, 0.2F);
            }
        } else if (slot == Cosmetics.LARM || slot == Cosmetics.RARM) {
            boolean left = slot == Cosmetics.LARM;
            int w = slim ? 3 : 4;
            float x = left ? -1 : slim ? -2 : -3;
            p.cube(p.bit(false, false, PLAIN), 24, 0, x, -2, -2, w, 6, 4, 0.36F);
            p.cube(p.bit(true, false, PLAIN), 24, 6, x, 4, -2, w, 6, 4, 0.35F);
            if (is(s, "knight astronaut firefighter sport camo")) {
                p.up(0, x, -2, -2, w, 2, 4, 0.8F);
                if (is(s, "knight")) p.up(1, x + (w - 2) / 2F, -4, -1, 2, 1, 2, 0.2F);
            }
            if (is(s, "hazmat camo police ninja astronaut knight pirate firefighter")) {
                p.low(0, x, 8, -2, w, 2, 4, 0.55F);
                p.low(1, x, 7, -2, w, 1, 4, 0.6F);
            } else {
                p.low(1, x, 7, -2, w, 1, 4, 0.5F);
            }
            if (left && is(s, "medic police")) p.up(1, x, 1, -2, w, 2, 4, 0.55F);
        } else {
            p.cube(p.bit(false, false, PLAIN), 40, 0, -2, 0, -2, 4, 6, 4, 0.3F);
            p.cube(p.bit(true, false, PLAIN), 40, 6, -2, 6, -2, 4, 6, 4, 0.29F);
            // boots with a toe and a sole
            p.low(0, -2, 9, -2, 4, 3, 4, 0.55F);
            p.low(0, -2, 10, -3, 4, 2, 1, 0.45F);
            p.low(1, -2, 11, -3, 4, 1, 5, 0.55F);
            if (is(s, "knight astronaut camo")) p.low(1, -1, 5, -3, 2, 2, 1, 0.1F);
            if (is(s, "camo police pirate firefighter")) {
                p.up(0, slot == Cosmetics.LLEG ? 1.6F : -2.6F, 2, -1, 1, 3, 2, 0.2F);
            }
        }
    }

    private static void accessory(Piece p, String key) {
        switch (key) {
            case "horns":
                for (int side = -1; side <= 1; side += 2) {
                    p.box(1, side * 3F - 1.5F, -9F, -2.5F, 3, 1, 3);
                    p.box(0, side * 3.5F - 1F, -11F, -2F, 2, 2, 2);
                    p.box(0, side * 4.5F - 1F, -13F, -1.8F, 2, 2, 2);
                    p.box(2, side * 4.5F - 0.5F, -15F, -1.3F, 1, 2, 1);
                }
                break;
            case "mask":
                p.box(0, -4F, -8F, -5F, 8, 8, 1);
                p.box(2, -3F, -5F, -5.3F, 2, 2, 1);
                p.box(2, 1F, -5F, -5.3F, 2, 2, 1);
                p.box(1, -0.5F, -8F, -5.3F, 1, 2, 1);
                p.box(1, -3F, -2F, -5.3F, 6, 1, 1);
                for (int i = -2; i <= 2; i += 2) p.box(2, i - 0.5F, -1.5F, -5.4F, 1, 1, 1);
                p.box(2, -4.5F, -5F, -4F, 1, 1, 8);
                p.box(2, 3.5F, -5F, -4F, 1, 1, 8);
                p.box(2, -4F, -5F, 3.5F, 8, 1, 1);
                break;
            case "backpack":
                p.box(0, -3.5F, 1F, 2.4F, 7, 9, 3);
                p.box(1, -2.5F, 6F, 5.4F, 5, 3, 1);
                p.box(1, -3.5F, 1F, 2.6F, 7, 2, 3);
                p.box(2, -4F, -1F, 2.8F, 8, 2, 2);
                p.box(1, -3F, 0F, -3F, 1, 7, 1);
                p.box(1, 2F, 0F, -3F, 1, 7, 1);
                p.box(2, -4.5F, 6F, 3F, 1, 3, 2);
                p.box(2, 3.5F, 6F, 3F, 1, 3, 2);
                break;
            case "headlamp":
                p.box(1, -4.5F, -7.5F, -4.5F, 9, 1, 9);
                p.box(1, -0.5F, -9F, -4F, 1, 1, 8);
                p.box(0, -2F, -8.5F, -5.5F, 4, 3, 1);
                p.glow(2, -1F, -8F, -6F, 2, 2, 1);
                break;
            case "cap":
                p.box(0, -4.5F, -9F, -4.5F, 9, 2, 9);
                p.box(0, -3.5F, -10F, -3.5F, 7, 1, 7);
                p.box(1, -4F, -7.5F, -7.5F, 8, 1, 3);
                p.box(1, -0.5F, -10.5F, -0.5F, 1, 1, 1);
                p.box(2, -1.5F, -9F, -5F, 3, 2, 1);
                break;
            case "crown":
                p.box(0, -4.5F, -10F, -4.5F, 9, 2, 1);
                p.box(0, -4.5F, -10F, 3.5F, 9, 2, 1);
                p.box(0, -4.5F, -10F, -3.5F, 1, 2, 7);
                p.box(0, 3.5F, -10F, -3.5F, 1, 2, 7);
                p.box(1, -3.5F, -9.5F, -3.5F, 7, 1, 7);
                for (int i = -1; i <= 1; i++) {
                    float x = i * 3.5F - 0.5F;
                    p.box(0, x, i == 0 ? -13F : -12F, -4.5F, 1, i == 0 ? 3 : 2, 1);
                    p.box(0, x, -12F, 3.5F, 1, 2, 1);
                }
                p.box(0, -4.5F, -11F, -0.5F, 1, 1, 1);
                p.box(0, 3.5F, -11F, -0.5F, 1, 1, 1);
                p.glow(2, -0.5F, -9.5F, -5F, 1, 1, 1);
                p.glow(2, -3F, -9.5F, -4.8F, 1, 1, 1);
                p.glow(2, 2F, -9.5F, -4.8F, 1, 1, 1);
                break;
            case "glasses":
                for (int side = -1; side <= 1; side += 2) {
                    p.box(2, side * 2.5F - 1F, -5F, -4.6F, 2, 2, 1);
                    p.box(0, side * 2.5F - 1.5F, -5.6F, -4.8F, 3, 1, 1);
                    p.box(0, side * 2.5F - 1.5F, -3.2F, -4.8F, 3, 1, 1);
                    p.box(0, side * 4.1F - 0.5F, -5F, -4.6F, 1, 1, 7);
                }
                p.box(0, -1F, -5F, -4.8F, 2, 1, 1);
                break;
            case "wings":
                for (int side = -1; side <= 1; side += 2) {
                    Bit wing = p.bit(false, false, side > 0 ? WING_LEFT : WING_RIGHT);
                    for (int i = 0; i < 5; i++) {
                        float x = side * (2.5F + i * 2.6F) - 1.5F;
                        p.to(wing, 0, x, -2F - i * 1.2F, 2.8F, 3, 2, 1);
                        p.to(wing, 1, x, -0.2F - i * 1.2F, 3.1F, 3, 10 - i, 1);
                        p.to(wing, 2, x + 1F, 9.8F - i * 2.2F, 3.1F, 1, 2, 1);
                    }
                }
                break;
            case "tophat":
                p.box(0, -4F, -15.5F, -4F, 8, 7, 8);
                p.box(0, -5.5F, -8.8F, -5.5F, 11, 1, 11);
                p.box(1, -4.5F, -10.7F, -4.5F, 9, 2, 9);
                p.box(2, -1F, -11F, -5F, 2, 3, 1);
                break;
            case "halo": {
                Bit ring = p.bit(false, true, HALO);
                p.to(ring, 0, -3F, -12.5F, -5F, 6, 1, 2);
                p.to(ring, 0, -3F, -12.5F, 3F, 6, 1, 2);
                p.to(ring, 0, -5F, -12.5F, -3F, 2, 1, 6);
                p.to(ring, 0, 3F, -12.5F, -3F, 2, 1, 6);
                for (int i = -1; i <= 1; i += 2) {
                    for (int j = -1; j <= 1; j += 2) p.to(ring, 1, i * 3.5F - 0.5F, -12.5F, j * 3.5F - 0.5F, 1, 1, 1);
                }
                break;
            }
            case "catears":
                p.box(2, -4.5F, -8.6F, -1.5F, 9, 1, 2);
                for (int side = -1; side <= 1; side += 2) {
                    p.box(0, side * 3F - 1.5F, -10F, -1.5F, 3, 2, 2);
                    p.box(0, side * 3.25F - 1F, -11F, -1.5F, 2, 1, 2);
                    p.box(0, side * 3.5F - 0.5F, -12F, -1.5F, 1, 1, 2);
                    p.box(1, side * 3F - 0.5F, -10F, -1.9F, 1, 2, 1);
                }
                break;
            case "bunnyears":
                p.box(2, -4.5F, -8.6F, -1F, 9, 1, 2);
                for (int side = -1; side <= 1; side += 2) {
                    p.box(0, side * 2F - 1F, -15F, -0.5F, 2, 7, 1);
                    p.box(0, side * 2.7F - 1F, -17F, -0.5F, 2, 2, 1);
                    p.box(1, side * 2F - 0.5F, -14F, -0.9F, 1, 5, 1);
                }
                break;
            case "helmet":
                p.box(0, -4.5F, -9F, -4.5F, 9, 2, 9);
                p.box(0, -3.5F, -10F, -3.5F, 7, 1, 7);
                p.box(0, -4.5F, -7F, 1.5F, 9, 4, 3);
                p.box(0, -4.6F, -7F, -3F, 1, 3, 5);
                p.box(0, 3.6F, -7F, -3F, 1, 3, 5);
                p.box(1, -0.5F, -10.6F, -4.6F, 1, 2, 9);
                p.box(1, -4F, -8.5F, -5F, 8, 1, 1);
                p.box(2, -3.5F, -9F, -5.4F, 3, 2, 1);
                p.box(2, 0.5F, -9F, -5.4F, 3, 2, 1);
                p.box(1, -4.4F, -3F, -2F, 1, 3, 1);
                p.box(1, 3.4F, -3F, -2F, 1, 3, 1);
                p.box(1, -4F, -0.4F, -2.5F, 8, 1, 1);
                break;
            case "headphones":
                p.box(0, -4.5F, -9.5F, -1F, 9, 1, 2);
                p.box(0, -5F, -9F, -1F, 1, 4, 2);
                p.box(0, 4F, -9F, -1F, 1, 4, 2);
                for (int side = -1; side <= 1; side += 2) {
                    p.box(1, side * 5F - 1F, -6F, -2F, 2, 4, 4);
                    p.glow(2, side * 6.2F - 0.5F, -5F, -1F, 1, 2, 2);
                }
                break;
            case "santa":
                p.box(1, -4.5F, -9F, -4.5F, 9, 2, 9);
                p.box(0, -4F, -11F, -4F, 8, 2, 8);
                p.box(0, -3F, -13F, -2.5F, 6, 2, 6);
                p.box(0, -1F, -14F, 0.5F, 4, 2, 4);
                p.box(0, 2F, -13F, 3F, 2, 3, 2);
                p.box(1, 1.5F, -10.5F, 3F, 3, 3, 3);
                break;
            case "witch":
                p.box(0, -6.5F, -8.5F, -6.5F, 13, 1, 13);
                p.box(0, -3.5F, -11.5F, -3.5F, 7, 3, 7);
                p.box(0, -2.5F, -14.5F, -2F, 5, 3, 5);
                p.box(0, -1.5F, -16.5F, 0F, 3, 2, 3);
                p.box(0, -0.5F, -17.5F, 2.5F, 1, 2, 2);
                p.box(1, -4F, -10F, -4F, 8, 1, 8);
                p.box(2, -1.5F, -10.5F, -4.6F, 3, 2, 1);
                break;
            case "antlers":
                for (int side = -1; side <= 1; side += 2) {
                    p.box(1, side * 2.5F - 1F, -9F, -1F, 2, 1, 2);
                    p.box(0, side * 3F - 0.5F, -13F, -0.5F, 1, 5, 1);
                    p.box(0, side * 4F - 1F, -13F, -0.5F, 2, 1, 1);
                    p.box(0, side * 5F - 0.5F, -16F, -0.5F, 1, 4, 1);
                    p.box(2, side * 6F - 0.5F, -12F, -0.5F, 1, 1, 1);
                    p.box(2, side * 6F - 0.5F, -15F, -0.5F, 1, 1, 1);
                    p.box(0, side * 2F - 0.5F, -15F, -0.5F, 1, 3, 1);
                }
                break;
            case "chef":
                p.box(1, -4F, -10F, -4F, 8, 2, 8);
                p.box(0, -3.5F, -13F, -3.5F, 7, 3, 7);
                p.box(0, -5F, -16F, -5F, 10, 3, 10);
                p.box(0, -3.5F, -17F, -3.5F, 7, 1, 7);
                break;
            case "respirator":
                p.box(0, -3F, -3.5F, -5.2F, 6, 3, 1);
                p.box(1, -1F, -3.2F, -6F, 2, 2, 1);
                for (int side = -1; side <= 1; side += 2) {
                    p.box(1, side * 3F - 1F, -3F, -5.8F, 2, 2, 2);
                    p.box(2, side * 3F - 0.5F, -2.5F, -6.3F, 1, 1, 1);
                    p.box(2, side * 4.3F - 0.5F, -4F, -4F, 1, 1, 8);
                }
                break;
            case "eyepatch":
                p.box(0, 1F, -5.5F, -4.7F, 3, 3, 1);
                p.box(1, 2F, -4.5F, -5F, 1, 1, 1);
                p.box(0, -4.5F, -6F, -4.5F, 9, 1, 1);
                p.box(0, -4.5F, -6F, 3.5F, 9, 1, 1);
                p.box(0, -4.5F, -6F, -3.5F, 1, 1, 7);
                p.box(0, 3.5F, -6F, -3.5F, 1, 1, 7);
                break;
            case "mustache":
                p.box(0, -2.5F, -3F, -4.7F, 5, 1, 1);
                for (int side = -1; side <= 1; side += 2) {
                    p.box(0, side * 3F - 0.5F, -2.7F, -4.6F, 1, 2, 1);
                    p.box(0, side * 3.8F - 0.5F, -3.5F, -4.5F, 1, 1, 1);
                }
                break;
            case "bandana":
                p.box(0, -4.5F, -4F, -4.6F, 9, 2, 1);
                p.box(0, -3.5F, -2F, -4.6F, 7, 1, 1);
                p.box(0, -2.5F, -1F, -4.6F, 5, 1, 1);
                p.box(0, -1F, 0F, -4.6F, 2, 2, 1);
                p.box(1, -4.5F, -4F, -3.6F, 1, 1, 8);
                p.box(1, 3.5F, -4F, -3.6F, 1, 1, 8);
                p.box(1, -1F, -4.5F, 4.2F, 2, 3, 1);
                p.box(2, -2F, -3F, -4.9F, 1, 1, 1);
                p.box(2, 1F, -3F, -4.9F, 1, 1, 1);
                break;
            case "goggles":
                p.box(1, -4.5F, -7F, -4.5F, 9, 1, 9);
                for (int side = -1; side <= 1; side += 2) {
                    p.box(0, side * 2.2F - 2F, -8F, -5.4F, 4, 3, 1);
                    p.glow(2, side * 2.2F - 1F, -7.5F, -5.8F, 2, 2, 1);
                }
                break;
            case "cape":
                p.box(1, -5F, -0.5F, -2.5F, 10, 1, 5);
                p.box(0, -4.5F, 0F, 2.4F, 9, 8, 1);
                p.low(0, -5F, 8F, 2.8F, 10, 8, 1, 0);
                p.low(1, -5F, 16F, 2.8F, 10, 1, 1, 0.05F);
                p.box(2, -4F, -0.8F, -3F, 2, 2, 1);
                p.box(2, 2F, -0.8F, -3F, 2, 2, 1);
                break;
            case "quiver":
                p.box(0, 0F, 1F, 2.4F, 4, 10, 3);
                p.box(1, -0.2F, 2F, 2.3F, 4, 1, 3);
                p.box(1, -0.2F, 8F, 2.3F, 4, 1, 3);
                for (int i = 0; i < 3; i++) {
                    p.box(1, 0.4F + i * 1.2F, -3F + i % 2, 3.3F, 1, 4, 1);
                    p.box(2, 0.4F + i * 1.2F, -5F + i % 2, 3.3F, 1, 2, 1);
                }
                for (int i = 0; i < 6; i++) p.box(1, -3.5F + i * 1.3F, 8F - i * 1.6F, -3F, 1, 2, 1);
                break;
            case "jetpack":
                p.box(1, -2F, 1F, 2.4F, 4, 8, 2);
                for (int side = -1; side <= 1; side += 2) {
                    p.box(0, side * 3F - 1.5F, 0F, 2.5F, 3, 10, 3);
                    p.box(1, side * 3F - 1F, -1.5F, 3F, 2, 2, 2);
                    p.box(1, side * 3F - 1F, 10F, 3F, 2, 2, 2);
                    p.glow(2, side * 3F - 0.5F, 12F, 3.5F, 1, 3, 1);
                }
                break;
            case "shield":
                p.box(1, -4.5F, 0F, 2.5F, 9, 8, 1);
                p.box(1, -3.5F, 8F, 2.5F, 7, 2, 1);
                p.box(1, -2F, 10F, 2.5F, 4, 2, 1);
                p.box(0, -3.5F, 1F, 3.2F, 7, 7, 1);
                p.box(0, -2F, 8F, 3.2F, 4, 2, 1);
                p.box(2, -0.5F, 2F, 3.8F, 1, 7, 1);
                p.box(2, -2.5F, 3.5F, 3.8F, 5, 1, 1);
                break;
            case "guitar":
                p.box(0, -1F, 6F, 2.5F, 6, 6, 2);
                p.box(0, -2F, 9F, 2.5F, 8, 4, 2);
                p.box(2, 1F, 8F, 4F, 2, 2, 1);
                for (int i = 0; i < 6; i++) p.box(1, 0.5F - i * 0.9F, 5F - i * 1.5F, 3F, 2, 2, 1);
                p.box(2, -5.5F, -5F, 2.8F, 3, 2, 1);
                break;
            default:
                break;
        }
    }
}
