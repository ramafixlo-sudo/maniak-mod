package com.maniak.mod;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumHand;
import net.minecraft.world.World;

/** Test dummy "Bot_N" that the game rules treat like a player. It uses what it is given. */
public class EntityBot extends EntityLiving {
    public static final int SLOTS = 9, DELAY = 200;
    public final InventoryBasic items = new InventoryBasic("bot", false, SLOTS);
    /** Ticks each slot has held its item. */
    public final int[] timers = new int[SLOTS];

    public EntityBot(World world) {
        super(world);
        setSize(0.6F, 1.8F);
        enablePersistence();
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    /** A creative player right clicks a bot to open its inventory. */
    @Override
    protected boolean processInteract(EntityPlayer player, EnumHand hand) {
        if (!player.isCreative() || hand != EnumHand.MAIN_HAND) return false;
        if (!world.isRemote) player.openGui(ManiakMod.instance, GuiHandler.BOT, world, getEntityId(), 0, 0);
        return true;
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (world.isRemote || GameEvents.isDowned(this)) return;
        ItemStack shown = ItemStack.EMPTY;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (stack.isEmpty()) {
                timers[i] = 0;
                continue;
            }
            if (shown.isEmpty()) shown = stack;
            if (++timers[i] >= DELAY) {
                timers[i] = 0;
                if (GameEvents.botUse(this, stack)) stack.shrink(1);
                swingArm(EnumHand.MAIN_HAND);
            }
        }
        if (!ItemStack.areItemStacksEqual(getHeldItemMainhand(), shown)) {
            setItemStackToSlot(EntityEquipmentSlot.MAINHAND, shown.copy());
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < SLOTS; i++) list.appendTag(items.getStackInSlot(i).writeToNBT(new NBTTagCompound()));
        tag.setTag("botItems", list);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        NBTTagList list = tag.getTagList("botItems", 10);
        for (int i = 0; i < SLOTS && i < list.tagCount(); i++) {
            items.setInventorySlotContents(i, new ItemStack(list.getCompoundTagAt(i)));
        }
    }
}
