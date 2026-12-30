package com.maniak.mod;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** The seat in one cabin of the ferris wheel. Both sides compute its place from the world time. */
public class EntityRide extends Entity {
    public static final int CABINS = 8;
    public static final double RADIUS = 7, HUB = RADIUS + 2.2;
    private static final DataParameter<BlockPos> BASE =
            EntityDataManager.createKey(EntityRide.class, DataSerializers.BLOCK_POS);
    private static final DataParameter<Integer> CABIN =
            EntityDataManager.createKey(EntityRide.class, DataSerializers.VARINT);
    private static final DataParameter<Boolean> ALONG_X =
            EntityDataManager.createKey(EntityRide.class, DataSerializers.BOOLEAN);

    public EntityRide(World world) {
        super(world);
        setSize(0.0F, 0.0F);
        noClip = true;
    }

    public static double angle(double time, int cabin) {
        return time * 0.012 + cabin * Math.PI * 2 / CABINS;
    }

    /** Takes the free cabin that is closest to the ground. */
    public static void board(World world, BlockPos base, boolean alongX, EntityPlayer player) {
        boolean[] taken = new boolean[CABINS];
        for (EntityRide e : world.getEntities(EntityRide.class, c -> c.isEntityAlive())) {
            if (e.getDataManager().get(BASE).equals(base)) taken[e.getDataManager().get(CABIN)] = true;
        }
        int best = -1;
        for (int i = 0; i < CABINS; i++) {
            if (!taken[i] && (best < 0 || Math.cos(angle(world.getTotalWorldTime(), i))
                    > Math.cos(angle(world.getTotalWorldTime(), best)))) best = i;
        }
        if (best < 0) return;
        EntityRide ride = new EntityRide(world);
        ride.getDataManager().set(BASE, base);
        ride.getDataManager().set(CABIN, best);
        ride.getDataManager().set(ALONG_X, alongX);
        ride.follow();
        world.spawnEntity(ride);
        player.startRiding(ride, true);
    }

    private void follow() {
        BlockPos base = dataManager.get(BASE);
        double a = angle(world.getTotalWorldTime(), dataManager.get(CABIN));
        double side = Math.sin(a) * RADIUS;
        boolean alongX = dataManager.get(ALONG_X);
        setPosition(base.getX() + 0.5 + (alongX ? side : 0), base.getY() + HUB - Math.cos(a) * RADIUS - 1.2,
                base.getZ() + 0.5 + (alongX ? 0 : side));
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!dataManager.get(BASE).equals(BlockPos.ORIGIN)) follow();
        if (world.isRemote) return;
        BlockPos base = dataManager.get(BASE);
        boolean running = world.getBlockState(base).getBlock() == ManiakMod.ferris
                && world.getBlockState(base).getValue(BlockRide.ACTIVE);
        if (!running) removePassengers();
        if (!running || ticksExisted > 5 && !isBeingRidden()) {
            setDead();
        }
    }

    @Override
    public void setPositionAndRotationDirect(double x, double y, double z, float yaw, float pitch, int steps,
                                             boolean teleport) {
        // the client works out the position itself
    }

    @Override
    public double getMountedYOffset() {
        return 0;
    }

    @Override
    protected void entityInit() {
        dataManager.register(BASE, BlockPos.ORIGIN);
        dataManager.register(CABIN, 0);
        dataManager.register(ALONG_X, true);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
    }
}
