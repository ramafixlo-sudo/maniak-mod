package com.maniak.mod;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

/** Right click items: heals, cross, maniac abilities, accessories. */
public class ItemUse extends Item {
    public enum Kind { BANDAGE, MEDKIT, CROSS, PHASE, SCREAM, HORNS, MASK, BACKPACK, HEADLAMP, REAPER, CHAINSAW, PEPPER }

    public final Kind kind;

    public ItemUse(Kind kind) {
        this.kind = kind;
        setMaxStackSize(1);
    }

    /** The cross works by hitting the maniac with it. */
    @Override
    public boolean onLeftClickEntity(ItemStack stack, EntityPlayer player, Entity target) {
        if (kind == Kind.REAPER) {
            if (!player.world.isRemote) GameEvents.use((EntityPlayerMP) player, this);
            return true;
        }
        if (kind != Kind.CROSS) return false; // the chainsaw hits like any weapon
        if (!player.world.isRemote && target instanceof EntityLivingBase
                && GameEvents.exorcise(player, (EntityLivingBase) target) && !player.isCreative()) {
            stack.shrink(1);
        }
        return true;
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!world.isRemote && GameEvents.use((EntityPlayerMP) player, this) && !player.isCreative()) {
            stack.shrink(1);
        }
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }
}
