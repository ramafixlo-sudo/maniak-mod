package com.maniak.mod;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.fml.common.Loader;

import java.lang.reflect.Method;

/** Asks the Metamorph mod whether a player is morphed, without depending on it. */
public class Morphs {
    private static Method get, isMorphed;
    private static boolean failed;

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
