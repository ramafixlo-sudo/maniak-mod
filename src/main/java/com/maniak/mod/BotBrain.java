package com.maniak.mod;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.WorldServer;

import java.util.Map;

/**
 * What a bot does with its nine slots. Every item waits ten seconds, then the bot walks to whatever the item
 * is meant for, uses it and waits out the same cooldown a player would. With a tool of the maniac in its
 * inventory the bot plays the maniac, otherwise a survivor.
 */
public class BotBrain {
    private static final int RETRY = 10;

    static void tick(EntityBot bot) {
        team(bot);
        ManiakData.Rec rec = ManiakData.global().rec(bot.getUniqueID());
        if (rec.dead) return;
        if (GameEvents.isFrozen(bot)) {
            bot.getNavigator().clearPath();
            if (bot.ticksExisted % 10 == 0) GameEvents.pry(bot);
            return;
        }
        bot.walking = false;
        boolean carrying = Capture.state(bot) == Capture.CARRIER;
        if (bot.sawTicks > 0) saw(bot);
        // a full sack comes first: straight to a hook
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < EntityBot.SLOTS; i++) {
                ItemStack stack = bot.items.getStackInSlot(i);
                boolean sack = stack.getItem() == ManiakMod.sack;
                if (pass == 0 != (carrying && sack)) continue;
                if (stack.isEmpty()) {
                    bot.timers[i] = 0;
                    continue;
                }
                if (++bot.timers[i] < EntityBot.DELAY) continue;
                ItemStack used = stack.copy();
                // hands are full while somebody is in the sack
                int cooldown = carrying && !sack ? 0 : use(bot, stack);
                if (cooldown > 0) {
                    bot.timers[i] = EntityBot.DELAY - cooldown;
                    bot.inHand = used;
                    bot.swingArm(EnumHand.MAIN_HAND);
                } else {
                    bot.timers[i] = EntityBot.DELAY - RETRY;
                }
            }
        }
        // empty handed or not, a survivor helps a friend up
        if (!bot.walking && !GameEvents.isManiac(bot)) {
            EntityLivingBase friend = downed(bot, 10);
            if (friend != null && reach(bot, friend, 2)) GameEvents.lift(bot, friend);
        }
    }

    /** Maniac tools in the inventory turn the bot into the maniac, taking them away turns it back. */
    private static void team(EntityBot bot) {
        boolean tools = false;
        for (int i = 0; i < EntityBot.SLOTS; i++) {
            tools |= GameEvents.isManiacTool(bot.items.getStackInSlot(i).getItem());
        }
        Scoreboard board = bot.world.getScoreboard();
        if (tools && !GameEvents.isManiac(bot)) {
            board.addPlayerToTeam(bot.getName(), GameEvents.MANIAC);
            ManiakData.global().players.remove(bot.getUniqueID());
            bot.turned = true;
        } else if (!tools && bot.turned) {
            Capture.drop(bot);
            board.addPlayerToTeam(bot.getName(), GameEvents.SURVIVOR);
            bot.turned = false;
            bot.sawTicks = 0;
        }
    }

    // ---------------------------------------------------------------- items

    /** Returns the cooldown in ticks, or 0 if there was nothing to do with the item yet. */
    private static int use(EntityBot bot, ItemStack stack) {
        Item item = stack.getItem();
        ManiakData data = ManiakData.global();
        ManiakData.Rec rec = data.rec(bot.getUniqueID());
        if (item instanceof ItemTrap) {
            BlockPos at = new BlockPos(bot.posX, bot.posY + 0.1, bot.posZ);
            return ((ItemTrap) item).place(bot.world, at) ? ManiakConfig.trapCooldownSeconds * 20 : 0;
        }
        if (item == ManiakMod.cleaver) {
            EntityLivingBase target = survivor(bot, 24);
            if (target == null || !reach(bot, target, 2.8)) return 0;
            GameEvents.wound(target);
            return 24;
        }
        if (item == ManiakMod.sack) return sack(bot);
        if (item == ManiakMod.stunner) {
            EntityLivingBase target = maniac(bot, 16);
            if (stack.getMetadata() != 0 || target == null || !reach(bot, target, 3)) return 0;
            GameEvents.stun(target);
            stack.setItemDamage(1);
            return 20;
        }
        if (item == ManiakMod.canister || item == ManiakMod.toolbox || item == ManiakMod.hackchip) return machine(bot, stack);
        if (item == ManiakMod.keycard) return card(bot);
        if (!(item instanceof ItemUse)) return 0;

        ItemUse.Kind kind = ((ItemUse) item).kind;
        switch (kind) {
            case BANDAGE:
            case MEDKIT: {
                int heal = kind == ItemUse.Kind.MEDKIT ? 2 : 1;
                EntityLivingBase patient = rec.lives < ManiakConfig.lives ? bot : wounded(bot, 16);
                if (patient == null || patient != bot && !reach(bot, patient, 2.5)) return 0;
                ManiakData.Rec of = data.rec(patient.getUniqueID());
                of.lives = Math.min(ManiakConfig.lives, of.lives + heal);
                data.markDirty();
                stack.shrink(1);
                return 20;
            }
            case CROSS: {
                EntityLivingBase target = maniac(bot, 16);
                if (target == null || !reach(bot, target, 4) || !GameEvents.exorcise(bot, target)) return 0;
                stack.shrink(1);
                return 20;
            }
            case PEPPER: {
                EntityLivingBase target = maniac(bot, 16);
                if (target == null || !reach(bot, target, 4)) return 0;
                bot.world.playSound(null, bot.getPosition(), SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1F, 1.8F);
                GameEvents.blind(target);
                stack.shrink(1);
                return 20;
            }
            case REAPER: {
                EntityLivingBase target = survivor(bot, 24);
                if (target == null || !reach(bot, target, 5)) return 0;
                GameEvents.ghost(bot, target);
                return ManiakConfig.reaperCooldownSeconds * 20;
            }
            case CHAINSAW: {
                EntityLivingBase target = survivor(bot, 24);
                if (target == null || bot.sawTicks > 0 || !reach(bot, target, 7)) return 0;
                bot.sawTicks = 60;
                bot.world.playSound(null, bot.getPosition(), SoundEvents.ENTITY_TNT_PRIMED, SoundCategory.HOSTILE, 1F, 0.6F);
                return 60 + ManiakConfig.chainsawCooldownSeconds * 20;
            }
            case PHASE: {
                EntityLivingBase target = survivor(bot, 32);
                if (target == null || bot.canEntityBeSeen(target)) return 0;
                face(bot, target.posX, target.posZ);
                return GameEvents.jumpThroughWall(bot) ? ManiakConfig.phaseCooldownSeconds * 20 : 0;
            }
            case SCREAM:
                if (survivor(bot, 48) == null) return 0;
                GameEvents.roar(bot.getServer());
                return ManiakConfig.screamCooldownSeconds * 20;
            default: {
                int id = kind.ordinal() - ItemUse.Kind.HORNS.ordinal();
                rec.worn[Cosmetics.ALL.get(id).slot] = id + 1;
                data.markDirty();
                stack.shrink(1);
                return 20;
            }
        }
    }

    /** A running saw: charge at the nearest survivor. */
    private static void saw(EntityBot bot) {
        bot.sawTicks--;
        if (bot.ticksExisted % 3 == 0) {
            bot.world.playSound(null, bot.getPosition(), SoundEvents.ENTITY_MINECART_RIDING, SoundCategory.HOSTILE, 1.2F, 1.8F);
            bot.swingArm(EnumHand.MAIN_HAND);
        }
        EntityLivingBase target = survivor(bot, 24);
        if (target == null) return;
        face(bot, target.posX, target.posZ);
        if (bot.getDistance(target) > 2.5F) {
            bot.getNavigator().tryMoveToEntityLiving(target, 1.5);
            bot.walking = true;
            return;
        }
        GameEvents.sawHit(target);
        bot.sawTicks = 0;
        // only the reload is left to wait
        for (int i = 0; i < EntityBot.SLOTS; i++) {
            if (bot.items.getStackInSlot(i).getItem() == ManiakMod.chainsaw) {
                bot.timers[i] = EntityBot.DELAY - ManiakConfig.chainsawCooldownSeconds * 20;
            }
        }
    }

    /** Picks up whoever lies on the floor and carries them to the nearest hook. */
    private static int sack(EntityBot bot) {
        if (Capture.state(bot) == Capture.CARRIER) {
            BlockPos hook = find(bot, ManiakMod.hook, 20);
            if (hook == null || !reach(bot, hook)) return 0;
            Capture.hang(bot, hook);
            return 40;
        }
        EntityLivingBase target = downed(bot, 24);
        if (target == null || Capture.state(target) != Capture.FREE || !reach(bot, target, 3)) return 0;
        Capture.grab(bot, target);
        return 40;
    }

    private static int machine(EntityBot bot, ItemStack stack) {
        Item item = stack.getItem();
        ManiakData data = ManiakData.get(bot.world);
        Map.Entry<BlockPos, ManiakData.Machine> best = null;
        for (Map.Entry<BlockPos, ManiakData.Machine> e : data.machines.entrySet()) {
            ManiakData.Machine m = e.getValue();
            if (m.done() || m.computer != (item == ManiakMod.hackchip)) continue;
            if (item == ManiakMod.canister && m.fuel >= ManiakConfig.generatorFuelNeeded) continue;
            if (best == null || bot.getDistanceSq(e.getKey()) < bot.getDistanceSq(best.getKey())) best = e;
        }
        if (best == null || bot.getDistanceSq(best.getKey()) > 1024 || !reach(bot, best.getKey())) return 0;
        ManiakData.Machine m = best.getValue();
        if (item == ManiakMod.canister) {
            m.fuel = Math.min(ManiakConfig.generatorFuelNeeded, m.fuel + ItemCanister.fuel(stack));
        } else {
            // a quarter of the job at once
            m.progress = Math.min(m.need(), m.progress + m.need() / 4.0);
            m.solved = Math.min(3, m.solved + 1);
        }
        data.markDirty();
        if (m.done()) GameEvents.finish((WorldServer) bot.world, data, best.getKey());
        stack.shrink(1);
        return 20;
    }

    private static int card(EntityBot bot) {
        BlockPos reader = find(bot, ManiakMod.reader, 10);
        if (reader == null || !reach(bot, reader)) return 0;
        return ((BlockReader) ManiakMod.reader).swipe(bot.world, reader) ? 200 : 0;
    }

    // ---------------------------------------------------------------- looking and walking

    private static EntityLivingBase nearest(EntityBot bot, double range, Who who) {
        EntityLivingBase best = null;
        for (EntityLivingBase e : bot.world.getEntitiesWithinAABB(EntityLivingBase.class,
                bot.getEntityBoundingBox().grow(range, 6, range))) {
            if (e == bot || !(e instanceof EntityPlayer || e instanceof EntityBot) || !who.fits(e)) continue;
            if (best == null || bot.getDistanceSq(e) < bot.getDistanceSq(best)) best = e;
        }
        return best;
    }

    private interface Who {
        boolean fits(EntityLivingBase e);
    }

    private static boolean standing(EntityLivingBase e) {
        return GameEvents.isPlaying(e) && !GameEvents.isDowned(e) && !ManiakData.global().rec(e.getUniqueID()).dead;
    }

    private static EntityLivingBase survivor(EntityBot bot, double range) {
        return nearest(bot, range, e -> standing(e) && !e.isRiding());
    }

    private static EntityLivingBase wounded(EntityBot bot, double range) {
        return nearest(bot, range, e -> standing(e) && ManiakData.global().rec(e.getUniqueID()).lives < ManiakConfig.lives);
    }

    private static EntityLivingBase downed(EntityBot bot, double range) {
        return nearest(bot, range, e -> GameEvents.isPlaying(e) && GameEvents.isDowned(e));
    }

    private static EntityLivingBase maniac(EntityBot bot, double range) {
        return nearest(bot, range, e -> GameEvents.isManiac(e)
                && !(e instanceof EntityPlayer && ((EntityPlayer) e).isSpectator()));
    }

    private static void face(EntityBot bot, double x, double z) {
        float yaw = (float) (MathHelper.atan2(z - bot.posZ, x - bot.posX) * 180 / Math.PI) - 90;
        bot.rotationYaw = bot.rotationYawHead = bot.renderYawOffset = yaw;
    }

    /** True once the target is close enough, otherwise the bot walks there. */
    private static boolean reach(EntityBot bot, EntityLivingBase target, double distance) {
        if (bot.getDistance(target) <= distance && bot.canEntityBeSeen(target)) {
            face(bot, target.posX, target.posZ);
            return true;
        }
        if (!bot.walking) {
            bot.walking = true;
            bot.getNavigator().tryMoveToEntityLiving(target, 1.0);
        }
        return false;
    }

    private static boolean reach(EntityBot bot, BlockPos pos) {
        if (bot.getDistanceSqToCenter(pos) <= 7) {
            face(bot, pos.getX() + 0.5, pos.getZ() + 0.5);
            return true;
        }
        if (!bot.walking) {
            bot.walking = true;
            bot.getNavigator().tryMoveToXYZ(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 1.0);
        }
        return false;
    }

    /** Nearest block of a kind around the bot, looked for at most twice a second. */
    private static BlockPos find(EntityBot bot, net.minecraft.block.Block block, int range) {
        BlockPos from = new BlockPos(bot), best = null;
        for (BlockPos.MutableBlockPos pos : BlockPos.getAllInBoxMutable(from.add(-range, -4, -range), from.add(range, 4, range))) {
            if (bot.world.getBlockState(pos).getBlock() == block
                    && (best == null || pos.distanceSq(from) < best.distanceSq(from))) {
                best = pos.toImmutable();
            }
        }
        return best;
    }
}
