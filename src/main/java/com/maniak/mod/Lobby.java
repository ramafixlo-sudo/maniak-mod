package com.maniak.mod;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** The waiting room before a round: pick the maniac, everybody presses "ready". */
@Mod.EventBusSubscriber(modid = ManiakMod.ID)
public class Lobby {
    private static boolean open;
    private static String maniac = "";
    private static final Set<String> ready = new HashSet<String>();
    private static final Set<String> volunteers = new HashSet<String>();
    /** The roulette is on screen: who it picked and how long it still turns. */
    private static String rolled = "";
    private static int rolling;

    public static void clear() {
        open = false;
        maniac = "";
        ready.clear();
        volunteers.clear();
        rolled = "";
        rolling = 0;
    }

    private static List<String> names(MinecraftServer server) {
        List<String> names = new ArrayList<String>();
        for (EntityPlayerMP p : server.getPlayerList().getPlayers()) names.add(p.getName());
        Collections.sort(names);
        return names;
    }

    private static boolean admin(EntityPlayerMP p) {
        if (p.isCreative() || p.canUseCommand(2, "")) return true;
        p.sendStatusMessage(new TextComponentTranslation("maniak.msg.adminonly"), true);
        return false;
    }

    /** Admin opens the lobby for everyone; anyone may look at it again while it is open. */
    public static void open(EntityPlayerMP by) {
        if (!open) {
            if (!admin(by)) return;
            clear();
            open = true;
        }
        broadcast(by.mcServer);
        ManiakMod.net.sendTo(packet(by.mcServer, true), by);
    }

    public static void cancel(EntityPlayerMP by) {
        if (!open || !admin(by)) return;
        clear();
        broadcast(by.mcServer);
    }

    /** index into the sorted player list, -1 for a random one */
    public static void choose(EntityPlayerMP by, int index) {
        if (!open || rolling > 0 || !admin(by)) return;
        List<String> names = names(by.mcServer);
        if (index < 0) index = new Random().nextInt(names.size());
        if (index >= names.size()) return;
        // a second click on the same name takes the choice back
        maniac = names.get(index).equals(maniac) ? "" : names.get(index);
        broadcast(by.mcServer);
        tryStart(by.mcServer);
    }

    public static void volunteer(EntityPlayerMP p) {
        if (!open || rolling > 0) return;
        if (!volunteers.remove(p.getName())) volunteers.add(p.getName());
        broadcast(p.mcServer);
    }

    public static void ready(EntityPlayerMP p) {
        if (!open || rolling > 0) return;
        if (!ready.remove(p.getName())) ready.add(p.getName());
        broadcast(p.mcServer);
        tryStart(p.mcServer);
    }

    private static void tryStart(MinecraftServer server) {
        List<String> names = names(server);
        if (rolling > 0 || names.isEmpty() || !ready.containsAll(names)) return;
        if (names.contains(maniac)) {
            start(server, maniac);
            return;
        }
        // nobody chosen: draw among the volunteers, or among everybody if there are none
        List<String> pool = new ArrayList<String>(names);
        pool.retainAll(volunteers);
        if (pool.size() == 1) {
            start(server, pool.get(0));
            return;
        }
        if (pool.isEmpty()) pool = names;
        rolled = pool.get(new Random().nextInt(pool.size()));
        rolling = 120;
        PacketLobby packet = packet(server, false);
        packet.roll = rolled;
        packet.names.clear();
        packet.ready.clear();
        packet.wants.clear();
        for (String name : pool) {
            packet.names.add(name);
            packet.ready.add(true);
            packet.wants.add(false);
        }
        for (EntityPlayerMP p : server.getPlayerList().getPlayers()) ManiakMod.net.sendTo(packet, p);
    }

    private static void start(MinecraftServer server, String name) {
        if (!GameEvents.startRound(server, name)) {
            ready.clear();
            broadcast(server);
            return;
        }
        clear();
        broadcast(server);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || rolling <= 0 || --rolling > 0) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (names(server).contains(rolled)) {
            start(server, rolled);
        } else {
            tryStart(server);
        }
    }

    private static PacketLobby packet(MinecraftServer server, boolean show) {
        PacketLobby packet = new PacketLobby();
        packet.open = open;
        packet.show = show;
        packet.maniac = maniac;
        for (String name : names(server)) {
            packet.names.add(name);
            packet.ready.add(ready.contains(name));
            packet.wants.add(volunteers.contains(name));
        }
        return packet;
    }

    private static void broadcast(MinecraftServer server) {
        PacketLobby packet = packet(server, false);
        for (EntityPlayerMP p : server.getPlayerList().getPlayers()) ManiakMod.net.sendTo(packet, p);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (open) broadcast(FMLCommonHandler.instance().getMinecraftServerInstance());
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        ready.remove(e.player.getName());
        volunteers.remove(e.player.getName());
    }
}
