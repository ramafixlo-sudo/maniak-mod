package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/**
 * The hidden heart of the ferris wheel: only the wheel and its stairs are seen. It turns while a
 * repaired generator stands close by.
 */
public class BlockRide extends Block {
    public static final PropertyBool ACTIVE = PropertyBool.create("active");
    public static final PropertyBool ALONG_X = PropertyBool.create("along_x");
    /** Stairs on the positive side of the other axis. */
    public static final PropertyBool POSITIVE = PropertyBool.create("positive");

    public BlockRide() {
        super(Material.IRON);
        setHardness(30F);
        setResistance(6000000F);
        setDefaultState(blockState.getBaseState().withProperty(ACTIVE, false).withProperty(ALONG_X, true)
                .withProperty(POSITIVE, true));
    }

    public static EnumFacing stairs(IBlockState state) {
        boolean positive = state.getValue(POSITIVE);
        if (state.getValue(ALONG_X)) return positive ? EnumFacing.SOUTH : EnumFacing.NORTH;
        return positive ? EnumFacing.EAST : EnumFacing.WEST;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, ACTIVE, ALONG_X, POSITIVE);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (state.getValue(ACTIVE) ? 1 : 0) | (state.getValue(ALONG_X) ? 2 : 0) | (state.getValue(POSITIVE) ? 4 : 0);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(ACTIVE, (meta & 1) != 0).withProperty(ALONG_X, (meta & 2) != 0)
                .withProperty(POSITIVE, (meta & 4) != 0);
    }

    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing side, float x, float y, float z,
                                            int meta, EntityLivingBase placer, EnumHand hand) {
        // the wheel faces whoever placed it, and the stairs come towards them
        EnumFacing to = placer.getHorizontalFacing().getOpposite();
        return getDefaultState().withProperty(ALONG_X, to.getAxis() == EnumFacing.Axis.Z)
                .withProperty(POSITIVE, to.getAxisDirection() == EnumFacing.AxisDirection.POSITIVE);
    }

    private static void stairsAt(World world, BlockPos pos, IBlockState state, boolean build) {
        EnumFacing to = stairs(state), right = to.rotateY();
        for (int out = 1; out <= 2; out++) {
            for (int side = -1; side <= 1; side++) {
                BlockPos p = pos.offset(to, out).offset(right, side);
                IBlockState there = world.getBlockState(p);
                if (build && there.getBlock().isReplaceable(world, p)) {
                    world.setBlockState(p, ManiakMod.step.getDefaultState().withProperty(BlockStep.LOW, out == 2), 3);
                } else if (!build && there.getBlock() == ManiakMod.step) {
                    world.setBlockToAir(p);
                }
            }
        }
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        if (world.isRemote) return;
        ManiakData data = ManiakData.get(world);
        // switching the wheel on and off comes through here too
        if (data.rides.add(pos.toImmutable())) stairsAt(world, pos, state, true);
        data.markDirty();
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            ManiakData data = ManiakData.get(world);
            data.rides.remove(pos);
            data.markDirty();
            stairsAt(world, pos, state, false);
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
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.INVISIBLE;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return new AxisAlignedBB(0, 0, 0, 1, 0.125, 1);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return NULL_AABB;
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
