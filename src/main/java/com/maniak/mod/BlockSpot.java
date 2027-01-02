package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Set;

/** A remembered place: neutral spawn, helicopter pad or radio station. */
public class BlockSpot extends Block {
    public enum Kind { NEUTRAL, HELIPAD, RADIO }

    private final Kind kind;

    public BlockSpot(Kind kind) {
        super(Material.IRON);
        this.kind = kind;
        setBlockUnbreakable();
        setResistance(6000000F);
        setLightLevel(kind == Kind.RADIO ? 0.4F : 0.7F);
    }

    private Set<BlockPos> set(ManiakData data) {
        return kind == Kind.NEUTRAL ? data.neutral : kind == Kind.HELIPAD ? data.helipads : data.radios;
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        if (world.isRemote) return;
        ManiakData data = ManiakData.get(world);
        set(data).add(pos.toImmutable());
        data.markDirty();
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            ManiakData data = ManiakData.get(world);
            set(data).remove(pos);
            data.markDirty();
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing side, float x, float y, float z) {
        if (kind != Kind.RADIO) return false;
        if (world.isRemote && hand == EnumHand.MAIN_HAND) ManiakMod.proxy.openRadio();
        return true;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return kind == Kind.RADIO ? FULL_BLOCK_AABB : new AxisAlignedBB(0, 0, 0, 1, 0.125, 1);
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
