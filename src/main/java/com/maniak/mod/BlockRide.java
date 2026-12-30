package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;

/** Base of the ferris wheel. It turns while a repaired generator stands close by. */
public class BlockRide extends Block {
    public static final PropertyBool ACTIVE = PropertyBool.create("active");
    public static final PropertyBool ALONG_X = PropertyBool.create("along_x");

    public BlockRide() {
        super(Material.IRON);
        setHardness(30F);
        setResistance(6000000F);
        setDefaultState(blockState.getBaseState().withProperty(ACTIVE, false).withProperty(ALONG_X, true));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, ACTIVE, ALONG_X);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (state.getValue(ACTIVE) ? 1 : 0) | (state.getValue(ALONG_X) ? 2 : 0);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(ACTIVE, (meta & 1) != 0).withProperty(ALONG_X, (meta & 2) != 0);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing side, float x, float y, float z,
                                            int meta, EntityLivingBase placer, EnumHand hand) {
        // the wheel faces whoever placed it
        return getDefaultState().withProperty(ALONG_X, placer.getHorizontalFacing().getAxis() == EnumFacing.Axis.Z);
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        if (world.isRemote) return;
        ManiakData data = ManiakData.get(world);
        data.rides.add(pos.toImmutable());
        data.markDirty();
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            ManiakData data = ManiakData.get(world);
            data.rides.remove(pos);
            data.markDirty();
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileFerris();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing side, float x, float y, float z) {
        if (world.isRemote || hand != EnumHand.MAIN_HAND) return true;
        if (!state.getValue(ACTIVE)) {
            player.sendStatusMessage(new TextComponentTranslation("maniak.msg.ride.off"), true);
        } else if (!player.isRiding()) {
            EntityRide.board(world, pos, state.getValue(ALONG_X), player);
        }
        return true;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }
}
