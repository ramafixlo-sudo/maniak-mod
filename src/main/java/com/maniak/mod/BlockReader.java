package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;

/** Card reader: gives a redstone signal for five seconds to whoever shows the key card. */
public class BlockReader extends Block {
    public static final PropertyBool ON = PropertyBool.create("on");

    public BlockReader() {
        super(Material.IRON);
        setBlockUnbreakable();
        setResistance(6000000F);
        setDefaultState(blockState.getBaseState().withProperty(ON, false));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, ON);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(ON) ? 1 : 0;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(ON, meta == 1);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing side, float x, float y, float z) {
        if (world.isRemote || hand != EnumHand.MAIN_HAND) return true;
        if (player.getHeldItem(hand).getItem() != ManiakMod.keycard) {
            player.sendStatusMessage(new TextComponentTranslation("maniak.msg.needcard"), true);
            world.playSound(null, pos, SoundEvents.BLOCK_NOTE_BASS, SoundCategory.BLOCKS, 1F, 0.6F);
        } else if (!swipe(world, pos) && !state.getValue(ON)) {
            player.sendStatusMessage(new TextComponentTranslation("maniak.msg.radio.locked"), true);
        }
        return true;
    }

    /** A valid card was shown: five seconds of redstone, once every task is done. */
    public boolean swipe(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        ManiakData data = ManiakData.get(world);
        if (state.getBlock() != this || state.getValue(ON) || !data.machines.isEmpty() && !data.allDone()) return false;
        set(world, pos, true);
        world.scheduleUpdate(pos, this, 100);
        world.playSound(null, pos, SoundEvents.BLOCK_NOTE_PLING, SoundCategory.BLOCKS, 1F, 1.6F);
        return true;
    }

    private void set(World world, BlockPos pos, boolean on) {
        world.setBlockState(pos, getDefaultState().withProperty(ON, on), 3);
        world.notifyNeighborsOfStateChange(pos, this, false);
        for (EnumFacing f : EnumFacing.values()) world.notifyNeighborsOfStateChange(pos.offset(f), this, false);
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        if (state.getValue(ON)) set(world, pos, false);
    }

    @Override
    public boolean canProvidePower(IBlockState state) {
        return true;
    }

    @Override
    public int getWeakPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return state.getValue(ON) ? 15 : 0;
    }

    @Override
    public int getStrongPower(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return getWeakPower(state, world, pos, side);
    }
}
