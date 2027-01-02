package com.maniak.mod;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextComponentTranslation;

/** One hit, then the battery is dead (metadata 1) and it can only be thrown away. */
public class ItemStun extends Item {
    public ItemStun() {
        setMaxStackSize(1);
        setHasSubtypes(true);
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return super.getUnlocalizedName() + (stack.getMetadata() == 1 ? "_dead" : "");
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, EntityPlayer player, Entity target) {
        if (player.world.isRemote || !(target instanceof EntityLivingBase)) return true;
        EntityLivingBase victim = (EntityLivingBase) target;
        if (GameEvents.isManiac(player) || GameEvents.isDowned(player) || !GameEvents.isManiac(victim)) return true;
        if (stack.getMetadata() == 1) {
            player.sendStatusMessage(new TextComponentTranslation("maniak.msg.battery"), true);
            return true;
        }
        GameEvents.stun(victim);
        stack.setItemDamage(1);
        return true;
    }
}
