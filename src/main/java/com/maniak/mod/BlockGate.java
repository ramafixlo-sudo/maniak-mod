package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** One invisible cell of the 5x5 gate. The doors are drawn by the master cell. */
public class BlockGate extends Block {
    public static final PropertyBool OPEN = PropertyBool.create("open");
    public static final PropertyBool MASTER = PropertyBool.create("master");
    /** True when the 5 wide side runs along X. */
    public static final PropertyBool XAXIS = PropertyBool.create("xaxis");

    public BlockGate() {
        super(Material.IRON);
        setBlockUnbreakable();
        setResistance(6000000F);
        setDefaultState(blockState.getBaseState().withProperty(OPEN, false).withProperty(MASTER, false)
                .withProperty(XAXIS, true));
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return state.getValue(MASTER);
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileGate();
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            ManiakData data = ManiakData.get(world);
            data.gates.add(pos.toImmutable());
            data.markDirty();
        }
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            ManiakData data = ManiakData.get(world);
            data.gates.remove(pos);
            data.markDirty();
        }
        super.breakBlock(world, pos, state);
    }

    /** Breaking one cell in creative removes the whole gate. */
    @Override
    public void onBlockHarvested(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        if (world.isRemote) return;
        for (EnumFacing f : EnumFacing.values()) {
            BlockPos next = pos.offset(f);
            IBlockState other = world.getBlockState(next);
            if (other.getBlock() == this) {
                world.setBlockToAir(next);
                onBlockHarvested(world, next, other, player);
            }
        }
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.getValue(OPEN) ? NULL_AABB : FULL_BLOCK_AABB;
    }

    @Override
    public boolean canCollideCheck(IBlockState state, boolean hitIfLiquid) {
        return !state.getValue(OPEN);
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

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, new IProperty[]{OPEN, MASTER, XAXIS});
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return (state.getValue(OPEN) ? 1 : 0) | (state.getValue(MASTER) ? 2 : 0) | (state.getValue(XAXIS) ? 4 : 0);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(OPEN, (meta & 1) != 0).withProperty(MASTER, (meta & 2) != 0)
                .withProperty(XAXIS, (meta & 4) != 0);
    }
}
