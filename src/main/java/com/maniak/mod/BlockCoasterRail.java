package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.block.BlockRail;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

/** Coaster track: shapes like a rail, but may hang in the air. A powered track gets a whole train. */
public class BlockCoasterRail extends BlockRail {
    public BlockCoasterRail() {
        super();
        setHardness(0.7F);
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return world.getBlockState(pos).getBlock().isReplaceable(world, pos);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        // no support needed, so nothing pops off
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        if (world.isRemote) return;
        ManiakData data = ManiakData.get(world);
        data.rails.add(pos.toImmutable());
        data.markDirty();
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            ManiakData data = ManiakData.get(world);
            data.rails.remove(pos);
            data.markDirty();
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing side, float x, float y, float z) {
        // building goes on with a rail in the hand
        if (player.getHeldItem(hand).getItem() == Item.getItemFromBlock(this)) return false;
        if (world.isRemote || hand != EnumHand.MAIN_HAND || player.isRiding()) return true;
        // tracks from older versions are learned on the first click
        ManiakData.get(world).rails.add(pos.toImmutable());
        if (!EntityCoaster.board(world, pos, player)) {
            player.sendStatusMessage(new TextComponentTranslation("maniak.msg.ride.off"), true);
        }
        return true;
    }
}
