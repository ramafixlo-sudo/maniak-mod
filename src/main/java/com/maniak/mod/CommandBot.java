package com.maniak.mod;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;

/** /maniakbot add|remove */
public class CommandBot extends CommandBase {
    @Override
    public String getName() {
        return "maniakbot";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/maniakbot add|remove";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length == 1 && args[0].equals("add")) {
            GameEvents.addBot(getCommandSenderAsPlayer(sender));
        } else if (args.length == 1 && args[0].equals("remove")) {
            GameEvents.removeBots(server);
        } else {
            throw new WrongUsageException(getUsage(sender));
        }
    }
}
