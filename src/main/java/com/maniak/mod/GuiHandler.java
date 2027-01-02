package com.maniak.mod;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;

/** Windows that need a container: the bot inventory ("x" carries the bot's entity id), loot and kit lists. */
public class GuiHandler implements IGuiHandler {
    public static final int BOT = 0, LOOT = 1, KIT = 2;

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (!player.isCreative()) return null;
        if (id == LOOT) {
            return new ContainerChest(player.inventory, new LootMenu(ManiakData.get(world), new BlockPos(x, y, z)), player);
        }
        if (id == KIT) return new ContainerChest(player.inventory, new KitMenu(ManiakData.global()), player);
        Entity e = world.getEntityByID(x);
        return id == BOT && e instanceof EntityBot ? new ContainerBot(player, (EntityBot) e) : null;
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return ManiakMod.proxy.gui(id, player, world.getEntityByID(x));
    }
}
