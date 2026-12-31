package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Where one survivor appears when a round starts. */
public class BlockPlayerSpawn extends Block {
    public BlockPlayerSpawn() {
        super(Material.IRON);
        setBlockUnbreakable();
        setResistance(6000000F);
        setLightLevel(0.6F);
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
}
