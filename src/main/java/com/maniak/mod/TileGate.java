package com.maniak.mod;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;

/** Sits in the bottom middle cell of a gate and draws the whole thing. */
public class TileGate extends TileEntity {
    /** Client animation: when the current swing started, and the state it goes to. */
    public long changed;
    public boolean wasOpen, seen;

    @Override
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(pos).grow(4, 6, 4);
    }
}
