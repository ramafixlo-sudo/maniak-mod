package com.maniak.mod;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.List;

/** /maniakreset all|progress|players|shop|loot - nothing here ever touches the wins. */
public class CommandReset extends CommandBase {
    private static final String[] WHAT = {"all", "progress", "players", "shop", "loot"};

    @Override
    public String getName() {
        return "maniakreset";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/maniakreset all|progress|players|shop|loot";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length != 1 || !Arrays.asList(WHAT).contains(args[0])) {
            throw new WrongUsageException(getUsage(sender));
        }
        GameEvents.resetPart(server, args[0]);
        sender.sendMessage(new TextComponentTranslation("maniak.msg.reset." + args[0]));
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args,
                                          @Nullable BlockPos pos) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, WHAT) : super.getTabCompletions(server, sender, args, pos);
    }
}
