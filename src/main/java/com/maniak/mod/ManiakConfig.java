package com.maniak.mod;

import net.minecraftforge.common.config.Config;

/** config/maniak.cfg */
@Config(modid = ManiakMod.ID)
public class ManiakConfig {
    public static int generatorSeconds = 20;
    public static int computerSeconds = 15;
    @Config.Comment("Fuel a generator needs before it can be repaired, percent")
    public static int generatorFuelNeeded = 100;
    public static double boostMultiplier = 2.0;
    public static int boostSeconds = 15;
    public static int lives = 3;
    public static int bleedOutSeconds = 60;
    public static int reviveSeconds = 3;
    public static int stunSeconds = 4;
    public static int phaseCooldownSeconds = 20;
    public static int screamCooldownSeconds = 45;
    public static int reaperCooldownSeconds = 10;
    @Config.Comment("The maniac gets faster with wins, up to maxUpgradeLevel")
    public static int maxUpgradeLevel = 5;
    public static double maniacSpeedPerWin = 0.04;
    @Config.Comment("How many times a survivor can be knocked down; the next time is death")
    public static int knockdowns = 2;
    @Config.Comment("Coins received for one exchanged win")
    public static int coinsPerWin = 10;
    public static int accessoryCaseCoins = 20;
    public static int clothingCaseCoins = 10;
    @Config.Comment("Coins returned when a case gives something already owned")
    public static int duplicateCoins = 10;
    public static int accessoryCoins = 30;
    public static int clothingCoins = 20;
    public static int upgradeCoins = 10;
    public static boolean spectatorOnDeath = true;
    @Config.Comment("How long a survivor survives on a hook")
    public static int hookSeconds = 60;
    public static int hookEscapePercent = 15;
    public static int chainsawCooldownSeconds = 20;
    public static int trapCooldownSeconds = 25;
    public static int trapLimit = 3;
}
