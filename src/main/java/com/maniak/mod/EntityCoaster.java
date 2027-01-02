package com.maniak.mod;

import net.minecraft.block.BlockRailBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * One car of a train. All cars of a train share the path and run the same sums, so they stay together
 * without talking to each other.
 */
public class EntityCoaster extends Entity {
    private static final int CARS = 6, WAIT = 200, LONGEST = 2000;
    private static final double SPACING = 1.3;
    private static final DataParameter<Integer> CAR = EntityDataManager.createKey(EntityCoaster.class, DataSerializers.VARINT);
    private List<BlockPos> path;
    private Set<BlockPos> track;
    private double travelled, speed = 0.25;
    private int wait = WAIT;

    public EntityCoaster(World world) {
        super(world);
        setSize(1.0F, 0.8F);
        noClip = true;
    }

    public int car() {
        return dataManager.get(CAR);
    }

    /** The two ends of each rail shape: {dx, dy, dz}. */
    private static int[][] ends(BlockRailBase.EnumRailDirection shape) {
        switch (shape) {
            case NORTH_SOUTH: return new int[][]{{0, 0, -1}, {0, 0, 1}};
            case EAST_WEST: return new int[][]{{-1, 0, 0}, {1, 0, 0}};
            case ASCENDING_EAST: return new int[][]{{-1, 0, 0}, {1, 1, 0}};
            case ASCENDING_WEST: return new int[][]{{-1, 1, 0}, {1, 0, 0}};
            case ASCENDING_NORTH: return new int[][]{{0, 1, -1}, {0, 0, 1}};
            case ASCENDING_SOUTH: return new int[][]{{0, 0, -1}, {0, 1, 1}};
            case SOUTH_EAST: return new int[][]{{0, 0, 1}, {1, 0, 0}};
            case SOUTH_WEST: return new int[][]{{0, 0, 1}, {-1, 0, 0}};
            case NORTH_WEST: return new int[][]{{0, 0, -1}, {-1, 0, 0}};
            default: return new int[][]{{0, 0, -1}, {1, 0, 0}};
        }
    }

    private static BlockRailBase.EnumRailDirection shape(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() == ManiakMod.coasterRail
                ? ((BlockRailBase) state.getBlock()).getRailDirection(world, pos, state, null) : null;
    }

    /** The rail after "pos", not going back to "last". */
    private static BlockPos next(World world, BlockPos pos, BlockPos last) {
        for (int[] end : ends(shape(world, pos))) {
            BlockPos n = pos.add(end[0], end[1], end[2]);
            if (shape(world, n) == null) n = n.down();
            if (shape(world, n) == null) continue;
            if (last == null || n.getX() != last.getX() || n.getZ() != last.getZ()) return n;
        }
        return null;
    }

    /** Follows the rails until they come round or stop. */
    private static List<BlockPos> walk(World world, BlockPos start) {
        List<BlockPos> list = new ArrayList<BlockPos>();
        Set<BlockPos> seen = new HashSet<BlockPos>();
        BlockPos last = null, at = start;
        while (at != null && seen.add(at) && list.size() < LONGEST) {
            list.add(at);
            BlockPos n = next(world, at, last);
            last = at;
            at = n;
        }
        return list;
    }

    /** A closed course: a loop as it is, an open line there and back. */
    private static List<BlockPos> course(World world, BlockPos start) {
        List<BlockPos> list = walk(world, start);
        if (list.size() < 2) return list;
        BlockPos tail = list.get(list.size() - 1);
        boolean loop = tail.distanceSq(start) <= 2.5 && list.size() > 3;
        if (loop) return list;
        List<BlockPos> line = walk(world, tail);
        List<BlockPos> back = new ArrayList<BlockPos>(line);
        Collections.reverse(back);
        if (back.size() > 2) line.addAll(back.subList(1, back.size() - 1));
        return line;
    }

    /** Puts a train on a powered track that has none yet. */
    static void supply(World world, BlockPos rail) {
        if (shape(world, rail) == null) return;
        for (EntityCoaster c : world.getEntities(EntityCoaster.class, c -> c.isEntityAlive())) {
            if (c.track != null && c.track.contains(rail)) return;
        }
        List<BlockPos> path = course(world, rail);
        if (path.size() < 3) return;
        Set<BlockPos> track = new HashSet<BlockPos>(path);
        int cars = Math.max(1, Math.min(CARS, (int) (path.size() / SPACING) - 1));
        for (int i = 0; i < cars; i++) {
            EntityCoaster c = new EntityCoaster(world);
            c.path = path;
            c.track = track;
            c.dataManager.set(CAR, i);
            c.place();
            world.spawnEntity(c);
        }
    }

    /** A click on the rail: into the nearest free seat of this track's train. */
    static boolean board(World world, BlockPos rail, EntityPlayer player) {
        EntityCoaster best = null;
        for (EntityCoaster c : world.getEntities(EntityCoaster.class, c -> c.isEntityAlive())) {
            if (c.track != null && c.track.contains(rail) && !c.isBeingRidden()
                    && (best == null || player.getDistanceSq(c) < player.getDistanceSq(best))) best = c;
        }
        if (best == null || best.wait <= 0) return false;
        player.startRiding(best, true);
        return true;
    }

    @Override
    public boolean processInitialInteract(EntityPlayer player, EnumHand hand) {
        if (!world.isRemote && !isBeingRidden() && !player.isSneaking() && wait > 0) player.startRiding(this);
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isDead;
    }

    private double height(int i) {
        BlockPos p = path.get(Math.floorMod(i, path.size()));
        BlockRailBase.EnumRailDirection s = shape(world, p);
        return p.getY() + 0.15 + (s != null && s.isAscending() ? 0.5 : 0);
    }

    private void place() {
        double s = travelled - car() * SPACING;
        int i = (int) Math.floor(s);
        double f = s - i;
        BlockPos a = path.get(Math.floorMod(i, path.size())), b = path.get(Math.floorMod(i + 1, path.size()));
        double ya = height(i), yb = height(i + 1);
        setPosition(a.getX() + 0.5 + (b.getX() - a.getX()) * f, ya + (yb - ya) * f,
                a.getZ() + 0.5 + (b.getZ() - a.getZ()) * f);
        rotationYaw = (float) Math.toDegrees(Math.atan2(-(b.getX() - a.getX()), b.getZ() - a.getZ()));
        rotationPitch = (float) -Math.toDegrees(Math.atan2(yb - ya, 1));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (world.isRemote) return;
        if (path == null || ticksExisted % 20 == 0 && (shape(world, path.get(0)) == null
                || !GameEvents.powered(world, path.get(0)))) {
            removePassengers();
            setDead();
            return;
        }
        if (wait > 0) {
            if (--wait == 0 && car() == 0) {
                world.playSound(null, getPosition(), SoundEvents.BLOCK_NOTE_PLING, SoundCategory.BLOCKS, 2F, 1.2F);
            }
        } else {
            // the middle of the train decides the speed for everybody
            int lead = (int) Math.floor(travelled - SPACING * 2);
            speed = Math.max(0.18, Math.min(0.85, (speed - (height(lead + 1) - height(lead)) * 0.06) * 0.996));
            double lap = Math.floor(travelled / path.size());
            travelled += speed;
            if (Math.floor(travelled / path.size()) > lap) {
                // back at the station
                travelled = Math.floor(travelled / path.size()) * path.size();
                speed = 0.25;
                wait = WAIT;
                removePassengers();
            }
            if (car() == 0 && ticksExisted % 8 == 0) {
                world.playSound(null, getPosition(), SoundEvents.ENTITY_MINECART_RIDING, SoundCategory.BLOCKS,
                        (float) speed * 2, 1.1F);
            }
        }
        place();
    }

    @Override
    public double getMountedYOffset() {
        return 0.25;
    }

    @Override
    protected void entityInit() {
        dataManager.register(CAR, 0);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
    }
}
