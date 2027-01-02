package com.maniak.mod;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;

/** What the maniac starts the round with. Only creative players can open it. */
public class KitMenu extends InventoryBasic {
    private final ManiakData data;

    public KitMenu(ManiakData data) {
        super("maniak.kit.title", false, 9);
        this.data = data;
        for (int i = 0; i < Math.min(9, data.kit.size()); i++) setInventorySlotContents(i, data.kit.get(i).copy());
    }

    @Override
    public boolean isUsableByPlayer(EntityPlayer player) {
        return player.isCreative();
    }

    @Override
    public void closeInventory(EntityPlayer player) {
        super.closeInventory(player);
        if (!player.isCreative()) return;
        data.kit.clear();
        for (int i = 0; i < getSizeInventory(); i++) {
            if (!getStackInSlot(i).isEmpty()) data.kit.add(getStackInSlot(i).copy());
        }
        data.markDirty();
    }
}
