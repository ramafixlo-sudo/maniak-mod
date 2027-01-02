package com.maniak.mod;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.network.play.server.SPacketTitle;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** One round from the lobby to the results: who escaped, who died, and the tidy-up afterwards. */
public class Round {
    private static final int PLAYING = 0, ESCAPED = 1, DEAD = 2;
    private static final Map<UUID, Integer> survivors = new LinkedHashMap<UUID, Integer>();
    private static UUID maniac;
    private static boolean active;
    private static int ending;

    public static boolean active() {
        return active;
    }

    public static void cancel() {
        active = false;
        ending = 0;
        survivors.clear();
    }

    public static void start(EntityPlayerMP killer, List<EntityPlayerMP> others) {
        cancel();
        maniac = killer.getUniqueID();
        for (EntityPlayerMP p : others) survivors.put(p.getUniqueID(), PLAYING);
        // a round with nobody to hunt never ends by itself
        active = !others.isEmpty();
    }

    private static void title(EntityPlayerMP p, TextFormatting color, String key, String sub, Object... args) {
        TextComponentTranslation big = new TextComponentTranslation(key);
        big.getStyle().setColor(color).setBold(true);
        p.connection.sendPacket(new SPacketTitle(10, 100, 20));
        p.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.SUBTITLE, new TextComponentTranslation(sub, args)));
        p.connection.sendPacket(new SPacketTitle(SPacketTitle.Type.TITLE, big));
    }

    private static void sound(EntityPlayerMP p, boolean good) {
        p.world.playSound(null, p.getPosition(), good ? SoundEvents.ENTITY_PLAYER_LEVELUP : SoundEvents.ENTITY_WITHER_DEATH,
                SoundCategory.PLAYERS, 0.8F, 1F);
    }

    private static void win(EntityPlayerMP p) {
        Scoreboard board = p.world.getScoreboard();
        board.getOrCreateScore(p.getName(), GameEvents.wins(board)).increaseScore(1);
    }

    /** Through the gate or away in the helicopter. */
    public static void escaped(EntityPlayerMP p) {
        Integer state = survivors.get(p.getUniqueID());
        if (!active || state == null || state != PLAYING) return;
        survivors.put(p.getUniqueID(), ESCAPED);
        win(p);
        p.world.getScoreboard().addPlayerToTeam(p.getName(), GameEvents.WINNERS);
        p.dismountRidingEntity();
        p.setGameType(GameType.SPECTATOR);
        title(p, TextFormatting.GREEN, "maniak.title.win", "maniak.title.escaped");
        sound(p, true);
        for (EntityPlayerMP other : p.mcServer.getPlayerList().getPlayers()) {
            other.sendMessage(new TextComponentTranslation("maniak.msg.escaped", p.getName()));
        }
    }

    public static void died(EntityPlayerMP p) {
        Integer state = survivors.get(p.getUniqueID());
        if (!active || state == null || state != PLAYING) return;
        survivors.put(p.getUniqueID(), DEAD);
        p.setGameType(GameType.SPECTATOR);
        title(p, TextFormatting.RED, "maniak.title.lose", "maniak.title.died");
        sound(p, false);
    }

    public static void tick(MinecraftServer server) {
        if (!active) return;
        if (ending > 0) {
            if (--ending == 0) finish(server);
            return;
        }
        EntityPlayerMP killer = server.getPlayerList().getPlayerByUUID(maniac);
        int escaped = 0, left = 0;
        for (Map.Entry<UUID, Integer> e : survivors.entrySet()) {
            if (e.getValue() == ESCAPED) escaped++;
            if (e.getValue() != PLAYING) continue;
            // leaving the server counts as not escaping
            if (server.getPlayerList().getPlayerByUUID(e.getKey()) == null) e.setValue(DEAD);
            else left++;
        }
        if (killer != null && left > 0) return;
        ending = 160;
        if (killer == null) return;
        int all = survivors.size();
        Object[] score = {escaped, all};
        if (escaped * 2 > all) {
            title(killer, TextFormatting.RED, "maniak.title.lose", "maniak.title.score", score);
            sound(killer, false);
        } else if (escaped * 2 == all) {
            title(killer, TextFormatting.YELLOW, "maniak.title.draw", "maniak.title.score", score);
        } else {
            win(killer);
            title(killer, TextFormatting.GREEN, "maniak.title.win", "maniak.title.score", score);
            sound(killer, true);
        }
    }

    /** Everybody leaves the teams, empties the pockets and goes back to the neutral spawn. */
    private static void finish(MinecraftServer server) {
        cancel();
        Capture.clear();
        BlockTrap.clear(server);
        EntityHeli.remove(server);
        WorldServer world = server.getWorld(0);
        ManiakData data = ManiakData.get(world);
        List<BlockPos> spots = new ArrayList<BlockPos>(data.neutral);
        Random random = new Random();
        Scoreboard board = world.getScoreboard();
        for (EntityPlayerMP p : new ArrayList<EntityPlayerMP>(server.getPlayerList().getPlayers())) {
            if (board.getPlayersTeam(p.getName()) != null) board.removePlayerFromTeams(p.getName());
            if (p.isSpectator()) p.setSpectatingEntity(p);
            p.dismountRidingEntity();
            if (p.dimension != 0) p.changeDimension(0);
            // creative admins keep their building things
            if (!p.isCreative()) {
                p.setGameType(GameType.SURVIVAL);
                p.inventory.clear();
                p.inventoryContainer.detectAndSendChanges();
            }
            p.clearActivePotions();
            BlockPos pos = spots.isEmpty() ? world.getSpawnPoint() : spots.get(random.nextInt(spots.size()));
            p.setPositionAndUpdate(pos.getX() + 0.5, pos.getY() + (spots.isEmpty() ? 0 : 1.05), pos.getZ() + 0.5);
        }
        GameEvents.reviveAll(server);
    }

    /** A finished player looks through the eyes of the next one still in the game. */
    public static void spectate(EntityPlayerMP p) {
        if (!p.isSpectator() || !active) return;
        List<EntityPlayerMP> targets = new ArrayList<EntityPlayerMP>();
        for (EntityPlayerMP other : p.mcServer.getPlayerList().getPlayers()) {
            Integer state = survivors.get(other.getUniqueID());
            if (other != p && !other.isSpectator() && (other.getUniqueID().equals(maniac) || state != null)) {
                targets.add(other);
            }
        }
        if (targets.isEmpty()) return;
        EntityPlayerMP next = targets.get((targets.indexOf(p.getSpectatingEntity()) + 1) % targets.size());
        p.setSpectatingEntity(next);
        p.sendStatusMessage(new TextComponentTranslation("maniak.msg.spectating", next.getName()), true);
    }
}
