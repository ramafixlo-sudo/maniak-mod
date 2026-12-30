package com.maniak.mod;

import net.minecraft.entity.player.EntityPlayer;

public class CommonProxy {
    public void preInit() {
    }

    public void init() {
    }

    public void lobby(PacketLobby message) {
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
