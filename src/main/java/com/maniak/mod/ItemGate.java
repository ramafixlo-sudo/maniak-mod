package com.maniak.mod;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

/** Click the floor in the middle of a 5 wide, 5 tall opening. */
public class ItemGate extends Item {
    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World world, BlockPos pos, EnumHand hand,
                                      EnumFacing side, float x, float y, float z) {
        if (world.isRemote) return EnumActionResult.SUCCESS;
        if (!player.isCreative()) return EnumActionResult.FAIL;
        BlockPos base = pos.offset(side);
        EnumFacing right = player.getHorizontalFacing().rotateY();
        for (int w = -2; w <= 2; w++) {
            for (int h = 0; h < 5; h++) {
                BlockPos p = base.offset(right, w).up(h);
                if (!world.getBlockState(p).getBlock().isReplaceable(world, p)) {
                    player.sendStatusMessage(new TextComponentTranslation("maniak.msg.nospace"), true);
                    return EnumActionResult.FAIL;
                }
            }
        }
        for (int w = -2; w <= 2; w++) {
            for (int h = 0; h < 5; h++) {
                world.setBlockState(base.offset(right, w).up(h), ManiakMod.gate.getDefaultState()
                        .withProperty(BlockGate.MASTER, w == 0 && h == 0)
                        .withProperty(BlockGate.XAXIS, right.getAxis() == EnumFacing.Axis.X), 3);
            }
        }
        return EnumActionResult.SUCCESS;
    }
}
