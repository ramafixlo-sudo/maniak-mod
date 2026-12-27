package com.maniak.mod;

import net.minecraftforge.common.config.Config;

/** config/maniak.cfg */
@Config(modid = ManiakMod.ID)
public class ManiakConfig {
    @Config.Comment("Name of the maniac team (case is ignored)")
    public static String maniacTeam = "Maniak";

    public static int generatorSeconds = 20;
    public static int computerSeconds = 15;

    @Config.Comment("Speed multiplier of toolbox (generators) and hack chip (computers)")
    public static double boostMultiplier = 2.0;

    public static int stunSeconds = 4;
    public static int stunCooldownSeconds = 30;

    @Config.Comment("Dead survivors become spectators until the progress is reset")
    public static boolean spectatorOnDeath = true;
}
