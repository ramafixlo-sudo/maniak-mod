package com.maniak.mod;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.fml.common.FMLCommonHandler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Saved per dimension: machines and marker blocks. Player records live in the overworld copy. */
public class ManiakData extends WorldSavedData {
    private static final String KEY = "maniak";

    public static class Machine {
        public boolean computer;
        public double progress;
        public int used; // bit per minigame already shown here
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
        public final long[] owned = new long[2]; // bit per Cosmetics id
        public final int[] worn = new int[Cosmetics.SLOTS]; // Cosmetics id + 1, 0 = empty
        public int coins; // shop money, only obtained by exchanging wins
        public int downs = ManiakConfig.knockdowns; // times the player may still be knocked down
        public final int[] upgrades = new int[3]; // medic, engineer, runner
        public int skin; // of the maniac: 0 usual, 1 New Year
    }

    public final Map<BlockPos, Machine> machines = new LinkedHashMap<BlockPos, Machine>();
    public final Set<BlockPos> gates = new LinkedHashSet<BlockPos>();
    public final Set<BlockPos> loot = new LinkedHashSet<BlockPos>();
    public final Set<BlockPos> spawns = new LinkedHashSet<BlockPos>();
    public final Set<BlockPos> rides = new LinkedHashSet<BlockPos>();
    public final Set<BlockPos> playerSpawns = new LinkedHashSet<BlockPos>();
    public final Map<UUID, Rec> players = new HashMap<UUID, Rec>();
    /** Loot spots set up for one particular item. */
    public final Map<BlockPos, List<ItemStack>> lootItems = new HashMap<BlockPos, List<ItemStack>>();
    /** Spots that spawn one random entry of their list instead of all of them. */
    public final Set<BlockPos> lootOneOf = new LinkedHashSet<BlockPos>();
    public final Set<BlockPos> rails = new LinkedHashSet<BlockPos>();
    public final Set<BlockPos> neutral = new LinkedHashSet<BlockPos>();
    public final Set<BlockPos> helipads = new LinkedHashSet<BlockPos>();
    public final Set<BlockPos> traps = new LinkedHashSet<BlockPos>();
    public final Set<BlockPos> radios = new LinkedHashSet<BlockPos>();
    /** What the maniac gets when a round starts. */
    public final List<ItemStack> kit = new ArrayList<ItemStack>();
    /** The radio code of this round. */
    public int code;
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
            m.used = c.getInteger("used");
            machines.put(BlockPos.fromLong(c.getLong("pos")), m);
        }
        readSet(tag, "gates", gates);
        readSet(tag, "loot", loot);
        readSet(tag, "spawns", spawns);
        readSet(tag, "playerSpawns", playerSpawns);
        readSet(tag, "rides", rides);
        readSet(tag, "rails", rails);
        readSet(tag, "neutral", neutral);
        readSet(tag, "helipads", helipads);
        readSet(tag, "radios", radios);
        readSet(tag, "traps", traps);
        code = tag.getInteger("code");
        kit.clear();
        NBTTagList kitList = tag.getTagList("kit", 10);
        for (int i = 0; i < kitList.tagCount(); i++) kit.add(new ItemStack(kitList.getCompoundTagAt(i)));
        NBTTagList p = tag.getTagList("players", 10);
        for (int i = 0; i < p.tagCount(); i++) {
            NBTTagCompound c = p.getCompoundTagAt(i);
            Rec r = rec(UUID.fromString(c.getString("id")));
            r.lives = c.getInteger("lives");
            r.downTicks = c.getInteger("down");
            r.dead = c.getBoolean("dead");
            r.owned[0] = c.getLong("owned");
            r.owned[1] = c.getLong("owned2");
            r.coins = c.getInteger("coins");
            int[] worn = c.getIntArray("worn");
            System.arraycopy(worn, 0, r.worn, 0, Math.min(worn.length, r.worn.length));
            r.skin = c.getInteger("skin");
            if (c.hasKey("downs")) r.downs = c.getInteger("downs");
            int[] up = c.getIntArray("upgrades");
            System.arraycopy(up, 0, r.upgrades, 0, Math.min(up.length, r.upgrades.length));
        }
        tasks = tag.getBoolean("tasks");
        readSet(tag, "lootOneOf", lootOneOf);
        lootItems.clear();
        NBTTagList li = tag.getTagList("lootItems", 10);
        for (int i = 0; i < li.tagCount(); i++) {
            NBTTagCompound c = li.getCompoundTagAt(i);
            List<ItemStack> stacks = new ArrayList<ItemStack>();
            if (c.hasKey("item")) stacks.add(new ItemStack(c.getCompoundTag("item"))); // saved by 5.0
            NBTTagList items = c.getTagList("items", 10);
            for (int k = 0; k < items.tagCount(); k++) stacks.add(new ItemStack(items.getCompoundTagAt(k)));
            lootItems.put(BlockPos.fromLong(c.getLong("pos")), stacks);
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
            c.setInteger("solved", e.getValue().solved);
            c.setInteger("fuel", e.getValue().fuel);
            c.setInteger("used", e.getValue().used);
            list.appendTag(c);
        }
        tag.setTag("machines", list);
        writeSet(tag, "gates", gates);
        writeSet(tag, "loot", loot);
        writeSet(tag, "spawns", spawns);
        writeSet(tag, "playerSpawns", playerSpawns);
        writeSet(tag, "rides", rides);
        writeSet(tag, "rails", rails);
        writeSet(tag, "neutral", neutral);
        writeSet(tag, "helipads", helipads);
        writeSet(tag, "radios", radios);
        writeSet(tag, "traps", traps);
        tag.setInteger("code", code);
        NBTTagList kitList = new NBTTagList();
        for (ItemStack stack : kit) kitList.appendTag(stack.writeToNBT(new NBTTagCompound()));
        tag.setTag("kit", kitList);
        NBTTagList p = new NBTTagList();
        for (Map.Entry<UUID, Rec> e : players.entrySet()) {
            NBTTagCompound c = new NBTTagCompound();
            c.setString("id", e.getKey().toString());
            c.setInteger("lives", e.getValue().lives);
            c.setInteger("down", e.getValue().downTicks);
            c.setBoolean("dead", e.getValue().dead);
            c.setLong("owned", e.getValue().owned[0]);
            c.setLong("owned2", e.getValue().owned[1]);
            c.setInteger("coins", e.getValue().coins);
            c.setInteger("skin", e.getValue().skin);
            c.setIntArray("worn", e.getValue().worn.clone());
            c.setInteger("downs", e.getValue().downs);
            c.setIntArray("upgrades", e.getValue().upgrades.clone());
            p.appendTag(c);
        }
        tag.setTag("players", p);
        tag.setBoolean("tasks", tasks);
        NBTTagList li = new NBTTagList();
        for (Map.Entry<BlockPos, List<ItemStack>> e : lootItems.entrySet()) {
            NBTTagCompound c = new NBTTagCompound();
            c.setLong("pos", e.getKey().toLong());
            NBTTagList items = new NBTTagList();
            for (ItemStack stack : e.getValue()) items.appendTag(stack.writeToNBT(new NBTTagCompound()));
            c.setTag("items", items);
            li.appendTag(c);
        }
        writeSet(tag, "lootOneOf", lootOneOf);
        tag.setTag("lootItems", li);
        return tag;
    }
}
