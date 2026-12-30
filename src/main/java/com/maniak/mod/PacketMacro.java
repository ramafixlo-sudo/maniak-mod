package com.maniak.mod;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.List;

/** Client -> server: the edited command chain. */
public class PacketMacro implements IMessage {
    public BlockPos pos = BlockPos.ORIGIN;
    public boolean run;
    public final List<String> commands = new ArrayList<String>();
    public final List<Integer> delays = new ArrayList<Integer>();

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(pos.toLong());
        buf.writeBoolean(run);
        buf.writeInt(commands.size());
        for (int i = 0; i < commands.size(); i++) {
            ByteBufUtils.writeUTF8String(buf, commands.get(i));
            buf.writeInt(delays.get(i));
        }
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        pos = BlockPos.fromLong(buf.readLong());
        run = buf.readBoolean();
        int n = Math.min(TileMacro.MAX_LINES, buf.readInt());
        for (int i = 0; i < n; i++) {
            commands.add(ByteBufUtils.readUTF8String(buf));
            delays.add(Math.max(0, Math.min(72000, buf.readInt())));
        }
    }

    public static class Handler implements IMessageHandler<PacketMacro, IMessage> {
        @Override
        public IMessage onMessage(final PacketMacro m, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                // only operators in creative, standing next to a loaded block
                if (!player.canUseCommandBlock() || player.getDistanceSqToCenter(m.pos) > 100
                        || !player.world.isBlockLoaded(m.pos)) return;
                TileEntity te = player.world.getTileEntity(m.pos);
                if (!(te instanceof TileMacro)) return;
                ((TileMacro) te).save(m.commands, m.delays);
                if (m.run) ((TileMacro) te).run();
            });
            return null;
        }
    }
}
