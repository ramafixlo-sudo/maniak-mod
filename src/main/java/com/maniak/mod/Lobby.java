package com.maniak.mod;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;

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

    public static void clear() {
        open = false;
        maniac = "";
        ready.clear();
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
        if (!open || !admin(by)) return;
        List<String> names = names(by.mcServer);
        if (index < 0) index = new Random().nextInt(names.size());
        if (index >= names.size()) return;
        maniac = names.get(index);
        broadcast(by.mcServer);
        tryStart(by.mcServer);
    }

    public static void ready(EntityPlayerMP p) {
        if (!open) return;
        if (!ready.remove(p.getName())) ready.add(p.getName());
        broadcast(p.mcServer);
        tryStart(p.mcServer);
    }

    private static void tryStart(MinecraftServer server) {
        List<String> names = names(server);
        if (names.isEmpty() || !ready.containsAll(names) || !names.contains(maniac)) return;
        if (!GameEvents.startRound(server, maniac)) {
            ready.clear();
            broadcast(server);
            return;
        }
        clear();
        broadcast(server);
    }

    private static PacketLobby packet(MinecraftServer server, boolean show) {
        PacketLobby packet = new PacketLobby();
        packet.open = open;
        packet.show = show;
        packet.maniac = maniac;
        for (String name : names(server)) {
            packet.names.add(name);
            packet.ready.add(ready.contains(name));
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
    }
}
