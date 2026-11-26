package com.muhammaddaffa.playerprofiles.commands;

import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.utils.Utils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class UnlockCommand implements CommandExecutor, TabCompleter {

    private static final String COMMAND_NAME = "unlockprofile";
    private final PlayerProfiles plugin;

    public UnlockCommand(PlayerProfiles plugin) {
        this.plugin = plugin;
    }

    public void registerThisCommand() {
        Utils.registerPluginCommand(plugin, COMMAND_NAME, this, this, "commandAliases.unlockProfile");
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        Utils.executeLockCommand(plugin, sender, args, false);
        return true;
    }

    @Nullable
    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1 && (sender.hasPermission("playerprofiles.admin") || sender.hasPermission("playerprofiles.unlockprofile.others"))) {
            return null;
        }
        return new ArrayList<>();
    }
}
