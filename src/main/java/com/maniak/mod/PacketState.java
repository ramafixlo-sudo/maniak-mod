package com.maniak.mod;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.List;

/** Server -> client: progress and player list. */
public class PacketState implements IMessage {
    public static class Entry {
        public final String name;
        public final int color;
        public final boolean alive;

        public Entry(String name, int color, boolean alive) {
            this.name = name;
            this.color = color;
            this.alive = alive;
        }
    }

    public int genDone, genTotal, pcDone, pcTotal;
    public float work = -1;
    public boolean computer;
    public List<Entry> players = new ArrayList<Entry>();

    public PacketState() {
    }

    public PacketState(int genDone, int genTotal, int pcDone, int pcTotal, float work, boolean computer,
                       List<Entry> players) {
        this.genDone = genDone;
        this.genTotal = genTotal;
        this.pcDone = pcDone;
        this.pcTotal = pcTotal;
        this.work = work;
        this.computer = computer;
        this.players = players;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(genDone);
        buf.writeInt(genTotal);
        buf.writeInt(pcDone);
        buf.writeInt(pcTotal);
        buf.writeFloat(work);
        buf.writeBoolean(computer);
        buf.writeInt(players.size());
        for (Entry e : players) {
            ByteBufUtils.writeUTF8String(buf, e.name);
            buf.writeInt(e.color);
            buf.writeBoolean(e.alive);
        }
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        genDone = buf.readInt();
        genTotal = buf.readInt();
        pcDone = buf.readInt();
        pcTotal = buf.readInt();
        work = buf.readFloat();
        computer = buf.readBoolean();
        int n = buf.readInt();
        for (int i = 0; i < n; i++) {
            players.add(new Entry(ByteBufUtils.readUTF8String(buf), buf.readInt(), buf.readBoolean()));
        }
    }

    public static class Handler implements IMessageHandler<PacketState, IMessage> {
        @Override
        public IMessage onMessage(PacketState message, MessageContext ctx) {
            ManiakMod.proxy.state(message);
            return null;
        }
    }
}
