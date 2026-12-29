package com.maniak.mod;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;

import java.util.ArrayList;
import java.util.List;

/** A 9 slot chest window: whatever the admin puts in is what the loot spot spawns. */
public class LootMenu extends InventoryBasic {
    private final ManiakData data;
    private final BlockPos pos;

    public LootMenu(ManiakData data, BlockPos pos) {
        super("maniak.loot.title", false, 9);
        this.data = data;
        this.pos = pos.toImmutable();
        List<ItemStack> stacks = data.lootItems.get(pos);
        if (stacks != null) {
            for (int i = 0; i < Math.min(9, stacks.size()); i++) setInventorySlotContents(i, stacks.get(i).copy());
        }
    }

    @Override
    public void closeInventory(EntityPlayer player) {
        super.closeInventory(player);
        List<ItemStack> stacks = new ArrayList<ItemStack>();
        for (int i = 0; i < getSizeInventory(); i++) {
            if (!getStackInSlot(i).isEmpty()) stacks.add(getStackInSlot(i).copy());
        }
        if (stacks.isEmpty()) data.lootItems.remove(pos);
        else data.lootItems.put(pos, stacks);
        data.markDirty();
    }
}
