package com.maniak.mod;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWanderAvoidWater;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

/** "The Collector": the three block tall maniac. Also the body a player takes on through Metamorph. */
public class EntityCollector extends EntityCreature {
    private static final DataParameter<Integer> SKIN =
            EntityDataManager.createKey(EntityCollector.class, DataSerializers.VARINT);

    public EntityCollector(World world) {
        super(world);
        setSize(0.9F, 2.9F);
    }

    public int skin() {
        return dataManager.get(SKIN);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataManager.register(SKIN, 0);
    }

    /** A creative player changes the outfit of the mob with a right click. */
    @Override
    protected boolean processInteract(EntityPlayer player, EnumHand hand) {
        if (!player.isCreative() || hand != EnumHand.MAIN_HAND) return false;
        if (!world.isRemote) dataManager.set(SKIN, (skin() + 1) % 2);
        return true;
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        tag.setInteger("skin", skin());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        dataManager.set(SKIN, tag.getInteger("skin"));
    }

    @Override
    protected void initEntityAI() {
        tasks.addTask(0, new EntityAISwimming(this));
        tasks.addTask(5, new EntityAIWanderAvoidWater(this, 0.8D));
        tasks.addTask(6, new EntityAIWatchClosest(this, EntityPlayer.class, 16F));
        tasks.addTask(7, new EntityAILookIdle(this));
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(100);
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.25);
    }

    @Override
    public float getEyeHeight() {
        return 2.65F;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }
}
