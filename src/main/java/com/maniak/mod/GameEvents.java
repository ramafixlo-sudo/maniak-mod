package com.maniak.mod;

import net.minecraft.util.EnumParticleTypes;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.MobEffects;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.scoreboard.IScoreCriteria;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.GameType;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.item.ItemTossEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerDropsEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** All server side rules. */
@Mod.EventBusSubscriber(modid = ManiakMod.ID)
public class GameEvents {
    public static final String MANIAC = "Maniak";
    public static final String SURVIVOR = "Survivor";
    public static final String WINNERS = "Winners";
    private static final UUID SPEED_ID = UUID.fromString("7f3c2a10-5b1e-4c57-9a41-0d6a0f7b9a11");

    /** Short lived per player state, not saved. */
    private static class Temp {
        long lastWork, boostUntil, frozenUntil, woundSafeUntil, sinkUntil, lastRevive, nextAttack;
        double stamina = 100, revive;
        boolean exhausted, crawl;
        BlockPos game; // machine with an open minigame
        long gameStarted, sawUntil, trapUntil, nextPry;
        boolean sawing;
    }

    private static final Map<UUID, Temp> temps = new HashMap<UUID, Temp>();
    private static final Set<UUID> crawling = new HashSet<UUID>();
    /** Crawlers who entered through a vent stand up by themselves once outside. */
    private static final Set<UUID> fromVent = new HashSet<UUID>();
    private static final Random random = new Random();
    private static final Map<UUID, List<ItemStack>> keptTools = new HashMap<UUID, List<ItemStack>>();
    private static int ticks;

    private static Temp temp(EntityLivingBase p) {
        Temp t = temps.get(p.getUniqueID());
        if (t == null) {
            t = new Temp();
            temps.put(p.getUniqueID(), t);
        }
        return t;
    }

    private static boolean inTeam(EntityLivingBase p, String name) {
        ScorePlayerTeam team = p.world.getScoreboard().getPlayersTeam(p.getName());
        return team != null && team.getName().equalsIgnoreCase(name);
    }

    public static boolean isManiac(EntityLivingBase p) {
        return inTeam(p, MANIAC);
    }

    /** A survivor (player or bot) who is currently subject to the game rules. */
    private static boolean isPlaying(EntityLivingBase e) {
        if (!inTeam(e, SURVIVOR)) return false;
        if (e instanceof EntityBot) return true;
        return e instanceof EntityPlayer && !((EntityPlayer) e).isCreative() && !((EntityPlayer) e).isSpectator();
    }

    private static List<EntityBot> bots(MinecraftServer server) {
        List<EntityBot> list = new ArrayList<EntityBot>();
        for (WorldServer world : server.worlds) {
            for (Entity e : world.loadedEntityList) {
                if (e instanceof EntityBot && !e.isDead) list.add((EntityBot) e);
            }
        }
        list.sort((a, b) -> a.getName().length() != b.getName().length()
                ? a.getName().length() - b.getName().length() : a.getName().compareTo(b.getName()));
        return list;
    }

    /** All players and bots. */
    private static List<EntityLivingBase> everyone(MinecraftServer server) {
        List<EntityLivingBase> list = new ArrayList<EntityLivingBase>(server.getPlayerList().getPlayers());
        list.addAll(bots(server));
        return list;
    }

    public static void addBot(EntityPlayerMP by) {
        Set<String> used = new HashSet<String>();
        for (EntityBot b : bots(by.mcServer)) used.add(b.getName());
        int n = 1;
        while (used.contains("Bot_" + n)) n++;
        EntityBot bot = new EntityBot(by.world);
        bot.setCustomNameTag("Bot_" + n);
        Vec3d look = by.getLookVec();
        bot.setLocationAndAngles(by.posX + look.x * 2, by.posY, by.posZ + look.z * 2, by.rotationYaw + 180, 0);
        bot.rotationYawHead = bot.renderYawOffset = bot.rotationYaw;
        by.world.spawnEntity(bot);
        by.world.getScoreboard().addPlayerToTeam(bot.getName(), SURVIVOR);
        ManiakData.global().players.remove(bot.getUniqueID());
    }

    public static void removeBots(MinecraftServer server) {
        for (EntityBot bot : bots(server)) {
            bot.world.getScoreboard().removePlayerFromTeams(bot.getName());
            ManiakData.global().players.remove(bot.getUniqueID());
            bot.setDead();
        }
        ManiakData.global().markDirty();
    }

    public static boolean isDowned(EntityLivingBase p) {
        return !p.world.isRemote && ManiakData.global().rec(p.getUniqueID()).downTicks > 0;
    }

    public static void freeze(EntityLivingBase p, int ticks) {
        temp(p).frozenUntil = p.world.getTotalWorldTime() + ticks;
    }

    private static void message(EntityPlayer p, String key, Object... args) {
        p.sendStatusMessage(new TextComponentTranslation(key, args), true);
    }

    // ---------------------------------------------------------------- setup

    public static void setup(MinecraftServer server) {
        Round.cancel();
        EntityHeli.remove(server);
        temps.clear();
        crawling.clear();
        Capture.clear();
        Lobby.clear();
        Scoreboard board = server.getWorld(0).getScoreboard();
        team(board, MANIAC, TextFormatting.DARK_RED);
        team(board, SURVIVOR, TextFormatting.GREEN);
        team(board, WINNERS, TextFormatting.BLUE);
        wins(board);
    }

    private static void team(Scoreboard board, String name, TextFormatting color) {
        if (board.getTeam(name) != null) return;
        ScorePlayerTeam team = board.createTeam(name);
        team.setColor(color);
        team.setPrefix(color.toString());
        team.setSuffix(TextFormatting.RESET.toString());
    }

    static ScoreObjective wins(Scoreboard board) {
        ScoreObjective o = board.getObjective("wins");
        return o != null ? o : board.addScoreObjective("wins", IScoreCriteria.DUMMY);
    }

    private static int level(EntityPlayer p) {
        Scoreboard board = p.world.getScoreboard();
        ScoreObjective o = wins(board);
        if (!board.entityHasObjective(p.getName(), o)) return 0;
        return Math.max(0, Math.min(ManiakConfig.maxUpgradeLevel, board.getOrCreateScore(p.getName(), o).getScorePoints()));
    }

    // ---------------------------------------------------------------- machines

    public static void work(EntityPlayerMP p, BlockPos pos) {
        if (isManiac(p) || p.isSpectator() || isDowned(p)) return;
        ManiakData data = ManiakData.get(p.world);
        ManiakData.Machine m = data.machines.get(pos);
        if (m == null || m.done()) return;
        Temp t = temp(p);
        long now = p.world.getTotalWorldTime();
        if (t.game != null && now - t.gameStarted < 600) return;
        if (m.computer && !data.generatorsReady()) {
            message(p, "maniak.msg.locked");
            return;
        }
        ItemStack held = p.getHeldItemMainhand();
        if (!m.computer && m.fuel < ManiakConfig.generatorFuelNeeded) {
            if (held.getItem() == ManiakMod.canister) {
                m.fuel = Math.min(ManiakConfig.generatorFuelNeeded, m.fuel + ItemCanister.fuel(held));
                if (!p.isCreative()) held.shrink(1);
                data.markDirty();
                p.world.playSound(null, pos, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 1F, 1F);
            }
            message(p, "maniak.msg.fuel", m.fuel, ManiakConfig.generatorFuelNeeded);
            return;
        }
        Item boost = m.computer ? ManiakMod.hackchip : ManiakMod.toolbox;
        if (held.getItem() == boost && now >= t.boostUntil) {
            t.boostUntil = now + ManiakConfig.boostSeconds * 20;
            if (!p.isCreative()) held.shrink(1);
        }
        double step = Math.max(0, Math.min(4, now - t.lastWork));
        t.lastWork = now;
        if (now < t.boostUntil) step *= ManiakConfig.boostMultiplier;
        step *= 1 + 0.08 * ManiakData.global().rec(p.getUniqueID()).upgrades[1];

        double checkpoint = m.need() * (m.solved + 1) / 4.0;
        m.progress = Math.min(m.need(), m.progress + step);
        if (m.solved < 3 && m.progress >= checkpoint) {
            m.progress = checkpoint;
            t.game = pos.toImmutable();
            t.gameStarted = now;
            int pick = random.nextInt(12);
            if ((m.used & 0xFFF) == 0xFFF) m.used = 0;
            while ((m.used & (1 << pick)) != 0) pick = random.nextInt(12);
            m.used |= 1 << pick;
            int type = (m.computer ? 12 : 0) + pick;
            ManiakMod.net.sendTo(new PacketEffect(PacketEffect.GAME, type, 0, 0, 0), p);
        }
        data.markDirty();
        if (m.done()) finish(p.getServerWorld(), data, pos);
        send(p, (float) (m.progress / m.need()), m.computer);
    }

    public static void gameResult(EntityPlayerMP p, boolean success) {
        Temp t = temp(p);
        if (t.game == null) return;
        ManiakData data = ManiakData.get(p.world);
        ManiakData.Machine m = data.machines.get(t.game);
        t.game = null;
        t.lastWork = p.world.getTotalWorldTime();
        if (m == null || m.done()) return;
        if (success) {
            m.solved++;
        } else {
            m.progress = Math.max(0, m.progress - m.need() * 0.1);
            message(p, "maniak.msg.failed");
            p.world.playSound(null, p.getPosition(), SoundEvents.ENTITY_GENERIC_EXPLODE, SoundCategory.BLOCKS, 0.5F, 1.5F);
        }
        data.markDirty();
    }

    private static void finish(WorldServer world, ManiakData data, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BlockMachine) {
            world.setBlockState(pos, state.withProperty(BlockMachine.DONE, true), 3);
        }
        updateBlocks(world, data);
        ManiakData.Machine machine = data.machines.get(pos);
        if (machine != null && !machine.computer) {
            // every survivor gets the news across the screen
            PacketEffect banner = new PacketEffect(PacketEffect.BANNER, data.done(false), data.total(false), 0, 0);
            for (EntityPlayerMP p : world.getMinecraftServer().getPlayerList().getPlayers()) {
                if (!isManiac(p)) ManiakMod.net.sendTo(banner, p);
            }
        }
    }

    /** A repaired generator touching the block or at most two blocks away. */
    static boolean powered(World world, BlockPos pos) {
        ManiakData data = ManiakData.get(world);
        for (Map.Entry<BlockPos, ManiakData.Machine> e : data.machines.entrySet()) {
            BlockPos g = e.getKey();
            if (!e.getValue().computer && e.getValue().done() && Math.abs(g.getX() - pos.getX()) <= 3
                    && Math.abs(g.getZ() - pos.getZ()) <= 3 && Math.abs(g.getY() - pos.getY()) <= 2) return true;
        }
        return false;
    }

    /** Opens gates and switches computer screens to match the progress. */
    private static void updateBlocks(World world, ManiakData data) {
        boolean open = data.allDone();
        for (BlockPos pos : new ArrayList<BlockPos>(data.rides)) {
            if (!world.isBlockLoaded(pos)) continue;
            IBlockState state = world.getBlockState(pos);
            boolean on = powered(world, pos);
            if (state.getBlock() == ManiakMod.ferris && state.getValue(BlockRide.ACTIVE) != on) {
                world.setBlockState(pos, state.withProperty(BlockRide.ACTIVE, on), 3);
            }
        }
        for (BlockPos pos : new ArrayList<BlockPos>(data.rails)) {
            if (world.isBlockLoaded(pos) && powered(world, pos)) EntityCoaster.supply(world, pos);
        }
        for (BlockPos pos : new ArrayList<BlockPos>(data.gates)) {
            if (!world.isBlockLoaded(pos)) continue;
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() == ManiakMod.gate && state.getValue(BlockGate.OPEN) != open) {
                world.setBlockState(pos, state.withProperty(BlockGate.OPEN, open), 3);
            }
        }
        boolean powered = data.generatorsReady();
        for (Map.Entry<BlockPos, ManiakData.Machine> e : data.machines.entrySet()) {
            if (!e.getValue().computer || !world.isBlockLoaded(e.getKey())) continue;
            IBlockState state = world.getBlockState(e.getKey());
            if (state.getBlock() == ManiakMod.computer && state.getValue(BlockMachine.POWERED) != powered) {
                world.setBlockState(e.getKey(), state.withProperty(BlockMachine.POWERED, powered), 3);
            }
        }
    }

    // ---------------------------------------------------------------- items

    /** Returns true if the item was used up. */
    public static boolean use(EntityPlayerMP p, ItemUse item) {
        if (isDowned(p) || p.isSpectator()) return false;
        ManiakData.Rec rec = ManiakData.global().rec(p.getUniqueID());
        switch (item.kind) {
            case BANDAGE:
            case MEDKIT:
                if (isManiac(p) || rec.lives >= ManiakConfig.lives) return false;
                rec.lives = Math.min(ManiakConfig.lives, rec.lives + (item.kind == ItemUse.Kind.MEDKIT ? 2 : 1));
                ManiakData.global().markDirty();
                return true;
            case PHASE:
                return ability(p, item, ManiakConfig.phaseCooldownSeconds) && phase(p);
            case SCREAM:
                return scream(p, item);
            case REAPER:
                reaperStrike(p, item);
                return false;
            case CHAINSAW:
                if (!isManiac(p)) {
                    message(p, "maniak.msg.maniaconly");
                } else if (now(p) >= temp(p).frozenUntil && now(p) >= temp(p).sawUntil
                        && !p.getCooldownTracker().hasCooldown(item)) {
                    temp(p).sawUntil = now(p) + 60;
                    temp(p).sawing = true;
                    p.world.playSound(null, p.getPosition(), SoundEvents.ENTITY_TNT_PRIMED, SoundCategory.HOSTILE, 1F, 0.6F);
                }
                return false;
            case PEPPER:
                return pepper(p);
            default:
                // creative accessory items: unlock and put on / take off
                if (isManiac(p)) {
                    message(p, "maniak.msg.survivoronly");
                    return false;
                }
                int id = item.kind.ordinal() - ItemUse.Kind.HORNS.ordinal();
                Cosmetics.give(rec.owned, id);
                Shop.equip(p, id);
                return false;
        }
    }

    private static long now(EntityLivingBase e) {
        return e.world.getTotalWorldTime();
    }

    /** Blinds the maniac and makes him drop whoever he carries. */
    private static boolean pepper(EntityPlayerMP user) {
        if (isManiac(user)) return false;
        Vec3d look = user.getLookVec();
        user.world.playSound(null, user.getPosition(), SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1F, 1.8F);
        for (EntityLivingBase e : user.world.getEntitiesWithinAABB(EntityLivingBase.class, user.getEntityBoundingBox().grow(5))) {
            if (e == user || !isManiac(e) || !user.canEntityBeSeen(e)) continue;
            Vec3d to = e.getPositionVector().addVector(0, e.height * 0.7, 0).subtract(user.getPositionEyes(1F));
            if (to.lengthVector() > 5 || to.normalize().dotProduct(look) < 0.6) continue;
            blind(e);
            return true;
        }
        message(user, "maniak.msg.notarget");
        return false;
    }

    private static void blind(EntityLivingBase e) {
        e.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 120, 0, false, false));
        e.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 120, 2, false, false));
        temp(e).sawUntil = 0;
        temp(e).nextAttack = now(e) + 100;
        Capture.drop(e);
        if (e instanceof EntityPlayerMP) {
            ManiakMod.net.sendTo(new PacketEffect(PacketEffect.PEPPER, 0, 0, 0, 0), (EntityPlayerMP) e);
        }
    }

    private static EntityLivingBase nearest(EntityBot bot, double range, boolean maniac) {
        EntityLivingBase best = null;
        for (EntityLivingBase e : bot.world.getEntitiesWithinAABB(EntityLivingBase.class,
                bot.getEntityBoundingBox().grow(range))) {
            boolean counts = maniac ? isManiac(e) : (e instanceof EntityPlayer && !((EntityPlayer) e).isCreative()
                    || e instanceof EntityBot);
            if (e != bot && counts && (best == null || bot.getDistanceSq(e) < bot.getDistanceSq(best))) best = e;
        }
        if (best != null) bot.faceEntity(best, 360, 90);
        return best;
    }

    /** A bot tries an item it was given. Returns true if one piece was used up. */
    static boolean botUse(EntityBot bot, ItemStack stack) {
        Item item = stack.getItem();
        ManiakData data = ManiakData.global();
        ManiakData.Rec rec = data.rec(bot.getUniqueID());
        if (item instanceof ItemUse) {
            ItemUse.Kind kind = ((ItemUse) item).kind;
            EntityLivingBase target;
            switch (kind) {
                case BANDAGE:
                case MEDKIT:
                    if (rec.lives >= ManiakConfig.lives) return false;
                    rec.lives = Math.min(ManiakConfig.lives, rec.lives + (kind == ItemUse.Kind.MEDKIT ? 2 : 1));
                    data.markDirty();
                    return true;
                case PEPPER:
                    target = nearest(bot, 5, true);
                    if (target == null) return false;
                    blind(target);
                    return true;
                case CROSS:
                    target = nearest(bot, 5, true);
                    return target != null && exorcise(bot, target);
                case REAPER:
                case CHAINSAW:
                    target = nearest(bot, 3, false);
                    if (target != null) wound(target);
                    return false;
                case HORNS:
                case MASK:
                case BACKPACK:
                case HEADLAMP:
                    int id = kind.ordinal() - ItemUse.Kind.HORNS.ordinal();
                    rec.worn[Cosmetics.ALL.get(id).slot] = id + 1;
                    data.markDirty();
                    return true;
                default:
                    return false;
            }
        }
        if (item == ManiakMod.cleaver) {
            EntityLivingBase target = nearest(bot, 3, false);
            if (target != null) wound(target);
            return false;
        }
        if (item == ManiakMod.stunner && stack.getMetadata() == 0) {
            EntityLivingBase target = nearest(bot, 4, true);
            if (target == null) return false;
            int time = ManiakConfig.stunSeconds * 20;
            target.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, time, 0, false, false));
            freeze(target, time);
            Capture.drop(target);
            electrocute(target, time);
            stack.setItemDamage(1);
            return false;
        }
        if (item == ManiakMod.canister || item == ManiakMod.toolbox || item == ManiakMod.hackchip) {
            ManiakData world = ManiakData.get(bot.world);
            for (Map.Entry<BlockPos, ManiakData.Machine> e : world.machines.entrySet()) {
                ManiakData.Machine m = e.getValue();
                if (m.done() || bot.getDistanceSqToCenter(e.getKey()) > 16
                        || m.computer != (item == ManiakMod.hackchip)) continue;
                if (item == ManiakMod.canister) {
                    if (m.fuel >= ManiakConfig.generatorFuelNeeded) continue;
                    m.fuel = Math.min(ManiakConfig.generatorFuelNeeded, m.fuel + ItemCanister.fuel(stack));
                } else {
                    // a quarter of the job at once
                    m.progress = Math.min(m.need(), m.progress + m.need() / 4.0);
                    m.solved = Math.min(3, m.solved + 1);
                }
                world.markDirty();
                if (m.done()) finish((WorldServer) bot.world, world, e.getKey());
                return true;
            }
        }
        return false;
    }

    /** Back on their feet with one heart. */
    static void standUp(EntityLivingBase e) {
        ManiakData data = ManiakData.global();
        ManiakData.Rec rec = data.rec(e.getUniqueID());
        rec.downTicks = 0;
        rec.lives = 1;
        temp(e).woundSafeUntil = now(e) + 60;
        data.markDirty();
    }

    static void kill(EntityLivingBase e) {
        ManiakData data = ManiakData.global();
        die(e, data, data.rec(e.getUniqueID()));
    }

    private static void tickSaw(EntityPlayerMP p) {
        Temp t = temp(p);
        if (ticks % 3 == 0) {
            p.world.playSound(null, p.getPosition(), SoundEvents.ENTITY_MINECART_RIDING, SoundCategory.HOSTILE, 1.2F, 1.8F);
        }
        if (ticks % 2 == 0) p.swingArm(EnumHand.MAIN_HAND);
        EntityLivingBase target = inFront(p, 2.5);
        if (target == null) return;
        // the chainsaw takes every heart at once
        ManiakData.global().rec(target.getUniqueID()).lives = 1;
        temp(target).woundSafeUntil = 0;
        wound(target);
        t.sawUntil = 0;
    }

    private static void reloadSaw(EntityPlayerMP p) {
        p.getCooldownTracker().setCooldown(ManiakMod.chainsaw, ManiakConfig.chainsawCooldownSeconds * 20);
        p.world.playSound(null, p.getPosition(), SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.HOSTILE, 0.6F, 0.6F);
    }

    private static boolean ability(EntityPlayerMP p, Item item, int seconds) {
        if (!isManiac(p)) {
            message(p, "maniak.msg.maniaconly");
            return false;
        }
        if (p.getCooldownTracker().hasCooldown(item)) return false;
        p.getCooldownTracker().setCooldown(item, seconds * 20);
        return true;
    }

    /** Jumps through the wall in front to the first free spot behind it. Never consumes the item. */
    private static boolean phase(EntityPlayerMP p) {
        Vec3d look = p.getLookVec();
        Vec3d dir = new Vec3d(look.x, 0, look.z).normalize();
        boolean wall = false;
        for (double d = 0.5; d <= 7; d += 0.25) {
            AxisAlignedBB box = p.getEntityBoundingBox().offset(dir.x * d, 0.05, dir.z * d);
            boolean blocked = !p.world.getCollisionBoxes(p, box).isEmpty();
            if (blocked) {
                wall = true;
            } else if (wall) {
                p.setPositionAndUpdate(p.posX + dir.x * d, p.posY + 0.05, p.posZ + dir.z * d);
                p.world.playSound(null, p.getPosition(), SoundEvents.ENTITY_ENDERMEN_TELEPORT, SoundCategory.HOSTILE, 1F, 0.5F);
                return false;
            }
        }
        p.getCooldownTracker().removeCooldown(ManiakMod.phase);
        message(p, "maniak.msg.nowall");
        return false;
    }

    private static boolean scream(EntityPlayerMP p, ItemUse item) {
        if (!ability(p, item, ManiakConfig.screamCooldownSeconds)) return false;
        for (EntityLivingBase other : everyone(p.mcServer)) {
            if (!isPlaying(other)) continue;
            other.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 100, 0, false, false));
            other.world.playSound(null, other.getPosition(), SoundEvents.ENTITY_GHAST_SCREAM, SoundCategory.HOSTILE, 1F, 0.6F);
            if (other instanceof EntityPlayerMP) {
                ManiakMod.net.sendTo(new PacketEffect(PacketEffect.SCREAM, 0, 0, 0, 0), (EntityPlayerMP) other);
            }
        }
        return false;
    }

    /** Cross hit: chains drag the maniac down, then he rises at his spawn. */
    public static boolean exorcise(EntityLivingBase user, EntityLivingBase m) {
        if (isManiac(user) || isDowned(user) || !isManiac(m)) return false;
        Temp t = temp(m);
        long now = m.world.getTotalWorldTime();
        if (now < t.sinkUntil) return false;
        t.sinkUntil = now + 80;
        t.sawUntil = 0;
        Capture.drop(m);
        freeze(m, 80);
        m.dismountRidingEntity();
        m.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 80, 0, false, false));
        effectToAll(m.getServer(), new PacketEffect(PacketEffect.EXORCISE, m.getEntityId(), m.posX, m.posY, m.posZ));
        m.world.playSound(null, m.getPosition(), SoundEvents.ENTITY_WITHER_SPAWN, SoundCategory.HOSTILE, 0.7F, 0.8F);
        return true;
    }

    /** Sparks all over the maniac for as long as the shocker works. */
    static void electrocute(EntityLivingBase victim, int duration) {
        effectToAll(victim.getServer(), new PacketEffect(PacketEffect.ELECTRO, victim.getEntityId(), duration, 0, 0));
    }

    private static void effectToAll(MinecraftServer server, PacketEffect packet) {
        for (EntityPlayerMP p : server.getPlayerList().getPlayers()) ManiakMod.net.sendTo(packet, p);
    }

    private static void sendToSpawn(EntityLivingBase m) {
        ManiakData data = ManiakData.get(m.world);
        BlockPos pos = data.spawns.isEmpty() ? m.world.getSpawnPoint() : data.spawns.iterator().next();
        double y = data.spawns.isEmpty() ? pos.getY() : pos.getY() + 1;
        m.dismountRidingEntity();
        freeze(m, 50);
        m.setPositionAndUpdate(pos.getX() + 0.5, y, pos.getZ() + 0.5);
        effectToAll(m.getServer(), new PacketEffect(PacketEffect.HELL, m.getEntityId(), pos.getX() + 0.5, y, pos.getZ() + 0.5));
        m.world.playSound(null, pos, SoundEvents.ITEM_FIRECHARGE_USE, SoundCategory.HOSTILE, 1F, 0.5F);
    }

    /** Ghost strike: one heart from the survivor in front, up to 5 blocks, then a cooldown. */
    private static void reaperStrike(EntityPlayerMP p, ItemUse item) {
        if (p.world.getTotalWorldTime() < temp(p).frozenUntil) return;
        EntityLivingBase target = inFront(p, 5);
        if (isManiac(p) && target == null) {
            message(p, "maniak.msg.notarget");
            return;
        }
        if (!ability(p, item, ManiakConfig.reaperCooldownSeconds)) return;
        p.swingArm(EnumHand.MAIN_HAND);
        p.world.playSound(null, p.getPosition(), SoundEvents.ENTITY_VEX_CHARGE, SoundCategory.HOSTILE, 1F, 0.6F);
        effectToAll(p.mcServer, new PacketEffect(PacketEffect.GHOST, 0, target.posX, target.posY, target.posZ));
        wound(target);
    }

    /** Nearest standing survivor the player is looking at. */
    private static EntityLivingBase inFront(EntityPlayerMP p, double reach) {
        Vec3d look = p.getLookVec();
        EntityLivingBase best = null;
        for (EntityLivingBase e : p.world.getEntitiesWithinAABB(EntityLivingBase.class, p.getEntityBoundingBox().grow(reach))) {
            if (e == p || !isPlaying(e) || isDowned(e) || ManiakData.global().rec(e.getUniqueID()).dead
                    || e.isRiding() || !p.canEntityBeSeen(e)) continue;
            Vec3d to = e.getPositionVector().addVector(0, e.height / 2, 0).subtract(p.getPositionEyes(1F));
            if (to.lengthVector() > reach + 0.5 || to.normalize().dotProduct(look) < 0.6) continue;
            if (best == null || p.getDistanceSq(e) < p.getDistanceSq(best)) best = e;
        }
        return best;
    }

    /** The maniac's strike key. */
    public static void maniacAttack(EntityPlayerMP p) {
        // the R key swings whatever weapon is held
        Item held = p.getHeldItemMainhand().getItem();
        if (isManiac(p) && held == ManiakMod.sack) {
            Capture.grabNearest(p);
            return;
        }
        if (isManiac(p) && !isWeapon(held)) {
            message(p, "maniak.msg.noweapon");
            return;
        }
        if (held == ManiakMod.reaper) {
            use(p, (ItemUse) held);
            return;
        }
        Temp t = temp(p);
        long now = p.world.getTotalWorldTime();
        if (!isManiac(p) || p.isSpectator() || now < t.nextAttack || now < t.frozenUntil) return;
        t.nextAttack = now + 24;
        p.swingArm(EnumHand.MAIN_HAND);
        p.world.playSound(null, p.getPosition(), SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP, SoundCategory.HOSTILE, 1F, 0.6F);
        EntityLivingBase target = inFront(p, 3.5);
        if (target != null) wound(target);
    }

    private static void wound(EntityLivingBase victim) {
        long now = victim.world.getTotalWorldTime();
        Temp t = temp(victim);
        if (now < t.woundSafeUntil) return;
        ManiakData data = ManiakData.global();
        ManiakData.Rec rec = data.rec(victim.getUniqueID());
        if (rec.downTicks > 0 || rec.dead) return;
        t.woundSafeUntil = now + 40;
        t.game = null;
        if (victim instanceof EntityPlayerMP) {
            ManiakMod.net.sendTo(new PacketEffect(PacketEffect.HURT, 0, 0, 0, 0), (EntityPlayerMP) victim);
        }
        victim.world.playSound(null, victim.getPosition(), SoundEvents.ENTITY_PLAYER_HURT, SoundCategory.PLAYERS, 1F, 1F);
        victim.world.setEntityState(victim, (byte) 2);
        rec.lives = Math.max(0, rec.lives - 1);
        if (rec.lives == 0) {
            if (rec.downs > 0) {
                rec.downs--;
                rec.downTicks = ManiakConfig.bleedOutSeconds * 20;
                t.revive = 0;
            } else {
                die(victim, data, rec);
            }
        }
        data.markDirty();
    }

    // ---------------------------------------------------------------- traps

    /** A survivor stepped into a trap. Returns false when the trap does not care about whoever it was. */
    static boolean trapped(EntityLivingBase e, BlockTrap.Kind kind, BlockPos pos) {
        if (!isPlaying(e) || isDowned(e) || e.isRiding() || ManiakData.global().rec(e.getUniqueID()).dead) return false;
        Temp t = temp(e);
        long now = now(e);
        WorldServer world = (WorldServer) e.world;
        switch (kind) {
            case BEAR:
                t.woundSafeUntil = 0;
                wound(e);
                freeze(e, 100);
                t.trapUntil = now + 100;
                e.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 100, 6, false, false));
                world.playSound(null, pos, SoundEvents.BLOCK_ANVIL_LAND, SoundCategory.HOSTILE, 0.8F, 1.6F);
                break;
            case NET:
                e.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 160, 3, false, false));
                // a negative jump boost pins the feet to the floor
                e.addPotionEffect(new PotionEffect(MobEffects.JUMP_BOOST, 160, 200, false, false));
                t.stamina = 0;
                t.exhausted = true;
                world.playSound(null, pos, SoundEvents.ENTITY_LEASHKNOT_PLACE, SoundCategory.HOSTILE, 1.5F, 0.5F);
                break;
            case GAS:
                for (EntityLivingBase near : world.getEntitiesWithinAABB(EntityLivingBase.class, new AxisAlignedBB(pos).grow(3))) {
                    if (!isPlaying(near)) continue;
                    near.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 100, 0, false, false));
                    near.addPotionEffect(new PotionEffect(MobEffects.NAUSEA, 200, 0, false, false));
                    near.addPotionEffect(new PotionEffect(MobEffects.SLOWNESS, 100, 1, false, false));
                }
                world.spawnParticle(EnumParticleTypes.SMOKE_LARGE, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
                        60, 1.2, 0.5, 1.2, 0.01);
                world.spawnParticle(EnumParticleTypes.VILLAGER_HAPPY, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                        80, 1.4, 0.7, 1.4, 0.0);
                world.playSound(null, pos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.HOSTILE, 1.2F, 0.6F);
                break;
            default:
                e.addPotionEffect(new PotionEffect(MobEffects.GLOWING, 200, 0, false, false));
                world.playSound(null, pos, SoundEvents.ENTITY_ELDER_GUARDIAN_CURSE, SoundCategory.HOSTILE, 4F, 1.4F);
        }
        String name = kind.name().toLowerCase(java.util.Locale.ROOT);
        if (e instanceof EntityPlayer) message((EntityPlayer) e, "maniak.msg.trap." + name);
        for (EntityPlayerMP p : world.getMinecraftServer().getPlayerList().getPlayers()) {
            if (isManiac(p)) {
                p.sendMessage(new TextComponentTranslation("maniak.msg.trap.sprung",
                        new TextComponentTranslation("tile.maniak." + name + "_trap.name"), e.getName()));
            }
        }
        return true;
    }

    /** Pressing the key pries the jaws of a bear trap open a little sooner. */
    static void pry(EntityPlayerMP p) {
        Temp t = temp(p);
        long now = now(p);
        if (now >= t.trapUntil || now < t.nextPry) return;
        t.nextPry = now + 3;
        t.trapUntil -= 8;
        t.frozenUntil -= 8;
        if (now >= t.trapUntil) {
            p.removePotionEffect(MobEffects.SLOWNESS);
            message(p, "maniak.msg.trap.free");
        }
    }

    // ---------------------------------------------------------------- vents

    public static void enterVent(EntityPlayerMP p, BlockPos pos) {
        if (isManiac(p) || p.isSpectator() || isDowned(p) || p.isRiding() || p.getDistanceSqToCenter(pos) > 9) return;
        crawling.add(p.getUniqueID());
        fromVent.add(p.getUniqueID());
        p.setPositionAndUpdate(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        send(p, -1, false);
    }

    public static void toggleCrawl(EntityPlayerMP p) {
        fromVent.remove(p.getUniqueID());
        if (crawling.contains(p.getUniqueID())) {
            if (canStand(p)) crawling.remove(p.getUniqueID());
        } else if (!isManiac(p) && !p.isSpectator() && !p.isRiding()) {
            crawling.add(p.getUniqueID());
        }
        send(p, -1, false);
    }

    private static boolean canStand(EntityPlayer p) {
        AxisAlignedBB b = p.getEntityBoundingBox();
        return p.world.getCollisionBoxes(p, new AxisAlignedBB(b.minX, b.minY + 0.001, b.minZ,
                b.maxX, b.minY + 1.8, b.maxZ)).isEmpty();
    }

    private static boolean touchesVent(EntityPlayer p) {
        AxisAlignedBB b = p.getEntityBoundingBox().grow(0.1);
        for (BlockPos.MutableBlockPos pos : BlockPos.getAllInBoxMutable(new BlockPos(b.minX, b.minY + 0.2, b.minZ),
                new BlockPos(b.maxX, b.minY + 0.5, b.maxZ))) {
            if (p.world.getBlockState(pos).getBlock() instanceof BlockVent) return true;
        }
        return false;
    }

    /** Runs on both sides so the client can walk into 1 block high ducts. */
    public static void shrink(EntityPlayer p) {
        AxisAlignedBB b = p.getEntityBoundingBox();
        p.width = 0.6F;
        p.height = 0.6F;
        p.setEntityBoundingBox(new AxisAlignedBB(b.minX, b.minY, b.minZ, b.maxX, b.minY + 0.6, b.maxZ));
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (e.player.world.isRemote ? ManiakMod.proxy.isCrawling(e.player)
                : crawling.contains(e.player.getUniqueID())) {
            shrink(e.player);
        }
    }

    // ---------------------------------------------------------------- tick

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        ticks++;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (ticks % 10 == 0) {
            for (WorldServer world : server.worlds) updateBlocks(world, ManiakData.get(world));
        }
        ManiakData global = ManiakData.global();
        for (EntityPlayerMP p : new ArrayList<EntityPlayerMP>(server.getPlayerList().getPlayers())) {
            tickPlayer(p, global);
            if (ticks % 4 == 0) send(p, -1, false);
        }
        for (EntityBot bot : bots(server)) tickBot(bot, global);
        Capture.tick(server);
        Round.tick(server);
    }

    private static void tickBot(EntityBot bot, ManiakData global) {
        Temp t = temp(bot);
        ManiakData.Rec rec = global.rec(bot.getUniqueID());
        long now = bot.world.getTotalWorldTime();
        if (t.sinkUntil > 0 && now >= t.sinkUntil) {
            t.sinkUntil = 0;
            sendToSpawn(bot);
        }
        if (rec.downTicks > 0) {
            if (now - t.lastRevive > 10) t.revive = 0;
            if (Capture.state(bot) == Capture.FREE && --rec.downTicks == 0) die(bot, global, rec);
            global.markDirty();
        }
    }

    private static void tickPlayer(EntityPlayerMP p, ManiakData global) {
        Temp t = temp(p);
        ManiakData.Rec rec = global.rec(p.getUniqueID());
        long now = p.world.getTotalWorldTime();

        if (t.sinkUntil > 0 && now >= t.sinkUntil) {
            t.sinkUntil = 0;
            sendToSpawn(p);
        }
        if (crawling.contains(p.getUniqueID()) && fromVent.contains(p.getUniqueID()) && ticks % 5 == 0 && !touchesVent(p) && canStand(p)) {
            // left the duct
            crawling.remove(p.getUniqueID());
        }

        boolean playing = isPlaying(p);
        double speed = 0;
        if (isManiac(p)) speed = ManiakConfig.maniacSpeedPerWin * level(p);
        if (isManiac(p) && now < t.sawUntil) {
            speed += 0.45;
            tickSaw(p);
        }
        // the saw has run: hit something, timed out or was knocked out of the hands
        if (t.sawing && now >= t.sawUntil) {
            t.sawing = false;
            reloadSaw(p);
        }
        if (playing) {
            speed = 0.02 * rec.upgrades[2];
            if (rec.lives == 2) speed -= 0.15;
            if (rec.lives <= 1) speed -= 0.30;

            p.getFoodStats().setFoodLevel(20);
            if (p.isSprinting() && !t.exhausted) t.stamina = Math.max(0, t.stamina - 0.8);
            else t.stamina = Math.min(100, t.stamina + 0.5);
            if (t.stamina <= 0) t.exhausted = true;
            if (t.stamina >= 25) t.exhausted = false;

            if (rec.downTicks > 0) {
                if (now - t.lastRevive > 10) t.revive = 0;
                if (Capture.state(p) == Capture.FREE && --rec.downTicks == 0) die(p, global, rec);
                global.markDirty();
            }
            if (ticks % 5 == 0) checkWin(p);
        }
        setSpeed(p, speed);
    }

    private static void setSpeed(EntityPlayer p, double amount) {
        IAttributeInstance a = p.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED);
        AttributeModifier old = a.getModifier(SPEED_ID);
        if (old != null && old.getAmount() == amount) return;
        if (old != null) a.removeModifier(old);
        if (amount != 0) a.applyModifier(new AttributeModifier(SPEED_ID, "maniak", amount, 2).setSaved(false));
    }

    private static void checkWin(EntityPlayerMP p) {
        ManiakData data = ManiakData.get(p.world);
        if (!data.allDone() || data.gates.isEmpty()) return;
        BlockPos at = new BlockPos(p.posX, p.posY + 0.5, p.posZ);
        if (!data.gates.contains(at)) return;
        crawling.remove(p.getUniqueID());
        if (Round.active()) Round.escaped(p);
        else escapeOutsideRound(p);
    }

    /** Without a round from the lobby escaping works as it always did. */
    static void escapeOutsideRound(EntityPlayerMP p) {
        Scoreboard board = p.world.getScoreboard();
        board.getOrCreateScore(p.getName(), wins(board)).increaseScore(1);
        board.addPlayerToTeam(p.getName(), WINNERS);
        for (EntityPlayerMP other : p.mcServer.getPlayerList().getPlayers()) {
            other.sendMessage(new TextComponentTranslation("maniak.msg.escaped", p.getName()));
        }
    }

    private static void die(EntityLivingBase e, ManiakData data, ManiakData.Rec rec) {
        rec.downTicks = 0;
        rec.lives = 0;
        rec.dead = true;
        data.markDirty();
        if (!(e instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) e;
        p.dismountRidingEntity();
        crawling.remove(p.getUniqueID());
        p.inventory.dropAllItems();
        if (Round.active()) Round.died(p);
        else if (ManiakConfig.spectatorOnDeath) p.setGameType(GameType.SPECTATOR);
    }

    // ---------------------------------------------------------------- events

    @SubscribeEvent
    public static void attack(LivingAttackEvent e) {
        EntityLivingBase victim = e.getEntityLiving();
        if (victim.world.isRemote || !(victim instanceof EntityPlayerMP || victim instanceof EntityBot)) return;
        if (e.getSource() == DamageSource.OUT_OF_WORLD) return;
        boolean playing = isPlaying(victim);
        if (victim instanceof EntityBot || inTeam(victim, WINNERS) || playing) e.setCanceled(true);
        // survivors lose hearts, not health, and only to the maniac
        Entity source = e.getSource().getImmediateSource();
        if (!playing || !(source instanceof EntityPlayer) || !isManiac((EntityPlayer) source) || victim.isRiding()) return;
        EntityPlayerMP attacker = (EntityPlayerMP) source;
        Item weapon = attacker.getHeldItemMainhand().getItem();
        if (!isWeapon(weapon) || victim.world.getTotalWorldTime() < temp(attacker).frozenUntil) return;
        if (weapon == ManiakMod.chainsaw) {
            // an empty saw is just a lump of metal until it has been reloaded
            if (attacker.getCooldownTracker().hasCooldown(weapon)) return;
            temp(attacker).sawUntil = 0;
            temp(attacker).sawing = false;
            reloadSaw(attacker);
        }
        wound(victim);
    }

    /** Shift + hold right click lifts a downed survivor; bandages and medkits also work on others. */
    @SubscribeEvent
    public static void revive(PlayerInteractEvent.EntityInteract e) {
        if (e.getWorld().isRemote || e.getHand() != EnumHand.MAIN_HAND || !(e.getTarget() instanceof EntityLivingBase)) return;
        EntityPlayer helper = e.getEntityPlayer();
        EntityLivingBase target = (EntityLivingBase) e.getTarget();
        if (!(target instanceof EntityPlayerMP || target instanceof EntityBot)) return;
        if (isManiac(helper) && helper.getHeldItemMainhand().getItem() == ManiakMod.sack) {
            Capture.grab((EntityPlayerMP) helper, target);
            return;
        }
        if (Capture.state(target) == Capture.SACK) return;
        if (isManiac(helper) || isDowned(helper) || !isPlaying(target)) return;
        ManiakData data = ManiakData.global();
        ManiakData.Rec rec = data.rec(target.getUniqueID());
        if (rec.dead) return;
        if (rec.downTicks == 0) {
            ItemStack held = helper.getHeldItemMainhand();
            int heal = held.getItem() == ManiakMod.medkit ? 2 : held.getItem() == ManiakMod.bandage ? 1 : 0;
            if (heal == 0 || rec.lives >= ManiakConfig.lives) return;
            rec.lives = Math.min(ManiakConfig.lives, rec.lives + heal);
            if (!helper.isCreative()) held.shrink(1);
            data.markDirty();
            return;
        }
        if (!helper.isSneaking()) return;
        Temp t = temp(target);
        long now = target.world.getTotalWorldTime();
        t.revive += Math.max(0, Math.min(4, now - t.lastRevive));
        t.lastRevive = now;
        double need = ManiakConfig.reviveSeconds * 20 / (1 + 0.15 * data.rec(helper.getUniqueID()).upgrades[0]);
        message(helper, "maniak.msg.reviving", (int) Math.min(100, t.revive * 100 / need));
        if (t.revive >= need) {
            rec.downTicks = 0;
            rec.lives = 1;
            data.markDirty();
            t.revive = 0;
            Capture.release(target);
        }
    }

    /** Downed players cannot interact with anything. */
    @SubscribeEvent
    public static void noInteract(PlayerInteractEvent e) {
        if (e.isCancelable() && !e.getWorld().isRemote && isDowned(e.getEntityPlayer())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void noAttack(AttackEntityEvent e) {
        EntityPlayer p = e.getEntityPlayer();
        if (!p.world.isRemote && (isDowned(p) || p.world.getTotalWorldTime() < temp(p).frozenUntil)) e.setCanceled(true);
    }

    /** Only these take hearts. */
    private static boolean isWeapon(Item item) {
        return item == ManiakMod.cleaver || item == ManiakMod.reaper || item == ManiakMod.chainsaw;
    }

    private static boolean isManiacTool(Item item) {
        return item == ManiakMod.phase || item == ManiakMod.scream || item == ManiakMod.reaper
                || item == ManiakMod.cleaver || item == ManiakMod.chainsaw || item == ManiakMod.sack
                || item instanceof ItemTrap;
    }

    /** The maniac cannot throw away abilities or weapons (creative can). */
    @SubscribeEvent
    public static void noToss(ItemTossEvent e) {
        EntityPlayer p = e.getPlayer();
        ItemStack stack = e.getEntityItem().getItem();
        if (p.world.isRemote || p.isCreative() || !isManiac(p) || !isManiacTool(stack.getItem())) return;
        e.setCanceled(true);
        p.inventory.addItemStackToInventory(stack.copy());
        ((EntityPlayerMP) p).sendContainerToPlayer(p.inventoryContainer);
        message(p, "maniak.msg.notoss");
    }

    /** Nor lose them on death: they come back on respawn. */
    @SubscribeEvent
    public static void keepTools(PlayerDropsEvent e) {
        EntityPlayer p = e.getEntityPlayer();
        if (p.world.isRemote || !isManiac(p)) return;
        List<ItemStack> saved = new ArrayList<ItemStack>();
        for (java.util.Iterator<EntityItem> it = e.getDrops().iterator(); it.hasNext(); ) {
            ItemStack stack = it.next().getItem();
            if (isManiacTool(stack.getItem())) {
                saved.add(stack.copy());
                it.remove();
            }
        }
        if (!saved.isEmpty()) keptTools.put(p.getUniqueID(), saved);
    }

    /** Generators and computers: survival cannot break them at all, creative only with the wrench. */
    @SubscribeEvent
    public static void protectMachines(BlockEvent.BreakEvent e) {
        if (!(e.getState().getBlock() instanceof BlockMachine)) return;
        EntityPlayer p = e.getPlayer();
        if (p.isCreative() && p.getHeldItemMainhand().getItem() == ManiakMod.wrench) return;
        e.setCanceled(true);
        if (p.isCreative()) message(p, "maniak.msg.needwrench");
    }

    /** Dropped items never despawn and are only picked up by right click. */
    @SubscribeEvent
    public static void itemSpawn(EntityJoinWorldEvent e) {
        if (!e.getWorld().isRemote && e.getEntity() instanceof EntityItem) {
            ((EntityItem) e.getEntity()).lifespan = Integer.MAX_VALUE;
        }
    }

    @SubscribeEvent
    public static void autoPickup(EntityItemPickupEvent e) {
        e.setCanceled(true);
    }

    public static void pickup(EntityPlayerMP p, int id) {
        Entity entity = p.world.getEntityByID(id);
        if (!(entity instanceof EntityItem) || entity.isDead || p.isSpectator() || isDowned(p)
                || p.getDistanceSq(entity) > 25) return;
        if (isManiac(p)) {
            message(p, "maniak.msg.noloot");
            return;
        }
        EntityItem item = (EntityItem) entity;
        ItemStack stack = item.getItem().copy();
        p.inventory.addItemStackToInventory(stack);
        if (stack.isEmpty()) item.setDead();
        else item.setItem(stack);
        p.world.playSound(null, p.getPosition(), SoundEvents.ENTITY_ITEM_PICKUP, SoundCategory.PLAYERS, 0.4F, 1.4F);
    }

    /** Death by anything else (for example /kill). */
    @SubscribeEvent
    public static void death(LivingDeathEvent e) {
        if (!(e.getEntityLiving() instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) e.getEntityLiving();
        if (!isPlaying(p)) return;
        ManiakData data = ManiakData.global();
        ManiakData.Rec rec = data.rec(p.getUniqueID());
        rec.dead = true;
        rec.lives = 0;
        rec.downTicks = 0;
        data.markDirty();
        Round.died(p);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) e.player;
        List<ItemStack> saved = keptTools.remove(p.getUniqueID());
        if (saved != null) {
            for (ItemStack stack : saved) p.inventory.addItemStackToInventory(stack);
        }
        if (isManiac(p)) sendToSpawn(p);
        else if (ManiakConfig.spectatorOnDeath && ManiakData.global().rec(p.getUniqueID()).dead) {
            p.setGameType(GameType.SPECTATOR);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.player.getRidingEntity() instanceof EntitySeat) e.player.dismountRidingEntity();
    }

    // ---------------------------------------------------------------- reset

    private static boolean isGameItem(Item item) {
        return item.getRegistryName() != null && item.getRegistryName().getResourceDomain().equals(ManiakMod.ID)
                && item != ManiakMod.panel && item != ManiakMod.wrench && item != ManiakMod.gatePlacer && item != ManiakMod.phase
                && item != ManiakMod.scream && item != ManiakMod.chainsaw && item != ManiakMod.sack && item != ManiakMod.cleaver && item != ManiakMod.reaper && item != ManiakMod.horns && item != ManiakMod.mask
                && item != ManiakMod.backpack && item != ManiakMod.headlamp && !(item instanceof ItemTrap) && !(item instanceof net.minecraft.item.ItemBlock);
    }

    /** Everyone alive again with full hearts and knockdown chances. */
    public static void reviveAll(MinecraftServer server) {
        ManiakData global = ManiakData.global();
        for (EntityPlayerMP p : server.getPlayerList().getPlayers()) {
            if (global.rec(p.getUniqueID()).dead && p.isSpectator()) p.setGameType(GameType.SURVIVAL);
        }
        for (ManiakData.Rec rec : global.players.values()) {
            rec.lives = ManiakConfig.lives;
            rec.downs = ManiakConfig.knockdowns;
            rec.downTicks = 0;
            rec.dead = false;
        }
        global.markDirty();
    }

    /** "all" is everything except the wins. */
    public static void resetPart(MinecraftServer server, String what) {
        boolean all = what.equals("all");
        if (all || what.equals("progress")) reset(server);
        if (all || what.equals("players")) reviveAll(server);
        if (all || what.equals("shop")) {
            ManiakData global = ManiakData.global();
            for (ManiakData.Rec rec : global.players.values()) {
                rec.coins = 0;
                rec.owned[0] = rec.owned[1] = 0;
                java.util.Arrays.fill(rec.worn, 0);
                java.util.Arrays.fill(rec.upgrades, 0);
            }
            global.markDirty();
        }
        if (what.equals("loot")) {
            for (WorldServer world : server.worlds) refreshLoot(world, ManiakData.get(world));
        }
    }

    /** The code typed into a radio next to the player. */
    public static void radio(EntityPlayerMP p, int typed) {
        if (isManiac(p) || p.isSpectator() || isDowned(p)) return;
        ManiakData data = ManiakData.get(p.world);
        BlockPos radio = null;
        for (BlockPos pos : data.radios) {
            if (p.getDistanceSqToCenter(pos) < 36) radio = pos;
        }
        Temp t = temp(p);
        long now = p.world.getTotalWorldTime();
        if (radio == null) return;
        if (!data.machines.isEmpty() && !data.allDone()) {
            message(p, "maniak.msg.radio.locked");
        } else if (EntityHeli.find(p.world) != null) {
            message(p, "maniak.msg.radio.coming");
        } else if (now < t.nextAttack) {
            message(p, "maniak.msg.radio.wait");
        } else if (typed != data.code) {
            t.nextAttack = now + 100;
            message(p, "maniak.msg.radio.wrong");
            p.world.playSound(null, radio, SoundEvents.BLOCK_NOTE_BASS, SoundCategory.BLOCKS, 1F, 0.5F);
        } else {
            BlockPos pad = radio.offset(EnumFacing.SOUTH, 6);
            double best = Double.MAX_VALUE;
            for (BlockPos pos : data.helipads) {
                if (pos.distanceSq(radio) < best) {
                    best = pos.distanceSq(radio);
                    pad = pos;
                }
            }
            EntityHeli.call(p.world, pad);
            p.world.playSound(null, radio, SoundEvents.BLOCK_NOTE_PLING, SoundCategory.BLOCKS, 2F, 1.5F);
            for (EntityPlayerMP other : p.mcServer.getPlayerList().getPlayers()) {
                other.sendMessage(new TextComponentTranslation("maniak.msg.radio.called", p.getName()));
            }
        }
    }

    public static void skin(EntityPlayerMP p) {
        if (!isManiac(p) && !p.isCreative()) return;
        ManiakData data = ManiakData.global();
        ManiakData.Rec rec = data.rec(p.getUniqueID());
        rec.skin = (rec.skin + 1) % 2;
        data.markDirty();
        message(p, "maniak.msg.skin." + rec.skin);
    }

    public static void reset(EntityPlayerMP sender) {
        reset(sender.mcServer);
    }

    /** Teams, spawns (one survivor per spawn block), tools, then the intro. */
    public static boolean startRound(MinecraftServer server, String maniacName) {
        WorldServer world = server.getWorld(0);
        ManiakData data = ManiakData.get(world);
        List<EntityPlayerMP> survivors = new ArrayList<EntityPlayerMP>();
        EntityPlayerMP maniac = null;
        for (EntityPlayerMP p : server.getPlayerList().getPlayers()) {
            if (p.getName().equals(maniacName)) maniac = p;
            else survivors.add(p);
        }
        if (maniac == null) return false;
        List<BlockPos> spots = new ArrayList<BlockPos>(data.playerSpawns);
        if (!spots.isEmpty() && spots.size() < survivors.size()) {
            for (EntityPlayerMP p : server.getPlayerList().getPlayers()) {
                p.sendMessage(new TextComponentTranslation("maniak.msg.nospawns", spots.size(), survivors.size()));
            }
            return false;
        }
        Scoreboard board = world.getScoreboard();
        board.addPlayerToTeam(maniac.getName(), MANIAC);
        for (EntityPlayerMP p : survivors) board.addPlayerToTeam(p.getName(), SURVIVOR);
        for (EntityPlayerMP p : server.getPlayerList().getPlayers()) {
            if (p.dimension != 0) p.changeDimension(0);
            if (p.isSpectator()) p.setSpectatingEntity(p);
            p.setGameType(GameType.SURVIVAL);
        }
        reset(server);
        Collections.shuffle(spots, random);
        for (int i = 0; i < survivors.size(); i++) {
            EntityPlayerMP p = server.getPlayerList().getPlayerByUsername(survivors.get(i).getName());
            if (!spots.isEmpty()) {
                BlockPos pos = spots.get(i);
                p.setPositionAndUpdate(pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5);
            }
        }
        maniac = server.getPlayerList().getPlayerByUsername(maniacName);
        List<EntityPlayerMP> alive = new ArrayList<EntityPlayerMP>();
        for (EntityPlayerMP p : survivors) alive.add(server.getPlayerList().getPlayerByUsername(p.getName()));
        for (EntityPlayerMP p : server.getPlayerList().getPlayers()) {
            p.inventory.clear();
        }
        if (data.kit.isEmpty()) {
            for (Item tool : new Item[]{ManiakMod.cleaver, ManiakMod.chainsaw, ManiakMod.sack, ManiakMod.scream,
                    ManiakMod.phase, ManiakMod.bearTrap, ManiakMod.netTrap, ManiakMod.gasTrap, ManiakMod.alarmTrap}) {
                maniac.inventory.addItemStackToInventory(new ItemStack(tool));
            }
        } else {
            for (ItemStack stack : data.kit) maniac.inventory.addItemStackToInventory(stack.copy());
        }
        for (EntityPlayerMP p : server.getPlayerList().getPlayers()) p.inventoryContainer.detectAndSendChanges();
        Round.start(maniac, alive);
        data.tasks = true;
        data.markDirty();
        for (EntityPlayerMP p : server.getPlayerList().getPlayers()) {
            freeze(p, 200);
            ManiakMod.net.sendTo(new PacketEffect(PacketEffect.INTRO, 0, 0, 0, 0), p);
        }
        // the maniac rises from his pentagram once everybody can see again
        temp(maniac).sinkUntil = now(maniac) + 200;
        return true;
    }

    private static void reset(MinecraftServer server) {
        Scoreboard board = server.getWorld(0).getScoreboard();
        ScorePlayerTeam winners = board.getTeam(WINNERS);
        if (winners != null) {
            for (String name : new ArrayList<String>(winners.getMembershipCollection())) {
                board.addPlayerToTeam(name, SURVIVOR);
            }
        }
        temps.clear();
        crawling.clear();
        Capture.clear();
        BlockTrap.clear(server);
        reviveAll(server);
        for (EntityPlayerMP p : server.getPlayerList().getPlayers()) {
            p.dismountRidingEntity();
            p.getCooldownTracker().removeCooldown(ManiakMod.phase);
            p.getCooldownTracker().removeCooldown(ManiakMod.scream);
            p.getCooldownTracker().removeCooldown(ManiakMod.reaper);
            p.getCooldownTracker().removeCooldown(ManiakMod.chainsaw);
            temp(p).sawUntil = 0;
            temp(p).sawing = false;
            for (Item trap : new Item[]{ManiakMod.bearTrap, ManiakMod.netTrap, ManiakMod.gasTrap, ManiakMod.alarmTrap}) {
                p.getCooldownTracker().removeCooldown(trap);
            }
            p.removePotionEffect(MobEffects.BLINDNESS);
            p.removePotionEffect(MobEffects.GLOWING);
            if (!p.isCreative()) {
                for (int i = 0; i < p.inventory.getSizeInventory(); i++) {
                    if (isGameItem(p.inventory.getStackInSlot(i).getItem())) {
                        p.inventory.setInventorySlotContents(i, ItemStack.EMPTY);
                    }
                }
            }
        }
        for (WorldServer world : server.worlds) {
            ManiakData data = ManiakData.get(world);
            for (Map.Entry<BlockPos, ManiakData.Machine> e : data.machines.entrySet()) {
                ManiakData.Machine m = e.getValue();
                m.progress = 0;
                m.solved = 0;
                m.fuel = 0;
                m.used = 0;
                IBlockState state = world.getBlockState(e.getKey());
                if (state.getBlock() instanceof BlockMachine) {
                    world.setBlockState(e.getKey(), state.withProperty(BlockMachine.DONE, false), 3);
                }
            }
            data.code = 1000 + random.nextInt(9000);
            data.markDirty();
            updateBlocks(world, data);
            refreshLoot(world, data);
        }
        for (EntityLivingBase e : everyone(server)) {
            if (isManiac(e)) sendToSpawn(e);
        }
    }

    public static void refreshLoot(EntityPlayerMP sender) {
        for (WorldServer world : sender.mcServer.worlds) refreshLoot(world, ManiakData.get(world));
    }

    /**
     * Removes old dropped loot and spawns new. Spots set up for an item give that item; the others give
     * a random one, plus enough petrol for every generator.
     */
    private static void refreshLoot(WorldServer world, ManiakData data) {
        for (BlockPos pos : data.loot) world.getChunkFromBlockCoords(pos);
        for (Entity entity : new ArrayList<Entity>(world.loadedEntityList)) {
            if (!(entity instanceof EntityItem)) continue;
            boolean old = isGameItem(((EntityItem) entity).getItem().getItem());
            for (BlockPos pos : data.loot) {
                old |= entity.getDistanceSqToCenter(pos) < 2.25;
            }
            if (old) entity.setDead();
        }
        if (data.loot.isEmpty()) return;
        List<BlockPos> free = new ArrayList<BlockPos>();
        int fuel = data.total(false) * ManiakConfig.generatorFuelNeeded;
        for (BlockPos pos : data.loot) {
            List<ItemStack> set = data.lootItems.get(pos);
            if (set == null || set.isEmpty()) {
                free.add(pos);
                continue;
            }
            if (data.lootOneOf.contains(pos)) set = Collections.singletonList(set.get(random.nextInt(set.size())));
            for (ItemStack stack : set) {
                if (stack.getItem() != ManiakMod.canister) {
                    drop(world, pos, stack.copy());
                    continue;
                }
                // a can without a set amount gets a random one
                ItemStack can = stack.hasTagCompound() ? stack.copy() : ItemCanister.create(100 + random.nextInt(101));
                fuel -= ItemCanister.fuel(can);
                drop(world, pos, can);
            }
        }
        Item[] extra = {ManiakMod.bandage, ManiakMod.medkit, ManiakMod.toolbox, ManiakMod.hackchip,
                ManiakMod.stunner, ManiakMod.cross, ManiakMod.bandage, ManiakMod.pepper};
        for (BlockPos pos : free) drop(world, pos, new ItemStack(extra[random.nextInt(extra.length)]));
        List<BlockPos> spots = new ArrayList<BlockPos>(free.isEmpty() ? data.loot : free);
        Collections.shuffle(spots, random);
        for (int i = 0; fuel > 0; i++) {
            int can = 100 + random.nextInt(101);
            fuel -= can;
            drop(world, spots.get(i % spots.size()), ItemCanister.create(can));
        }
    }

    private static void drop(World world, BlockPos pos, ItemStack stack) {
        EntityItem item = new EntityItem(world, pos.getX() + 0.25 + random.nextDouble() * 0.5,
                pos.getY() + 0.2, pos.getZ() + 0.25 + random.nextDouble() * 0.5, stack);
        item.motionX = item.motionY = item.motionZ = 0;
        world.spawnEntity(item);
    }

    public static void resetWins(EntityPlayerMP sender) {
        Scoreboard board = sender.world.getScoreboard();
        ScoreObjective o = wins(board);
        for (Score score : new ArrayList<Score>(board.getSortedScores(o))) {
            board.removeObjectiveFromEntity(score.getPlayerName(), o);
        }
    }

    // ---------------------------------------------------------------- sync

    public static void send(EntityPlayerMP to, float work, boolean computer) {
        ManiakData data = ManiakData.get(to.world);
        ManiakData global = ManiakData.global();
        Temp t = temp(to);
        long now = to.world.getTotalWorldTime();
        ManiakData.Rec mine = global.rec(to.getUniqueID());

        PacketState s = new PacketState();
        s.genDone = data.done(false);
        s.genTotal = data.total(false);
        s.pcDone = data.done(true);
        s.pcTotal = data.total(true);
        s.work = work;
        s.computer = computer;
        s.playing = isPlaying(to);
        s.lives = mine.lives;
        s.stamina = (int) t.stamina;
        s.exhausted = t.exhausted;
        s.downSeconds = Capture.state(to) == Capture.FREE ? (mine.downTicks + 19) / 20 : 0;
        s.hookSeconds = Capture.hookSeconds(to);
        s.frozen = now < t.frozenUntil || Capture.state(to) == Capture.SACK || Capture.state(to) == Capture.HOOK;
        s.tasks = global.tasks;
        ManiakData here = ManiakData.get(to.world);
        s.code = here.machines.isEmpty() || here.allDone() ? here.code : -1;
        EntityHeli heli = EntityHeli.find(to.world);
        if (heli != null) {
            s.heliPhase = heli.phase();
            s.heliSeconds = heli.countdown();
        }
        s.owned = mine.owned.clone();
        s.balance = Shop.balance(to);
        s.myWins = Shop.winCount(to);
        s.downs = mine.downs;
        s.upgrades = mine.upgrades.clone();

        for (EntityLivingBase p : everyone(to.mcServer)) {
            ManiakData.Rec rec = global.rec(p.getUniqueID());
            PacketState.Entry entry = new PacketState.Entry();
            entry.name = p.getName();
            entry.team = isManiac(p) ? 0 : inTeam(p, SURVIVOR) ? 1 : inTeam(p, WINNERS) ? 2 : 3;
            entry.lives = rec.lives;
            entry.downs = rec.downs;
            entry.dead = rec.dead;
            entry.capture = Capture.state(p);
            entry.downed = rec.downTicks > 0 && entry.capture == Capture.FREE;
            entry.crawl = crawling.contains(p.getUniqueID());
            entry.worn = rec.worn.clone();
            entry.skin = rec.skin;
            entry.morphed = p instanceof EntityPlayer && Morphs.isMorphed((EntityPlayer) p);
            s.players.add(entry);
        }
        Scoreboard board = to.world.getScoreboard();
        for (Score score : board.getSortedScores(wins(board))) {
            s.wins.add(score.getPlayerName() + "\n" + score.getScorePoints());
        }
        ManiakMod.net.sendTo(s, to);
    }
}
