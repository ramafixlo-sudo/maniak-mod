package com.maniak.mod;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.List;

/** Server -> client: who is in the lobby. */
public class PacketLobby implements IMessage {
    public boolean open, show;
    public String maniac = "";
    /** Set only in the message that starts the roulette. */
    public String roll = "";
    public final List<String> names = new ArrayList<String>();
    public final List<Boolean> ready = new ArrayList<Boolean>();
    public final List<Boolean> wants = new ArrayList<Boolean>();

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(open);
        buf.writeBoolean(show);
        ByteBufUtils.writeUTF8String(buf, maniac);
        ByteBufUtils.writeUTF8String(buf, roll);
        buf.writeInt(names.size());
        for (int i = 0; i < names.size(); i++) {
            ByteBufUtils.writeUTF8String(buf, names.get(i));
            buf.writeBoolean(ready.get(i));
            buf.writeBoolean(wants.get(i));
        }
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        open = buf.readBoolean();
        show = buf.readBoolean();
        maniac = ByteBufUtils.readUTF8String(buf);
        roll = ByteBufUtils.readUTF8String(buf);
        int n = buf.readInt();
        for (int i = 0; i < n; i++) {
            names.add(ByteBufUtils.readUTF8String(buf));
            ready.add(buf.readBoolean());
            wants.add(buf.readBoolean());
        }
    }

    public static class Handler implements IMessageHandler<PacketLobby, IMessage> {
        @Override
        public IMessage onMessage(PacketLobby message, MessageContext ctx) {
            ManiakMod.proxy.lobby(message);
            return null;
        }
    }
}
