package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** Loot spawn point (thin mat) or maniac spawn plate (slab). */
public class BlockMarker extends Block {
    private final boolean loot;
    private final AxisAlignedBB box;

    public BlockMarker(boolean loot) {
        super(Material.IRON);
        this.loot = loot;
        this.box = new AxisAlignedBB(0, 0, 0, 1, loot ? 0.0625 : 1, 1);
        setBlockUnbreakable();
        setResistance(6000000F);
    }

    /** Creative: right click with an item to make this spot spawn it, with an empty hand to make it random. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing side, float x, float y, float z) {
        if (!loot || !player.isCreative()) return false;
        if (world.isRemote || hand != EnumHand.MAIN_HAND) return true;
        ManiakData data = ManiakData.get(world);
        ItemStack held = player.getHeldItemMainhand();
        if (held.isEmpty()) {
            data.lootItems.remove(pos);
            player.sendStatusMessage(new TextComponentTranslation("maniak.msg.lootrandom"), true);
        } else {
            ItemStack copy = held.copy();
            copy.setCount(1);
            data.lootItems.put(pos.toImmutable(), copy);
            player.sendStatusMessage(new TextComponentTranslation("maniak.msg.lootset", copy.getDisplayName()), true);
        }
        data.markDirty();
        return true;
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        if (world.isRemote) return;
        ManiakData data = ManiakData.get(world);
        (loot ? data.loot : data.spawns).add(pos.toImmutable());
        data.markDirty();
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            ManiakData data = ManiakData.get(world);
            (loot ? data.loot : data.spawns).remove(pos);
            data.lootItems.remove(pos);
            data.markDirty();
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return box;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }
}
