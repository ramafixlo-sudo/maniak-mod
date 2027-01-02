package com.maniak.mod;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.Loader;

import java.lang.reflect.Method;

/** Asks the Metamorph mod whether a player is morphed, without depending on it. */
public class Morphs {
    private static Method get, isMorphed;
    private static boolean failed;

    private static Method current, height;
    private static boolean eyeFailed;

    /** Where the head of the morph is, or 0 when the player is not morphed. */
    public static float eye(EntityPlayer player) {
        if (eyeFailed || !isMorphed(player)) return 0;
        try {
            Object morphing = get.invoke(null, player);
            if (current == null) {
                current = Class.forName("mchorse.metamorph.capabilities.morphing.IMorphing").getMethod("getCurrentMorph");
                height = Class.forName("mchorse.metamorph.api.morphs.AbstractMorph")
                        .getMethod("getHeight", EntityLivingBase.class);
            }
            float tall = (Float) height.invoke(current.invoke(morphing), player);
            return tall <= 0.2F ? 0 : Math.min(tall * 0.9F, tall - 0.1F);
        } catch (Exception e) {
            eyeFailed = true;
            e.printStackTrace();
            return 0;
        }
    }

    public static boolean isMorphed(EntityPlayer player) {
        if (failed || !Loader.isModLoaded("metamorph")) return false;
        try {
            if (get == null) {
                get = Class.forName("mchorse.metamorph.capabilities.morphing.Morphing")
                        .getMethod("get", EntityPlayer.class);
                isMorphed = Class.forName("mchorse.metamorph.capabilities.morphing.IMorphing")
                        .getMethod("isMorphed");
            }
            Object morphing = get.invoke(null, player);
            return morphing != null && (Boolean) isMorphed.invoke(morphing);
        } catch (Exception e) {
            failed = true;
            e.printStackTrace();
            return false;
        }
    }
}
