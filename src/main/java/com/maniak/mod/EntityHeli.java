package com.maniak.mod;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;

/** The rescue helicopter: 20 seconds to arrive, 10 on the ground, then away with whoever is inside. */
@Mod.EventBusSubscriber(modid = ManiakMod.ID)
public class EntityHeli extends Entity {
    public static final int ARRIVE = 400, WAIT = 200, LEAVE = 160;
    private static final DataParameter<BlockPos> PAD = EntityDataManager.createKey(EntityHeli.class, DataSerializers.BLOCK_POS);
    private static final DataParameter<Integer> AGE = EntityDataManager.createKey(EntityHeli.class, DataSerializers.VARINT);
    private static boolean unloading;
    private int age;

    public EntityHeli(World world) {
        super(world);
        setSize(4.0F, 2.6F);
        noClip = true;
        ignoreFrustumCheck = true;
    }

    static EntityHeli find(World world) {
        for (Entity e : world.loadedEntityList) {
            if (e instanceof EntityHeli && !e.isDead) return (EntityHeli) e;
        }
        return null;
    }

    static void call(World world, BlockPos pad) {
        EntityHeli heli = new EntityHeli(world);
        heli.dataManager.set(PAD, pad);
        heli.move();
        world.spawnEntity(heli);
    }

    static void remove(MinecraftServer server) {
        for (WorldServer world : server.worlds) {
            for (Entity e : new ArrayList<Entity>(world.loadedEntityList)) {
                if (e instanceof EntityHeli) e.setDead();
            }
        }
    }

    public int age() {
        return age;
    }

    /** Seconds until it lands, or until it takes off; 0 once it is leaving. */
    public int countdown() {
        return age < ARRIVE ? (ARRIVE - age + 19) / 20 : age < ARRIVE + WAIT ? (ARRIVE + WAIT - age + 19) / 20 : 0;
    }

    public int phase() {
        return age < ARRIVE ? 1 : age < ARRIVE + WAIT ? 2 : 3;
    }

    private void move() {
        BlockPos pad = dataManager.get(PAD);
        double x = pad.getX() + 0.5, y = pad.getY() + 0.15, z = pad.getZ() + 0.5;
        if (age < ARRIVE) {
            double left = 1 - age / (double) ARRIVE;
            x += left * 26;
            y += left * left * 30 + Math.min(1, left * 5) * 10;
        } else if (age > ARRIVE + WAIT) {
            double t = (age - ARRIVE - WAIT) / (double) LEAVE;
            y += t * t * 70;
            x -= t * t * t * 20;
        }
        setPosition(x, y, z);
    }

    @Override
    public void onUpdate() {
        super.onUpdate();
        if (world.isRemote) {
            int told = dataManager.get(AGE);
            age = Math.abs(age + 1 - told) > 10 ? told : age + 1;
            move();
            dust();
            return;
        }
        age++;
        if (age % 10 == 0 || age == 1) dataManager.set(AGE, age);
        move();
        if (age % 6 == 0) {
            world.playSound(null, posX, posY, posZ, SoundEvents.ENTITY_ENDERDRAGON_FLAP, SoundCategory.BLOCKS, 2.5F, 1.6F);
        }
        if (age == ARRIVE) {
            world.playSound(null, getPosition(), SoundEvents.BLOCK_NOTE_PLING, SoundCategory.BLOCKS, 4F, 0.8F);
        }
        if (age > ARRIVE - 100) blow();
        if (age >= ARRIVE + WAIT + LEAVE) {
            unloading = true;
            for (Entity rider : new ArrayList<Entity>(getPassengers())) {
                rider.dismountRidingEntity();
                if (rider instanceof EntityPlayerMP) fly((EntityPlayerMP) rider);
            }
            unloading = false;
            setDead();
        }
    }

    private void fly(EntityPlayerMP p) {
        if (Round.active()) {
            Round.escaped(p);
        } else {
            GameEvents.escapeOutsideRound(p);
        }
    }

    /** The down draught: the maniac cannot come near. */
    private void blow() {
        BlockPos pad = dataManager.get(PAD);
        for (EntityPlayer p : world.playerEntities) {
            double dx = p.posX - pad.getX() - 0.5, dz = p.posZ - pad.getZ() - 0.5;
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > 9 || Math.abs(p.posY - pad.getY()) > 8 || p.isSpectator() || !GameEvents.isManiac(p)) continue;
            if (d < 0.1) {
                dx = 1;
                d = 1;
            }
            Capture.drop(p);
            p.motionX = dx / d * 0.9;
            p.motionZ = dz / d * 0.9;
            p.motionY = 0.3;
            p.velocityChanged = true;
        }
    }

    private void dust() {
        BlockPos pad = dataManager.get(PAD);
        if (age < ARRIVE - 120 || posY - pad.getY() > 18) return;
        for (int i = 0; i < 14; i++) {
            double a = rand.nextDouble() * Math.PI * 2, r = 1.5 + rand.nextDouble() * 7;
            world.spawnParticle(i % 3 == 0 ? EnumParticleTypes.CLOUD : EnumParticleTypes.SMOKE_LARGE,
                    pad.getX() + 0.5 + Math.cos(a) * r, pad.getY() + 0.3 + rand.nextDouble(),
                    pad.getZ() + 0.5 + Math.sin(a) * r, Math.cos(a) * 0.3, 0.02, Math.sin(a) * 0.3);
        }
    }

    /** Only while it stands on the pad. */
    @Override
    public boolean processInitialInteract(EntityPlayer player, EnumHand hand) {
        if (!world.isRemote && phase() == 2 && !player.isSpectator() && !GameEvents.isManiac(player)
                && !GameEvents.isDowned(player)) player.startRiding(this);
        return true;
    }

    /** Nobody jumps out of a flying helicopter. */
    @SubscribeEvent
    public static void stayInside(EntityMountEvent e) {
        if (e.isDismounting() && !unloading && !e.getWorldObj().isRemote && e.getEntityBeingMounted() instanceof EntityHeli
                && !e.getEntityBeingMounted().isDead && ((EntityHeli) e.getEntityBeingMounted()).phase() == 3
                && e.getEntityMounting() instanceof EntityLivingBase
                && !((EntityLivingBase) e.getEntityMounting()).isDead) e.setCanceled(true);
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isDead;
    }

    @Override
    protected boolean canFitPassenger(Entity passenger) {
        return getPassengers().size() < 8;
    }

    @Override
    public void updatePassenger(Entity passenger) {
        int i = getPassengers().indexOf(passenger);
        if (i < 0) return;
        passenger.setPosition(posX + (i % 4) * 0.7 - 1.05, posY + 0.35 + passenger.getYOffset(), posZ + (i / 4) * 0.8 - 0.4);
    }

    @Override
    protected void entityInit() {
        dataManager.register(PAD, BlockPos.ORIGIN);
        dataManager.register(AGE, 0);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound tag) {
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound tag) {
    }
}
