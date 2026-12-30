package com.maniak.mod;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

/** Windows that need a container: the bot inventory. "x" carries the bot's entity id. */
public class GuiHandler implements IGuiHandler {
    public static final int BOT = 0;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        Entity e = world.getEntityByID(x);
        return id == BOT && e instanceof EntityBot && player.isCreative() ? new ContainerBot(player, (EntityBot) e) : null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return ManiakMod.proxy.gui(id, player, world.getEntityByID(x));
    }
}
