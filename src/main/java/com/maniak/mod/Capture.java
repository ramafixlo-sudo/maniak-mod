package com.maniak.mod;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.WorldServer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Wounded survivors can be thrown into the maniac's sack and hung on hooks. */
public class Capture {
    public static final int FREE = 0, SACK = 1, HOOK = 2, CARRIER = 3;
    private static final int STRUGGLES = 25, HOOK_TRIES = 4;

    private static class Held {
        EntityLivingBase victim;
        EntityHookSeat seat;
        UUID carrier; // null once hung up
        BlockPos hook;
        double[] safe; // where the carrier last stood: nobody is dropped into a wall
        int ticks, struggles, tries;
        long nextTry;
    }

    private static final Map<UUID, Held> held = new HashMap<UUID, Held>();
    private static final Random random = new Random();

    public static void clear() {
        for (Held h : new ArrayList<Held>(held.values())) unmount(h);
        held.clear();
    }

    public static int state(EntityLivingBase e) {
        Held h = held.get(e.getUniqueID());
        if (h != null) return h.carrier == null ? HOOK : SACK;
        return carried(e) != null ? CARRIER : FREE;
    }

    public static int hookSeconds(EntityLivingBase e) {
        Held h = held.get(e.getUniqueID());
        return h == null || h.carrier != null ? 0 : (h.ticks + 19) / 20;
    }

    private static Held carried(EntityLivingBase maniac) {
        for (Held h : held.values()) if (maniac.getUniqueID().equals(h.carrier)) return h;
        return null;
    }

    private static void say(Entity e, String key, Object... args) {
        if (e instanceof EntityPlayerMP) {
            ((EntityPlayerMP) e).sendStatusMessage(new TextComponentTranslation(key, args), true);
        }
    }

    /** The maniac puts the wounded survivor into the sack. */
    public static void grab(EntityLivingBase maniac, EntityLivingBase victim) {
        if (!GameEvents.isManiac(maniac) || GameEvents.isManiac(victim) || carried(maniac) != null
                || held.containsKey(victim.getUniqueID()) || maniac.getDistanceSq(victim) > 16) return;
        if (!GameEvents.isDowned(victim)) {
            say(maniac, "maniak.msg.notdowned");
            return;
        }
        Held h = new Held();
        h.victim = victim;
        h.carrier = maniac.getUniqueID();
        h.safe = new double[]{maniac.posX, maniac.posY, maniac.posZ};
        mount(h, maniac.posX, maniac.posY, maniac.posZ);
        GameEvents.freeze(maniac, 32);
        held.put(victim.getUniqueID(), h);
        say(maniac, "maniak.msg.grabbed", victim.getName());
        victim.world.playSound(null, victim.getPosition(), SoundEvents.ITEM_ARMOR_EQUIP_LEATHER, SoundCategory.HOSTILE, 1.5F, 0.5F);
    }

    /** Grabs whoever lies closest, for the attack key. */
    public static void grabNearest(EntityPlayerMP maniac) {
        EntityLivingBase best = null;
        for (EntityLivingBase e : maniac.world.getEntitiesWithinAABB(EntityLivingBase.class,
                maniac.getEntityBoundingBox().grow(3))) {
            if (e == maniac || GameEvents.isManiac(e) || !GameEvents.isDowned(e)) continue;
            if (best == null || maniac.getDistanceSq(e) < maniac.getDistanceSq(best)) best = e;
        }
        if (best != null) grab(maniac, best);
        else say(maniac, "maniak.msg.notdowned");
    }

    public static void hang(EntityLivingBase maniac, BlockPos pos) {
        Held h = carried(maniac);
        if (h == null) return;
        for (Held other : held.values()) {
            if (pos.equals(other.hook)) return;
        }
        h.carrier = null;
        h.hook = pos.toImmutable();
        h.ticks = ManiakConfig.hookSeconds * 20;
        place(h, pos.getX() + 0.5, pos.getY() + 0.45, pos.getZ() + 0.5);
        maniac.world.playSound(null, pos, SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.HOSTILE, 0.8F, 0.7F);
        for (EntityPlayerMP p : maniac.getServer().getPlayerList().getPlayers()) {
            say(p, "maniak.msg.hooked", h.victim.getName());
        }
    }

    private static void mount(Held h, double x, double y, double z) {
        h.seat = new EntityHookSeat(h.victim.world);
        h.seat.setPosition(x, y, z);
        h.victim.world.spawnEntity(h.seat);
        h.victim.dismountRidingEntity();
        h.victim.startRiding(h.seat, true);
    }

    private static void place(Held h, double x, double y, double z) {
        h.seat.setPosition(x, y, z);
    }

    private static void unmount(Held h) {
        h.victim.dismountRidingEntity();
        if (h.seat != null) h.seat.setDead();
    }

    /** Lets the survivor go, still wounded unless the caller heals them. */
    public static void release(EntityLivingBase victim) {
        Held h = held.remove(victim.getUniqueID());
        if (h == null) return;
        unmount(h);
        if (h.hook != null) {
            victim.setPositionAndUpdate(h.hook.getX() + 0.5, h.hook.getY() + 0.1, h.hook.getZ() + 0.5);
        } else if (h.safe != null) {
            victim.setPositionAndUpdate(h.safe[0], h.safe[1] + 0.1, h.safe[2]);
        }
    }

    /** The maniac was stunned, banished or left: the sack opens. */
    public static void drop(EntityLivingBase maniac) {
        Held h = carried(maniac);
        if (h != null) release(h.victim);
    }

    /** A press of the escape key by a captured survivor. */
    public static void escape(EntityLivingBase p) {
        Held h = held.get(p.getUniqueID());
        if (h == null) return;
        long now = p.world.getTotalWorldTime();
        if (h.carrier != null) {
            if (now < h.nextTry) return;
            h.nextTry = now + 3;
            if (++h.struggles < STRUGGLES) {
                say(p, "maniak.msg.struggle", h.struggles * 100 / STRUGGLES);
                return;
            }
            EntityLivingBase maniac = carrier(p.getServer(), h.carrier);
            if (maniac != null) GameEvents.freeze(maniac, 50);
        } else {
            if (now < h.nextTry || h.tries >= HOOK_TRIES) return;
            h.nextTry = now + 60;
            h.tries++;
            if (random.nextInt(100) >= ManiakConfig.hookEscapePercent) {
                h.ticks = Math.max(1, h.ticks - 160);
                say(p, "maniak.msg.escapefail", HOOK_TRIES - h.tries);
                return;
            }
        }
        release(p);
        GameEvents.standUp(p);
        say(p, "maniak.msg.escapedhook");
    }

    /** The maniac may be a player or a bot. */
    private static EntityLivingBase carrier(MinecraftServer server, UUID id) {
        EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(id);
        if (player != null) return player;
        Entity e = server.getEntityFromUuid(id);
        return e instanceof EntityBot ? (EntityBot) e : null;
    }

    public static void tick(MinecraftServer server) {
        for (Held h : new ArrayList<Held>(held.values())) {
            EntityLivingBase v = h.victim;
            if (v.isDead || !GameEvents.isDowned(v)
                    || v instanceof EntityPlayerMP && ((EntityPlayerMP) v).hasDisconnected()) {
                release(v);
                continue;
            }
            if (h.carrier != null) {
                EntityLivingBase maniac = carrier(server, h.carrier);
                if (maniac == null || maniac.isDead || maniac.world != v.world || !GameEvents.isManiac(maniac)) {
                    release(v);
                    continue;
                }
                h.safe = new double[]{maniac.posX, maniac.posY, maniac.posZ};
                double a = Math.toRadians(maniac.renderYawOffset);
                place(h, maniac.posX + Math.sin(a) * 1.4, maniac.posY, maniac.posZ - Math.cos(a) * 1.4);
            } else {
                if (v.world.getBlockState(h.hook).getBlock() != ManiakMod.hook) {
                    release(v);
                    continue;
                }
                if (--h.ticks <= 0) {
                    release(v);
                    GameEvents.kill(v);
                    continue;
                }
                if (h.ticks % 40 == 0) {
                    v.world.playSound(null, h.hook, SoundEvents.ENTITY_PLAYER_HURT, SoundCategory.PLAYERS, 0.6F, 0.7F);
                }
            }
            // sneaking would get off the seat
            if (v.getRidingEntity() != h.seat) {
                if (h.seat.isDead) mount(h, h.seat.posX, h.seat.posY, h.seat.posZ);
                else v.startRiding(h.seat, true);
            }
        }
    }

    public static List<String> captured() {
        List<String> names = new ArrayList<String>();
        for (Held h : held.values()) names.add(h.victim.getName());
        return names;
    }
}
