package com.maniak.mod;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Client -> server. */
public class PacketAction implements IMessage {
    public static final int RESET = 0, RESET_WINS = 1, PICKUP = 2, GAME = 3, CRAWL = 4, BUY = 5, EQUIP = 6;

    private int action, value;

    public PacketAction() {
    }

    public PacketAction(int action, int value) {
        this.action = action;
        this.value = value;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(action);
        buf.writeInt(value);
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        action = buf.readInt();
        value = buf.readInt();
    }

    public static class Handler implements IMessageHandler<PacketAction, IMessage> {
        @Override
        public IMessage onMessage(final PacketAction m, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                boolean admin = player.isCreative() || player.canUseCommand(2, "");
                if (m.action == RESET && admin) GameEvents.reset(player);
                if (m.action == RESET_WINS && admin) GameEvents.resetWins(player);
                if (m.action == PICKUP) GameEvents.pickup(player, m.value);
                if (m.action == GAME) GameEvents.gameResult(player, m.value == 1);
                if (m.action == CRAWL) GameEvents.toggleCrawl(player);
                if (m.action == BUY) Shop.buy(player, m.value == 1);
                if (m.action == EQUIP) Shop.equip(player, m.value);
            });
            return null;
        }
    }
}
