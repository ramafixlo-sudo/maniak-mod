package com.maniak.mod;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import javax.annotation.Nullable;
import java.util.List;

/** Petrol can holding 100-200% of fuel. */
public class ItemCanister extends Item {
    public ItemCanister() {
        setMaxStackSize(1);
    }

    public static ItemStack create(int fuel) {
        ItemStack stack = new ItemStack(ManiakMod.canister);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("fuel", fuel);
        stack.setTagCompound(tag);
        return stack;
    }

    /** A can from /give or creative has no tag and counts as 100%. */
    public static int fuel(ItemStack stack) {
        return stack.hasTagCompound() ? stack.getTagCompound().getInteger("fuel") : 100;
    }

    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(fuel(stack) + "%");
    }
}
