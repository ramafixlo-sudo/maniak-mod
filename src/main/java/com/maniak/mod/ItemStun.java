package com.maniak.mod;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.text.TextComponentTranslation;

/** Survivors hit the maniac with it. */
public class ItemStun extends Item {
    public ItemStun() {
        setMaxStackSize(1);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, EntityPlayer player, Entity target) {
        if (player.world.isRemote || !(target instanceof EntityPlayer)) return true;
        EntityPlayer victim = (EntityPlayer) target;
        if (GameEvents.isManiac(player) || !GameEvents.isManiac(victim)
                || player.getCooldownTracker().hasCooldown(this)) return true;
        int ticks = ManiakConfig.stunSeconds * 20;
        victim.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, ticks, 10, false, false));
        victim.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, ticks, 0, false, false));
        victim.addPotionEffect(new PotionEffect(MobEffects.JUMP_BOOST, ticks, 128, false, false));
        victim.getEntityData().setLong("maniakStun", victim.world.getTotalWorldTime() + ticks);
        victim.sendStatusMessage(new TextComponentTranslation("maniak.msg.stunned"), true);
        player.getCooldownTracker().setCooldown(this, ManiakConfig.stunCooldownSeconds * 20);
        return true;
    }
}
