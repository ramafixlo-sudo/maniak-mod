package com.maniak.mod;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Server -> client: one-off events. */
public class PacketEffect implements IMessage {
    public static final int EXORCISE = 0, HELL = 1, SCREAM = 2, GAME = 3, HURT = 4, CASE = 5, GHOST = 6, ELECTRO = 7, PEPPER = 8, BANNER = 9, INTRO = 10;

    public int type, value;
    public double x, y, z;

    public PacketEffect() {
    }

    public PacketEffect(int type, int value, double x, double y, double z) {
        this.type = type;
        this.value = value;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(type);
        buf.writeInt(value);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        type = buf.readInt();
        value = buf.readInt();
        x = buf.readDouble();
        y = buf.readDouble();
        z = buf.readDouble();
    }

    public static class Handler implements IMessageHandler<PacketEffect, IMessage> {
        @Override
        public IMessage onMessage(PacketEffect message, MessageContext ctx) {
            ManiakMod.proxy.effect(message);
            return null;
        }
    }
}
