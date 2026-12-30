package com.maniak.mod;

import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/** Invisible mount that holds a captured survivor, in the sack or on a hook. */
public class EntityHookSeat extends Entity {
    public EntityHookSeat(World world) {
        super(world);
        setSize(0.0F, 0.0F);
        noClip = true;
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public double getMountedYOffset() {
        return 0;
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (!world.isRemote && ticksExisted > 5 && !isBeingRidden()) setDead();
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
