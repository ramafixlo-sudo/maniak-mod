package com.maniak.mod;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Invisible seat inside a locker. */
public class EntitySeat extends Entity {
    public BlockPos base = BlockPos.ORIGIN;
    private EnumFacing front = EnumFacing.NORTH;
    private Entity left;

    public EntitySeat(World world) {
        super(world);
        setSize(0.0F, 0.0F);
        noClip = true;
    }

    public EntitySeat(World world, BlockPos base, EnumFacing front) {
        this(world);
        this.base = base;
        this.front = front;
        setPosition(base.getX() + 0.5, base.getY() + 0.35, base.getZ() + 0.5);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        left = passenger;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (world.isRemote) return;
        boolean lockerGone = world.getBlockState(base).getBlock() != ManiakMod.locker;
        if (lockerGone) removePassengers();
        if (left != null) {
            // put the player in front of the door so they do not get stuck
            left.setPositionAndUpdate(base.getX() + 0.5 + front.getFrontOffsetX(), base.getY(),
                    base.getZ() + 0.5 + front.getFrontOffsetZ());
            setDead();
        } else if (lockerGone || (ticksExisted > 5 && !isBeingRidden())) {
            setDead();
        }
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
