package com.maniak.mod;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.SoundEvents;
import net.minecraft.util.SoundCategory;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.text.TextComponentTranslation;

/** One hit, then the battery is dead (metadata 1) and it can only be thrown away. */
public class ItemStun extends Item {
    public ItemStun() {
        setMaxStackSize(1);
        setHasSubtypes(true);
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return super.getUnlocalizedName() + (stack.getMetadata() == 1 ? "_dead" : "");
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, EntityPlayer player, Entity target) {
        if (player.world.isRemote || !(target instanceof EntityLivingBase)) return true;
        EntityLivingBase victim = (EntityLivingBase) target;
        if (GameEvents.isManiac(player) || GameEvents.isDowned(player) || !GameEvents.isManiac(victim)) return true;
        if (stack.getMetadata() == 1) {
            player.sendStatusMessage(new TextComponentTranslation("maniak.msg.battery"), true);
            return true;
        }
        int ticks = ManiakConfig.stunSeconds * 20;
        victim.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, ticks, 0, false, false));
        GameEvents.freeze(victim, ticks);
        Capture.drop(victim);
        GameEvents.electrocute(victim, ticks);
        if (victim instanceof EntityPlayer) {
            ((EntityPlayer) victim).sendStatusMessage(new TextComponentTranslation("maniak.msg.stunned"), true);
        }
        player.world.playSound(null, victim.getPosition(), SoundEvents.ENTITY_LIGHTNING_IMPACT, SoundCategory.PLAYERS, 0.8F, 1.6F);
        stack.setItemDamage(1);
        return true;
    }
}
