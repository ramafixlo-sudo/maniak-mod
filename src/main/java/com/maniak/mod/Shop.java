package com.maniak.mod;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextComponentTranslation;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Server side of the wins shop and the wardrobe. */
public class Shop {
    private static final Random random = new Random();

    /** Spending does not lower the "wins" score, so upgrades stay. */
    public static int balance(EntityPlayerMP p) {
        Scoreboard board = p.world.getScoreboard();
        ScoreObjective o = GameEvents.wins(board);
        if (!board.entityHasObjective(p.getName(), o)) return 0;
        int wins = board.getOrCreateScore(p.getName(), o).getScorePoints();
        return Math.max(0, wins - ManiakData.global().rec(p.getUniqueID()).spent);
    }

    private static boolean denied(EntityPlayerMP p) {
        if (!GameEvents.isManiac(p)) return false;
        p.sendStatusMessage(new TextComponentTranslation("maniak.msg.survivoronly"), true);
        return true;
    }

    public static void buy(EntityPlayerMP p, boolean clothing) {
        if (denied(p)) return;
        int price = clothing ? ManiakConfig.clothingCasePrice : ManiakConfig.accessoryCasePrice;
        if (balance(p) < price) {
            p.sendStatusMessage(new TextComponentTranslation("maniak.msg.nowins"), true);
            return;
        }
        List<Integer> pool = new ArrayList<Integer>();
        for (int i = 0; i < Cosmetics.ALL.size(); i++) {
            if (Cosmetics.ALL.get(i).clothing == clothing) pool.add(i);
        }
        int id = pool.get(random.nextInt(pool.size()));
        ManiakData data = ManiakData.global();
        ManiakData.Rec rec = data.rec(p.getUniqueID());
        boolean duplicate = (rec.owned & (1L << id)) != 0;
        rec.spent += price - (duplicate ? Math.min(price, ManiakConfig.duplicateRefund) : 0);
        rec.owned |= 1L << id;
        data.markDirty();
        ManiakMod.net.sendTo(new PacketEffect(PacketEffect.CASE, id, duplicate ? 1 : 0, clothing ? 1 : 0, 0), p);
        p.world.playSound(null, p.getPosition(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.5F, 1.5F);
    }

    /** Buys one chosen piece. */
    public static void buyItem(EntityPlayerMP p, int id) {
        if (denied(p) || id < 0 || id >= Cosmetics.ALL.size()) return;
        ManiakData data = ManiakData.global();
        ManiakData.Rec rec = data.rec(p.getUniqueID());
        if ((rec.owned & (1L << id)) != 0) return;
        int price = Cosmetics.ALL.get(id).clothing ? ManiakConfig.clothingPrice : ManiakConfig.accessoryPrice;
        if (!pay(p, rec, price)) return;
        rec.owned |= 1L << id;
        data.markDirty();
        GameEvents.send(p, -1, false);
    }

    /** 0 medic, 1 engineer, 2 runner; levels 0..10. */
    public static void upgrade(EntityPlayerMP p, int which) {
        if (denied(p) || which < 0 || which > 2) return;
        ManiakData data = ManiakData.global();
        ManiakData.Rec rec = data.rec(p.getUniqueID());
        if (rec.upgrades[which] >= 10 || !pay(p, rec, ManiakConfig.upgradePrice)) return;
        rec.upgrades[which]++;
        data.markDirty();
        GameEvents.send(p, -1, false);
    }

    private static boolean pay(EntityPlayerMP p, ManiakData.Rec rec, int price) {
        if (balance(p) < price) {
            p.sendStatusMessage(new TextComponentTranslation("maniak.msg.nowins"), true);
            return false;
        }
        rec.spent += price;
        p.world.playSound(null, p.getPosition(), SoundEvents.ENTITY_PLAYER_LEVELUP, SoundCategory.PLAYERS, 0.5F, 1.5F);
        return true;
    }

    /** Puts an owned piece on, or takes it off if already worn. */
    public static void equip(EntityPlayerMP p, int id) {
        if (denied(p) || id < 0 || id >= Cosmetics.ALL.size()) return;
        ManiakData data = ManiakData.global();
        ManiakData.Rec rec = data.rec(p.getUniqueID());
        if ((rec.owned & (1L << id)) == 0) return;
        int slot = Cosmetics.ALL.get(id).slot;
        rec.worn[slot] = rec.worn[slot] == id + 1 ? 0 : id + 1;
        data.markDirty();
        GameEvents.send(p, -1, false);
    }
}
