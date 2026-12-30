package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** One block that runs a whole list of commands, on a redstone pulse or from its window. */
public class BlockMacro extends Block {
    public BlockMacro() {
        super(Material.IRON);
        setBlockUnbreakable();
        setResistance(6000000F);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileMacro();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing side, float x, float y, float z) {
        // same rule as for vanilla command blocks
        if (!player.canUseCommandBlock()) return false;
        if (world.isRemote) ManiakMod.proxy.openMacro(pos);
        return true;
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        if (world.isRemote) return;
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileMacro) ((TileMacro) te).redstone(world.isBlockPowered(pos));
    }
}
