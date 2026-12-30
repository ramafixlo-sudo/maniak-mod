package com.maniak.mod;

import net.minecraft.command.ICommandSender;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** The command chain: each line waits its delay (ticks) and then runs. */
public class TileMacro extends TileEntity implements ITickable {
    public static final int MAX_LINES = 64;
    public final List<String> commands = new ArrayList<String>();
    public final List<Integer> delays = new ArrayList<Integer>();
    private int line = -1, wait;
    private boolean powered;

    public void run() {
        if (commands.isEmpty()) return;
        line = 0;
        wait = delays.get(0);
    }

    void redstone(boolean now) {
        if (now && !powered) run();
        powered = now;
    }

    public void save(List<String> newCommands, List<Integer> newDelays) {
        commands.clear();
        delays.clear();
        commands.addAll(newCommands);
        delays.addAll(newDelays);
        line = -1;
        markDirty();
        world.notifyBlockUpdate(pos, world.getBlockState(pos), world.getBlockState(pos), 3);
    }

    @Override
    public void update() {
        if (world.isRemote || line < 0) return;
        if (wait-- > 0) return;
        MinecraftServer server = world.getMinecraftServer();
        String command = line < commands.size() ? commands.get(line).trim() : "";
        // move on first: the command may replace this block or restart the chain
        line++;
        if (line >= commands.size()) line = -1;
        else wait = delays.get(line);
        if (!command.isEmpty() && server.isCommandBlockEnabled()) {
            server.getCommandManager().executeCommand(new Sender(world, pos), command);
        }
    }

    private static class Sender implements ICommandSender {
        private final World world;
        private final BlockPos pos;

        private Sender(World world, BlockPos pos) {
            this.world = world;
            this.pos = pos;
        }

        @Override
        public String getName() {
            return "@";
        }

        @Override
        public boolean canUseCommand(int level, String name) {
            return level <= 2;
        }

        @Override
        public BlockPos getPosition() {
            return pos;
        }

        @Override
        public Vec3d getPositionVector() {
            return new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        }

        @Override
        public World getEntityWorld() {
            return world;
        }

        @Override
        public Entity getCommandSenderEntity() {
            return null;
        }

        @Override
        public boolean sendCommandFeedback() {
            return false;
        }

        @Override
        public MinecraftServer getServer() {
            return world.getMinecraftServer();
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        commands.clear();
        delays.clear();
        NBTTagList list = tag.getTagList("lines", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            commands.add(list.getCompoundTagAt(i).getString("c"));
            delays.add(list.getCompoundTagAt(i).getInteger("d"));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < commands.size(); i++) {
            NBTTagCompound c = new NBTTagCompound();
            c.setString("c", commands.get(i));
            c.setInteger("d", delays.get(i));
            list.appendTag(c);
        }
        tag.setTag("lines", list);
        return tag;
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
        readFromNBT(packet.getNbtCompound());
    }
}
