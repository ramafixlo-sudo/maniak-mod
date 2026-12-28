package com.maniak.mod;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.fml.common.FMLCommonHandler;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Saved per dimension: machines and marker blocks. Player records live in the overworld copy. */
public class ManiakData extends WorldSavedData {
    private static final String KEY = "maniak";

    public static class Machine {
        public boolean computer;
        public double progress;
        public int solved; // minigames passed (0..3)
        public int fuel;

        public int need() {
            return Math.max(20, (computer ? ManiakConfig.computerSeconds : ManiakConfig.generatorSeconds) * 20);
        }

        public boolean done() {
            return progress >= need();
        }
    }

    public static class Rec {
        public int lives = ManiakConfig.lives;
        public int downTicks; // > 0 while knocked down
        public boolean dead;
        public long owned; // bit per Cosmetics id
        public final int[] worn = new int[Cosmetics.SLOTS]; // Cosmetics id + 1, 0 = empty
        public int spent; // wins spent in the shop
    }

    public final Map<BlockPos, Machine> machines = new LinkedHashMap<BlockPos, Machine>();
    public final Set<BlockPos> gates = new LinkedHashSet<BlockPos>();
    public final Set<BlockPos> loot = new LinkedHashSet<BlockPos>();
    public final Set<BlockPos> spawns = new LinkedHashSet<BlockPos>();
    public final Map<UUID, Rec> players = new HashMap<UUID, Rec>();
    public boolean tasks;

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

    public static ManiakData global() {
        return get(FMLCommonHandler.instance().getMinecraftServerInstance().getWorld(0));
    }

    public Rec rec(UUID id) {
        Rec r = players.get(id);
        if (r == null) {
            r = new Rec();
            players.put(id, r);
        }
        return r;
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

    private static void readSet(NBTTagCompound tag, String key, Set<BlockPos> set) {
        set.clear();
        NBTTagList list = tag.getTagList(key, 10);
        for (int i = 0; i < list.tagCount(); i++) set.add(BlockPos.fromLong(list.getCompoundTagAt(i).getLong("pos")));
    }

    private static void writeSet(NBTTagCompound tag, String key, Set<BlockPos> set) {
        NBTTagList list = new NBTTagList();
        for (BlockPos pos : set) {
            NBTTagCompound c = new NBTTagCompound();
            c.setLong("pos", pos.toLong());
            list.appendTag(c);
        }
        tag.setTag(key, list);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        machines.clear();
        players.clear();
        NBTTagList list = tag.getTagList("machines", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound c = list.getCompoundTagAt(i);
            Machine m = new Machine();
            m.computer = c.getBoolean("computer");
            m.progress = c.getDouble("progress");
            m.solved = c.getInteger("solved");
            m.fuel = c.getInteger("fuel");
            machines.put(BlockPos.fromLong(c.getLong("pos")), m);
        }
        readSet(tag, "gates", gates);
        readSet(tag, "loot", loot);
        readSet(tag, "spawns", spawns);
        NBTTagList p = tag.getTagList("players", 10);
        for (int i = 0; i < p.tagCount(); i++) {
            NBTTagCompound c = p.getCompoundTagAt(i);
            Rec r = rec(UUID.fromString(c.getString("id")));
            r.lives = c.getInteger("lives");
            r.downTicks = c.getInteger("down");
            r.dead = c.getBoolean("dead");
            r.owned = c.getLong("owned");
            r.spent = c.getInteger("spent");
            int[] worn = c.getIntArray("worn");
            System.arraycopy(worn, 0, r.worn, 0, Math.min(worn.length, r.worn.length));
        }
        tasks = tag.getBoolean("tasks");
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<BlockPos, Machine> e : machines.entrySet()) {
            NBTTagCompound c = new NBTTagCompound();
            c.setLong("pos", e.getKey().toLong());
            c.setBoolean("computer", e.getValue().computer);
            c.setDouble("progress", e.getValue().progress);
            c.setInteger("solved", e.getValue().solved);
            c.setInteger("fuel", e.getValue().fuel);
            list.appendTag(c);
        }
        tag.setTag("machines", list);
        writeSet(tag, "gates", gates);
        writeSet(tag, "loot", loot);
        writeSet(tag, "spawns", spawns);
        NBTTagList p = new NBTTagList();
        for (Map.Entry<UUID, Rec> e : players.entrySet()) {
            NBTTagCompound c = new NBTTagCompound();
            c.setString("id", e.getKey().toString());
            c.setInteger("lives", e.getValue().lives);
            c.setInteger("down", e.getValue().downTicks);
            c.setBoolean("dead", e.getValue().dead);
            c.setLong("owned", e.getValue().owned);
            c.setInteger("spent", e.getValue().spent);
            c.setIntArray("worn", e.getValue().worn.clone());
            p.appendTag(c);
        }
        tag.setTag("players", p);
        tag.setBoolean("tasks", tasks);
        return tag;
    }
}
