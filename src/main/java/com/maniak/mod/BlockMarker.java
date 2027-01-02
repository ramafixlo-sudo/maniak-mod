package com.maniak.mod;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumParticleTypes;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;

/** Loot spawn point (thin mat) or maniac spawn altar (full block). */
public class BlockMarker extends Block {
    private final boolean loot;
    private final AxisAlignedBB box;

    public BlockMarker(boolean loot) {
        super(Material.IRON);
        this.loot = loot;
        this.box = new AxisAlignedBB(0, 0, 0, 1, loot ? 0.0625 : 1, 1);
        setBlockUnbreakable();
        if (!loot) setLightLevel(0.7F);
        setResistance(6000000F);
    }

    /**
     * Creative: right click opens the list of items this spot spawns (empty list = random loot).
     * Shift + right click with an empty hand switches between "all of them" and "one of them".
     */
    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing side, float x, float y, float z) {
        if (!loot || !player.isCreative()) return false;
        if (world.isRemote || hand != EnumHand.MAIN_HAND) return true;
        ManiakData data = ManiakData.get(world);
        if (player.isSneaking()) {
            boolean one = !data.lootOneOf.remove(pos);
            if (one) data.lootOneOf.add(pos.toImmutable());
            data.markDirty();
            player.sendStatusMessage(new TextComponentTranslation(one ? "maniak.msg.lootone" : "maniak.msg.lootall"), true);
        } else {
            player.openGui(ManiakMod.instance, GuiHandler.LOOT, world, pos.getX(), pos.getY(), pos.getZ());
        }
        return true;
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
            data.lootItems.remove(pos);
            data.lootOneOf.remove(pos);
            data.markDirty();
        }
        super.breakBlock(world, pos, state);
    }

    /** Fire on the four horns and smoke rising from the seal. */
    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random random) {
        if (loot) return;
        for (int i = 0; i < 4; i++) {
            world.spawnParticle(EnumParticleTypes.FLAME, pos.getX() + (i % 2 == 0 ? 0.094 : 0.906),
                    pos.getY() + 1.3, pos.getZ() + (i < 2 ? 0.094 : 0.906), 0, 0.005, 0);
        }
        world.spawnParticle(random.nextInt(4) == 0 ? EnumParticleTypes.LAVA : EnumParticleTypes.SMOKE_NORMAL,
                pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 1.05,
                pos.getZ() + 0.2 + random.nextDouble() * 0.6, 0, 0.02, 0);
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
