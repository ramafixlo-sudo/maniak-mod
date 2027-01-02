package com.maniak.mod;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/** Sets a trap on the floor and then has to recharge. Only a few of each kind can lie around. */
public class ItemTrap extends Item {
    private final BlockTrap trap;

    public ItemTrap(BlockTrap trap) {
        this.trap = trap;
        setMaxStackSize(1);
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand, EnumFacing side,
                                      float x, float y, float z) {
        BlockPos at = pos.offset(side);
        if (side != EnumFacing.UP || !world.isAirBlock(at) || !world.getBlockState(pos).isSideSolid(world, pos, side)) {
            return EnumActionResult.FAIL;
        }
        if (world.isRemote) return EnumActionResult.SUCCESS;
        if (!player.isCreative() && !GameEvents.isManiac(player)) {
            player.sendStatusMessage(new TextComponentTranslation("maniak.msg.maniaconly"), true);
            return EnumActionResult.FAIL;
        }
        if (player.getCooldownTracker().hasCooldown(this) || !place(world, at)) return EnumActionResult.FAIL;
        player.getCooldownTracker().setCooldown(this, ManiakConfig.trapCooldownSeconds * 20);
        return EnumActionResult.SUCCESS;
    }

    /** Lays the trap on a free spot with something solid under it; the oldest one goes when there are too many. */
    boolean place(World world, BlockPos at) {
        if (!world.isAirBlock(at) || !world.getBlockState(at.down()).isSideSolid(world, at.down(), EnumFacing.UP)) return false;
        ManiakData data = ManiakData.get(world);
        List<BlockPos> same = new ArrayList<BlockPos>();
        for (BlockPos other : data.traps) {
            if (world.getBlockState(other).getBlock() == trap) same.add(other);
        }
        while (same.size() >= ManiakConfig.trapLimit) world.setBlockToAir(same.remove(0));
        world.setBlockState(at, trap.getDefaultState(), 3);
        world.playSound(null, at, SoundEvents.BLOCK_IRON_TRAPDOOR_CLOSE, SoundCategory.BLOCKS, 0.8F, 0.7F);
        return true;
    }
}
