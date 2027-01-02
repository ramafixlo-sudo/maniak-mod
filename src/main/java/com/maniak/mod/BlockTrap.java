package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

import java.util.ArrayList;
import java.util.Random;

/** A trap of the maniac lying on the floor. It snaps once and disappears a few seconds later. */
public class BlockTrap extends Block {
    public enum Kind { BEAR, NET, GAS, ALARM }

    public static final PropertyBool SPRUNG = PropertyBool.create("sprung");
    public final Kind kind;

    public BlockTrap(Kind kind) {
        super(Material.CIRCUITS);
        this.kind = kind;
        setHardness(2F);
        setResistance(6000000F);
        setDefaultState(blockState.getBaseState().withProperty(SPRUNG, false));
    }

    /** Removes every trap of every world, for a new round. */
    static void clear(MinecraftServer server) {
        for (WorldServer world : server.worlds) {
            ManiakData data = ManiakData.get(world);
            for (BlockPos pos : new ArrayList<BlockPos>(data.traps)) {
                if (world.getBlockState(pos).getBlock() instanceof BlockTrap) world.setBlockToAir(pos);
            }
            data.traps.clear();
            data.markDirty();
        }
    }

    @Override
    public void onEntityCollidedWithBlock(World world, BlockPos pos, IBlockState state, Entity entity) {
        if (world.isRemote || state.getValue(SPRUNG) || !(entity instanceof EntityLivingBase)) return;
        if (GameEvents.trapped((EntityLivingBase) entity, kind, pos)) {
            world.setBlockState(pos, state.withProperty(SPRUNG, true), 3);
            world.scheduleUpdate(pos, this, 100);
        }
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        if (state.getValue(SPRUNG)) world.setBlockToAir(pos);
    }

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        if (world.isRemote) return;
        ManiakData data = ManiakData.get(world);
        data.traps.add(pos.toImmutable());
        data.markDirty();
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        if (!world.isRemote) {
            ManiakData data = ManiakData.get(world);
            data.traps.remove(pos);
            data.markDirty();
        }
        super.breakBlock(world, pos, state);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        if (world.getBlockState(pos.down()).getBlock() == Blocks.AIR) world.setBlockToAir(pos);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.AIR;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, SPRUNG);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(SPRUNG) ? 1 : 0;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(SPRUNG, meta == 1);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return new AxisAlignedBB(0.05, 0, 0.05, 0.95, 0.2, 0.95);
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
