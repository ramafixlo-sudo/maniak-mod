package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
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
        this.box = new AxisAlignedBB(0, 0, 0, 1, loot ? 0.0625 : 0.5, 1);
        setBlockUnbreakable();
        setResistance(6000000F);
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
