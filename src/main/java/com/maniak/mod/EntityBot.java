package com.maniak.mod;

import net.minecraft.entity.EntityLiving;
import net.minecraft.world.World;

/** Test dummy "Bot_N" that the game rules treat like a player. */
public class EntityBot extends EntityLiving {
    public EntityBot(World world) {
        super(world);
        setSize(0.6F, 1.8F);
        enablePersistence();
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }
}
