package com.maniak.mod;

import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Saved per dimension: machines, gates. The "dead" set is only used in the overworld copy. */
public class ManiakData extends WorldSavedData {
    private static final String KEY = "maniak";

    public static class Machine {
        public boolean computer;
        public double progress; // ticks of work done

        public int need() {
            return Math.max(1, (computer ? ManiakConfig.computerSeconds : ManiakConfig.generatorSeconds) * 20);
        }

        public boolean done() {
            return progress >= need();
        }
    }

    public final Map<BlockPos, Machine> machines = new LinkedHashMap<BlockPos, Machine>();
    public final Set<BlockPos> gates = new HashSet<BlockPos>();
    public final Set<UUID> dead = new HashSet<UUID>();

    public ManiakData() {
        super(KEY);
    }

    public ManiakData(String name) {
        super(name);
    }

    public static ManiakData get(World world) {
        ManiakData data = (ManiakData) world.getPerWorldStorage().getOrLoadData(ManiakData.class, KEY);
        if (data == null) {
            data = new ManiakData();
            world.getPerWorldStorage().setData(KEY, data);
        }
        return data;
    }

    public void add(BlockPos pos, boolean computer) {
        Machine m = new Machine();
        m.computer = computer;
        machines.put(pos.toImmutable(), m);
        markDirty();
    }

    public int total(boolean computer) {
        int n = 0;
        for (Machine m : machines.values()) if (m.computer == computer) n++;
        return n;
    }

    public int done(boolean computer) {
        int n = 0;
        for (Machine m : machines.values()) if (m.computer == computer && m.done()) n++;
        return n;
    }

    public boolean generatorsReady() {
        return done(false) == total(false);
    }

    public boolean allDone() {
        return !machines.isEmpty() && generatorsReady() && done(true) == total(true);
    }

    public void updateGates(World world) {
        boolean open = allDone();
        List<BlockPos> copy = new ArrayList<BlockPos>(gates);
        for (BlockPos pos : copy) {
            if (!world.isBlockLoaded(pos)) continue;
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() == ManiakMod.gate && state.getValue(BlockGate.OPEN) != open) {
                world.setBlockState(pos, state.withProperty(BlockGate.OPEN, open), 3);
            }
        }
    }

    public void reset(World world) {
        for (Map.Entry<BlockPos, Machine> e : machines.entrySet()) {
            e.getValue().progress = 0;
            IBlockState state = world.getBlockState(e.getKey());
            if (state.getBlock() instanceof BlockMachine) {
                world.setBlockState(e.getKey(), state.withProperty(BlockMachine.DONE, false), 3);
            }
        }
        markDirty();
        updateGates(world);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        machines.clear();
        gates.clear();
        dead.clear();
        NBTTagList list = tag.getTagList("machines", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound c = list.getCompoundTagAt(i);
            Machine m = new Machine();
            m.computer = c.getBoolean("computer");
            m.progress = c.getDouble("progress");
            machines.put(BlockPos.fromLong(c.getLong("pos")), m);
        }
        NBTTagList g = tag.getTagList("gates", 10);
        for (int i = 0; i < g.tagCount(); i++) {
            gates.add(BlockPos.fromLong(g.getCompoundTagAt(i).getLong("pos")));
        }
        NBTTagList d = tag.getTagList("dead", 8);
        for (int i = 0; i < d.tagCount(); i++) {
            dead.add(UUID.fromString(d.getStringTagAt(i)));
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<BlockPos, Machine> e : machines.entrySet()) {
            NBTTagCompound c = new NBTTagCompound();
            c.setLong("pos", e.getKey().toLong());
            c.setBoolean("computer", e.getValue().computer);
            c.setDouble("progress", e.getValue().progress);
            list.appendTag(c);
        }
        tag.setTag("machines", list);
        NBTTagList g = new NBTTagList();
        for (BlockPos pos : gates) {
            NBTTagCompound c = new NBTTagCompound();
            c.setLong("pos", pos.toLong());
            g.appendTag(c);
        }
        tag.setTag("gates", g);
        NBTTagList d = new NBTTagList();
        for (UUID id : dead) d.appendTag(new NBTTagString(id.toString()));
        tag.setTag("dead", d);
        return tag;
    }
}
