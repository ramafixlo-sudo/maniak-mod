package com.maniak.mod;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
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
    /** Set by BotBrain: this tick's walk is taken, the saw is running, the bot became the maniac. */
    boolean walking, turned;
    int sawTicks;
    ItemStack inHand = ItemStack.EMPTY;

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
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).setBaseValue(0.28);
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(32);
    }

    @Override
    public void onLivingUpdate() {
        super.onLivingUpdate();
        if (world.isRemote) return;
        if (GameEvents.isDowned(this)) {
            getNavigator().clearPath();
            sawTicks = 0;
            // struggle out of the sack or off the hook like a player mashing the key
            if (ticksExisted % 20 == 0) Capture.escape(this);
            return;
        }
        BotBrain.tick(this);
        // show the saw while it runs, else the last thing used, else the first thing carried
        ItemStack shown = sawTicks > 0 ? new ItemStack(ManiakMod.chainsaw) : inHand;
        boolean kept = false;
        ItemStack first = ItemStack.EMPTY;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (first.isEmpty()) first = stack;
            kept |= !stack.isEmpty() && stack.getItem() == shown.getItem();
        }
        if (!kept) shown = first;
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
        tag.setBoolean("botTurned", turned);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        turned = tag.getBoolean("botTurned");
        NBTTagList list = tag.getTagList("botItems", 10);
        for (int i = 0; i < SLOTS && i < list.tagCount(); i++) {
            items.setInventorySlotContents(i, new ItemStack(list.getCompoundTagAt(i)));
        }
    }
}
