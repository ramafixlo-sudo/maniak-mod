package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** The walkable part of the boarding stairs of the ferris wheel. The wheel draws it. */
public class BlockStep extends Block {
    public static final PropertyBool LOW = PropertyBool.create("low");

    public BlockStep() {
        super(Material.IRON);
        setBlockUnbreakable();
        setResistance(6000000F);
        setDefaultState(blockState.getBaseState().withProperty(LOW, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, LOW);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(LOW) ? 1 : 0;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(LOW, meta == 1);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return new AxisAlignedBB(0, 0, 0, 1, state.getValue(LOW) ? 0.5 : 1, 1);
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.INVISIBLE;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    /** Clicking the platform is as good as clicking the wheel. */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing side, float x, float y, float z) {
        for (BlockPos near : BlockPos.getAllInBox(pos.add(-2, 0, -2), pos.add(2, 0, 2))) {
            IBlockState wheel = world.getBlockState(near);
            if (wheel.getBlock() == ManiakMod.ferris) {
                return wheel.getBlock().onBlockActivated(world, near, wheel, player, hand, side, x, y, z);
            }
        }
        return false;
    }
}
