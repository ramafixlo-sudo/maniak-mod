package com.maniak.mod;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;

/**
 * The chainsaw as the maniac carries it: blade towards -z, a rear handle for the low hand and a
 * hoop on top for the other one. Drawn from the Collector's texture, which every maniac shares.
 */
public class ChainsawModel {
    static ModelRenderer build(ModelBase model) {
        ModelRenderer saw = new ModelRenderer(model);
        saw.setTextureSize(128, 128);
        // engine block with cover, tank, exhaust and starter
        box(saw, 0, 96, -2.5F, -2, -4, 5, 6, 7);
        box(saw, 64, 64, -2, -3, -3, 4, 1, 5);
        box(saw, 64, 64, -3, -1, -2, 1, 4, 4);
        box(saw, 0, 80, 2.5F, -1, -3, 1, 3, 3);
        box(saw, 104, 64, -3.3F, 0, -1, 1, 2, 2);
        // rear handle: a closed D grip
        box(saw, 64, 64, -1, -2, 3, 2, 1, 5);
        box(saw, 64, 64, -1, 1, 3, 2, 1, 5);
        box(saw, 64, 64, -1, -2, 7, 2, 4, 1);
        // front hoop handle
        box(saw, 64, 64, -3.5F, -7, -2, 1, 6, 1);
        box(saw, 64, 64, 2.5F, -7, -2, 1, 6, 1);
        box(saw, 64, 64, -3.5F, -7.5F, -2, 7, 1, 1);
        box(saw, 0, 80, -3, -5, -4.5F, 6, 4, 1); // hand guard
        // guide bar with a rounded nose and teeth all round
        box(saw, 48, 96, -0.5F, -0.5F, -20, 1, 4, 16);
        box(saw, 48, 96, -0.5F, 0.5F, -21, 1, 2, 1);
        for (int i = 0; i < 8; i++) {
            box(saw, 0, 80, -0.6F, -1.4F, -19.5F + i * 2, 1, 1, 1);
            box(saw, 0, 80, -0.6F, 3.4F, -18.5F + i * 2, 1, 1, 1);
        }
        box(saw, 0, 80, -0.6F, 1, -21.8F, 1, 1, 1);
        return saw;
    }

    private static void box(ModelRenderer r, int u, int v, float x, float y, float z, int w, int h, int d) {
        r.setTextureOffset(u, v).addBox(x, y, z, w, h, d);
    }
}
