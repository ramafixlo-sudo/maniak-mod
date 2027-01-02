package com.maniak.mod;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Client -> server. */
public class PacketAction implements IMessage {
    public static final int RESET = 0, RESET_WINS = 1, PICKUP = 2, GAME = 3, CRAWL = 4, BUY = 5, EQUIP = 6, REFRESH_LOOT = 7,
            REVIVE = 8, BOT_ADD = 9, BOT_REMOVE = 10, ATTACK = 11, BUY_ITEM = 12, UPGRADE = 13,
            EXCHANGE = 14, ESCAPE = 15, RESET_KEEP = 16,
            LOBBY = 17, LOBBY_READY = 18, LOBBY_MANIAC = 19, LOBBY_CANCEL = 20, LOBBY_WANT = 21,
            RADIO = 22, SKIN = 23, KIT = 24, SPECTATE = 25;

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
                if (m.action == BUY_ITEM) Shop.buyItem(player, m.value);
                if (m.action == UPGRADE) Shop.upgrade(player, m.value);
                if (m.action == EXCHANGE) Shop.exchange(player, m.value);
                if (m.action == RESET_KEEP && admin) GameEvents.resetPart(player.mcServer, "all");
                if (m.action == LOBBY) Lobby.open(player);
                if (m.action == LOBBY_READY) Lobby.ready(player);
                if (m.action == LOBBY_MANIAC) Lobby.choose(player, m.value);
                if (m.action == LOBBY_CANCEL) Lobby.cancel(player);
                if (m.action == LOBBY_WANT) Lobby.volunteer(player);
                if (m.action == RADIO) GameEvents.radio(player, m.value);
                if (m.action == SKIN) GameEvents.skin(player);
                if (m.action == KIT && player.isCreative()) player.openGui(ManiakMod.instance, GuiHandler.KIT, player.world, 0, 0, 0);
                if (m.action == SPECTATE) Round.spectate(player);
                if (m.action == ESCAPE) {
                    Capture.escape(player);
                    GameEvents.pry(player);
                }
                if (m.action == ATTACK) GameEvents.maniacAttack(player);
                if (m.action == REFRESH_LOOT && admin) GameEvents.refreshLoot(player);
                if (m.action == REVIVE && admin) GameEvents.reviveAll(player.mcServer);
                if (m.action == BOT_ADD && admin) GameEvents.addBot(player);
                if (m.action == BOT_REMOVE && admin) GameEvents.removeBots(player.mcServer);
            });
            return null;
        }
    }
}
