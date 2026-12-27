package com.maniak.mod;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.scoreboard.ScorePlayerTeam;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.GameType;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = ManiakMod.ID)
public class GameEvents {
    /** Colors of the 16 formatting codes 0-f. */
    private static final int[] COLORS = {
            0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
            0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};

    private static final Map<UUID, Long> lastWork = new HashMap<UUID, Long>();
    private static int ticks;

    public static boolean isManiac(EntityPlayer player) {
        ScorePlayerTeam team = player.world.getScoreboard().getPlayersTeam(player.getName());
        return team != null && team.getName().equalsIgnoreCase(ManiakConfig.maniacTeam);
    }

    private static int teamColor(EntityPlayer player) {
        ScorePlayerTeam team = player.world.getScoreboard().getPlayersTeam(player.getName());
        int color = 0x777777;
        if (team != null) {
            // prefix + "" + suffix; the first color code is the team color
            String format = team.formatString("");
            for (int i = 0; i + 1 < format.length(); i++) {
                if (format.charAt(i) != '\u00a7') continue;
                int index = "0123456789abcdef".indexOf(Character.toLowerCase(format.charAt(i + 1)));
                if (index >= 0) return COLORS[index];
            }
        }
        return color;
    }

    private static ManiakData deadData() {
        return ManiakData.get(FMLCommonHandler.instance().getMinecraftServerInstance().getWorld(0));
    }

    /** Called every 4 ticks while right click is held on a generator or computer. */
    public static void work(EntityPlayerMP player, BlockPos pos) {
        if (isManiac(player) || player.isSpectator()) return;
        ManiakData data = ManiakData.get(player.world);
        ManiakData.Machine m = data.machines.get(pos);
        if (m == null || m.done()) return;
        if (m.computer && !data.generatorsReady()) {
            player.sendStatusMessage(new TextComponentTranslation("maniak.msg.locked"), true);
            return;
        }
        long now = player.world.getTotalWorldTime();
        Long last = lastWork.put(player.getUniqueID(), now);
        double step = last == null ? 4 : Math.max(0, Math.min(4, now - last));
        ItemStack boost = new ItemStack(m.computer ? ManiakMod.hackchip : ManiakMod.toolbox);
        if (player.getHeldItemMainhand().getItem() == boost.getItem()
                || player.getHeldItemOffhand().getItem() == boost.getItem()) {
            step *= ManiakConfig.boostMultiplier;
        }
        m.progress = Math.min(m.need(), m.progress + step);
        data.markDirty();
        if (m.done()) {
            IBlockState state = player.world.getBlockState(pos);
            if (state.getBlock() instanceof BlockMachine) {
                player.world.setBlockState(pos, state.withProperty(BlockMachine.DONE, true), 3);
            }
            data.updateGates(player.world);
            broadcast(player.mcServer);
        }
        send(player, (float) (m.progress / m.need()), m.computer);
    }

    public static void reset(EntityPlayerMP sender) {
        MinecraftServer server = sender.mcServer;
        for (net.minecraft.world.WorldServer world : server.worlds) {
            ManiakData.get(world).reset(world);
        }
        ManiakData deadData = deadData();
        for (EntityPlayerMP p : server.getPlayerList().getPlayers()) {
            if (deadData.dead.contains(p.getUniqueID()) && p.isSpectator()) p.setGameType(GameType.SURVIVAL);
        }
        deadData.dead.clear();
        deadData.markDirty();
        lastWork.clear();
        broadcast(server);
    }

    public static void send(EntityPlayerMP to, float work, boolean computer) {
        ManiakData data = ManiakData.get(to.world);
        ManiakData deadData = deadData();
        List<PacketState.Entry> list = new ArrayList<PacketState.Entry>();
        for (EntityPlayerMP p : to.mcServer.getPlayerList().getPlayers()) {
            boolean alive = !p.isSpectator() && !deadData.dead.contains(p.getUniqueID());
            list.add(new PacketState.Entry(p.getName(), teamColor(p), alive));
        }
        ManiakMod.net.sendTo(new PacketState(data.done(false), data.total(false),
                data.done(true), data.total(true), work, computer, list), to);
    }

    private static void broadcast(MinecraftServer server) {
        for (EntityPlayerMP p : server.getPlayerList().getPlayers()) send(p, -1, false);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || ++ticks % 10 != 0) return;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        for (net.minecraft.world.WorldServer world : server.worlds) {
            ManiakData.get(world).updateGates(world);
        }
        broadcast(server);
    }

    @SubscribeEvent
    public static void death(LivingDeathEvent e) {
        if (!(e.getEntityLiving() instanceof EntityPlayerMP)) return;
        EntityPlayerMP p = (EntityPlayerMP) e.getEntityLiving();
        if (isManiac(p) || ManiakData.get(p.world).machines.isEmpty()) return;
        ManiakData data = deadData();
        data.dead.add(p.getUniqueID());
        data.markDirty();
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (ManiakConfig.spectatorOnDeath && e.player instanceof EntityPlayerMP
                && deadData().dead.contains(e.player.getUniqueID())) {
            ((EntityPlayerMP) e.player).setGameType(GameType.SPECTATOR);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.player.getRidingEntity() instanceof EntitySeat) e.player.dismountRidingEntity();
    }

    @SubscribeEvent
    public static void attack(LivingAttackEvent e) {
        // hidden players cannot be hurt
        if (e.getEntityLiving().getRidingEntity() instanceof EntitySeat) e.setCanceled(true);
        // a stunned maniac cannot hit
        Entity source = e.getSource().getTrueSource();
        if (source instanceof EntityPlayer
                && source.getEntityData().getLong("maniakStun") > source.world.getTotalWorldTime()) {
            e.setCanceled(true);
        }
    }
}
