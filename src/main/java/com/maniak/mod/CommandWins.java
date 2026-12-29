package com.maniak.mod;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.scoreboard.Score;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.text.TextComponentString;

import java.util.ArrayList;
import java.util.List;

/** /maniakwins add|set|reset|resetcoins <player|all> [amount] */
public class CommandWins extends CommandBase {
    @Override
    public String getName() {
        return "maniakwins";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/maniakwins add|set <player|all> <number>  |  reset|resetcoins <player|all>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length < 2) throw new WrongUsageException(getUsage(sender));
        String action = args[0], who = args[1];
        if (action.equals("resetcoins")) {
            ManiakData data = ManiakData.global();
            if (who.equals("all")) {
                for (ManiakData.Rec rec : data.players.values()) rec.coins = 0;
            } else {
                data.rec(getPlayer(server, sender, who).getUniqueID()).coins = 0;
            }
            data.markDirty();
        } else {
            boolean set = action.equals("set"), add = action.equals("add");
            if (!(set || add || action.equals("reset")) || ((set || add) && args.length < 3)) {
                throw new WrongUsageException(getUsage(sender));
            }
            int amount = set || add ? parseInt(args[2]) : 0;
            Scoreboard board = server.getWorld(0).getScoreboard();
            ScoreObjective o = GameEvents.wins(board);
            List<String> names = new ArrayList<String>();
            if (!who.equals("all")) {
                names.add(who);
            } else if (action.equals("reset")) {
                for (Score score : board.getSortedScores(o)) names.add(score.getPlayerName());
            } else {
                for (EntityPlayerMP p : server.getPlayerList().getPlayers()) names.add(p.getName());
            }
            for (String name : names) {
                Score score = board.getOrCreateScore(name, o);
                score.setScorePoints(Math.max(0, add ? score.getScorePoints() + amount : amount));
            }
        }
        sender.sendMessage(new TextComponentString("Maniak: " + action + " " + who + " OK"));
    }
}
