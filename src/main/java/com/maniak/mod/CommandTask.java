package com.maniak.mod;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.server.MinecraftServer;

/** /maniaktask start|stop */
public class CommandTask extends CommandBase {
    @Override
    public String getName() {
        return "maniaktask";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/maniaktask start|stop";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        if (args.length != 1 || !(args[0].equals("start") || args[0].equals("stop"))) {
            throw new WrongUsageException(getUsage(sender));
        }
        ManiakData data = ManiakData.global();
        data.tasks = args[0].equals("start");
        data.markDirty();
    }
}
