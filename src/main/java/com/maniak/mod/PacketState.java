package com.maniak.mod;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.List;

/** Server -> client: everything the HUD needs. */
public class PacketState implements IMessage {
    public static class Entry {
        public String name;
        public int team, lives, downs;
        public int[] worn = new int[Cosmetics.SLOTS];
        public boolean dead, downed, crawl, morphed;
        public int skin;
        public int capture; // Capture.FREE, SACK, HOOK or CARRIER
    }

    public int genDone, genTotal, pcDone, pcTotal, lives, stamina, downSeconds;
    public float work = -1;
    public long[] owned = new long[2];
    public int hookSeconds;
    public int balance, downs, myWins;
    public int code = -1, heliPhase, heliSeconds;
    public int[] upgrades = new int[3];
    public boolean computer, playing, exhausted, frozen, tasks;
    public List<Entry> players = new ArrayList<Entry>();
    /** "name\nscore" */
    public List<String> wins = new ArrayList<String>();

    public Entry entry(String name) {
        for (Entry e : players) if (e.name.equals(name)) return e;
        return null;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(genDone);
        buf.writeInt(genTotal);
        buf.writeInt(pcDone);
        buf.writeInt(pcTotal);
        buf.writeInt(lives);
        buf.writeInt(stamina);
        buf.writeInt(downSeconds);
        buf.writeFloat(work);
        buf.writeLong(owned[0]);
        buf.writeLong(owned[1]);
        buf.writeInt(hookSeconds);
        buf.writeInt(balance);
        buf.writeInt(code);
        buf.writeInt(heliPhase);
        buf.writeInt(heliSeconds);
        buf.writeInt(myWins);
        buf.writeInt(downs);
        for (int u : upgrades) buf.writeInt(u);
        buf.writeBoolean(computer);
        buf.writeBoolean(playing);
        buf.writeBoolean(exhausted);
        buf.writeBoolean(frozen);
        buf.writeBoolean(tasks);
        buf.writeInt(players.size());
        for (Entry e : players) {
            ByteBufUtils.writeUTF8String(buf, e.name);
            buf.writeInt(e.team);
            buf.writeByte(e.skin);
            buf.writeInt(e.lives);
            buf.writeInt(e.downs);
            for (int id : e.worn) buf.writeInt(id);
            buf.writeBoolean(e.dead);
            buf.writeBoolean(e.downed);
            buf.writeByte(e.capture);
            buf.writeBoolean(e.crawl);
            buf.writeBoolean(e.morphed);
        }
        buf.writeInt(wins.size());
        for (String w : wins) ByteBufUtils.writeUTF8String(buf, w);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        genDone = buf.readInt();
        genTotal = buf.readInt();
        pcDone = buf.readInt();
        pcTotal = buf.readInt();
        lives = buf.readInt();
        stamina = buf.readInt();
        downSeconds = buf.readInt();
        work = buf.readFloat();
        owned[0] = buf.readLong();
        owned[1] = buf.readLong();
        hookSeconds = buf.readInt();
        balance = buf.readInt();
        code = buf.readInt();
        heliPhase = buf.readInt();
        heliSeconds = buf.readInt();
        myWins = buf.readInt();
        downs = buf.readInt();
        for (int i = 0; i < upgrades.length; i++) upgrades[i] = buf.readInt();
        computer = buf.readBoolean();
        playing = buf.readBoolean();
        exhausted = buf.readBoolean();
        frozen = buf.readBoolean();
        tasks = buf.readBoolean();
        for (int i = buf.readInt(); i > 0; i--) {
            Entry e = new Entry();
            e.name = ByteBufUtils.readUTF8String(buf);
            e.team = buf.readInt();
            e.skin = buf.readByte();
            e.lives = buf.readInt();
            e.downs = buf.readInt();
            for (int slot = 0; slot < e.worn.length; slot++) e.worn[slot] = buf.readInt();
            e.dead = buf.readBoolean();
            e.downed = buf.readBoolean();
            e.capture = buf.readByte();
            e.crawl = buf.readBoolean();
            e.morphed = buf.readBoolean();
            players.add(e);
        }
        for (int i = buf.readInt(); i > 0; i--) wins.add(ByteBufUtils.readUTF8String(buf));
    }

    public static class Handler implements IMessageHandler<PacketState, IMessage> {
        @Override
        public IMessage onMessage(PacketState message, MessageContext ctx) {
            ManiakMod.proxy.state(message);
            return null;
        }
    }
}
