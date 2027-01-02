package com.maniak.mod;

import net.minecraft.entity.player.EntityPlayer;

public class CommonProxy {
    public void preInit() {
    }

    public void init() {
    }

    public void lobby(PacketLobby message) {
    }

    public void openMacro(net.minecraft.util.math.BlockPos pos) {
    }

    public Object gui(int id, net.minecraft.entity.player.EntityPlayer player, net.minecraft.entity.Entity target) {
        return null;
    }

    public void openRadio() {
    }

    public void openPanel() {
    }

    public void openWardrobe() {
    }

    public void state(PacketState message) {
    }

    public void effect(PacketEffect message) {
    }

    public boolean isCrawling(EntityPlayer player) {
        return false;
    }
}
