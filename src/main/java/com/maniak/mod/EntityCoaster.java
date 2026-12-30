package com.maniak.mod;

import net.minecraft.block.BlockRailBase;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** A coaster car that follows the track block by block. */
public class EntityCoaster extends Entity {
    private BlockPos first, from, to;
    private double progress, speed = 0.2;
    private int travelled, turned;

    public EntityCoaster(World world) {
        super(world);
        setSize(0.9F, 0.5F);
        noClip = true;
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

    private BlockRailBase.EnumRailDirection shape(BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return state.getBlock() == ManiakMod.coasterRail
                ? ((BlockRailBase) state.getBlock()).getRailDirection(world, pos, state, null) : null;
    }

    /** The rail after "pos" when leaving it through the given end. */
    private BlockPos next(BlockPos pos, int[] end) {
        BlockPos n = pos.add(end[0], end[1], end[2]);
        if (shape(n) != null) return n;
        return shape(n.down()) != null ? n.down() : null;
    }

    public void start(BlockPos pos, EnumFacing look) {
        first = from = pos.toImmutable();
        int[] best = null;
        int score = -10;
        for (int[] end : ends(shape(pos))) {
            int s = end[0] * look.getFrontOffsetX() + end[2] * look.getFrontOffsetZ()
                    + (next(pos, end) != null ? 4 : 0);
            if (s > score) {
                score = s;
                best = end;
            }
        }
        to = next(pos, best);
        setPosition(pos.getX() + 0.5, height(pos), pos.getZ() + 0.5);
    }

    private double height(BlockPos pos) {
        BlockRailBase.EnumRailDirection s = shape(pos);
        return pos.getY() + 0.1 + (s != null && s.isAscending() ? 0.5 : 0);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (world.isRemote) return;
        if (from == null || ticksExisted > 5 && !isBeingRidden()) {
            setDead();
            return;
        }
        if (to == null || shape(to) == null) {
            finish();
            return;
        }
        double slope = height(to) - height(from);
        speed = Math.max(0.15, Math.min(0.8, (speed - slope * 0.06) * 0.995));
        progress += speed;
        while (progress >= 1 && to != null) {
            progress -= 1;
            BlockPos last = from;
            from = to;
            travelled++;
            if (from.equals(first) && travelled > 3) {
                finish();
                return;
            }
            BlockPos onward = null;
            int back = -1;
            for (int[] end : ends(shape(from))) {
                if (from.getX() + end[0] == last.getX() && from.getZ() + end[2] == last.getZ()) back = 0;
                else onward = next(from, end);
            }
            // at a dead end the car rolls back once
            if (onward == null && back == 0 && turned++ == 0) onward = last;
            to = onward;
        }
        double x = from.getX() + 0.5, y = height(from), z = from.getZ() + 0.5;
        if (to != null) {
            x += (to.getX() - from.getX()) * progress;
            y += (height(to) - height(from)) * progress;
            z += (to.getZ() - from.getZ()) * progress;
            rotationYaw = (float) Math.toDegrees(Math.atan2(-(to.getX() - from.getX()), to.getZ() - from.getZ()));
        }
        setPosition(x, y, z);
        if (ticksExisted % 8 == 0) {
            world.playSound(null, getPosition(), SoundEvents.ENTITY_MINECART_RIDING, SoundCategory.BLOCKS,
                    (float) speed, 1.2F);
        }
    }

    private void finish() {
        Entity rider = getPassengers().isEmpty() ? null : getPassengers().get(0);
        removePassengers();
        if (rider != null) rider.setPositionAndUpdate(posX, posY + 0.2, posZ);
        setDead();
    }

    @Override
    public double getMountedYOffset() {
        return 0.1;
    }

    @Override
    protected void entityInit() {
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
    }
}
