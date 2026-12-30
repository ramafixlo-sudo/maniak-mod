package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

/** Where one survivor appears when a round starts. */
public class BlockPlayerSpawn extends Block {
    private static final AxisAlignedBB BOX = new AxisAlignedBB(0, 0, 0, 1, 0.0625, 1);

    public BlockPlayerSpawn() {
        super(Material.IRON);
        setBlockUnbreakable();
        setResistance(6000000F);
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        if (world.isRemote) return;
        ManiakData data = ManiakData.get(world);
        data.playerSpawns.add(pos.toImmutable());
        data.markDirty();
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            ManiakData data = ManiakData.get(world);
            data.playerSpawns.remove(pos);
            data.markDirty();
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return BOX;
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
