package com.maniak.mod;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

/** A bot's nine slots above the admin's own inventory. */
public class ContainerBot extends Container {
    public final EntityBot bot;
    public final int[] timers = new int[EntityBot.SLOTS];

    public ContainerBot(EntityPlayer player, EntityBot bot) {
        this.bot = bot;
        for (int i = 0; i < EntityBot.SLOTS; i++) addSlotToContainer(new Slot(bot.items, i, 8 + i * 18, 40));
        for (int row = 0; row < 3; row++) {
            for (int i = 0; i < 9; i++) addSlotToContainer(new Slot(player.inventory, 9 + row * 9 + i, 8 + i * 18, 76 + row * 18));
        }
        for (int i = 0; i < 9; i++) addSlotToContainer(new Slot(player.inventory, i, 8 + i * 18, 134));
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return bot.isEntityAlive() && player.isCreative() && player.getDistanceSq(bot) < 64;
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        for (IContainerListener listener : listeners) {
            for (int i = 0; i < EntityBot.SLOTS; i++) listener.sendWindowProperty(this, i, bot.timers[i]);
        }
    }

    @Override
    public void updateProgressBar(int id, int data) {
        if (id >= 0 && id < timers.length) timers[id] = data;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack();
        ItemStack copy = stack.copy();
        boolean toBot = index >= EntityBot.SLOTS;
        if (!mergeItemStack(stack, toBot ? 0 : EntityBot.SLOTS, toBot ? EntityBot.SLOTS : inventorySlots.size(), false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.putStack(ItemStack.EMPTY);
        else slot.onSlotChanged();
        return copy;
    }
}
