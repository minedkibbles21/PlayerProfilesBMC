package com.muhammaddaffa.playerprofiles.commands;

import com.muhammaddaffa.playerprofiles.ConfigValue;
import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.utils.Utils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;

public class BMCPlayerProfileReloadCommand implements CommandExecutor, TabCompleter {

    private static final String COMMAND_NAME = "bmcplayerprofilereload";
    private final PlayerProfiles plugin;

    public BMCPlayerProfileReloadCommand(PlayerProfiles plugin) {
        this.plugin = plugin;
    }

    public void registerThisCommand() {
        Utils.registerPluginCommand(plugin, COMMAND_NAME, this, this,
                "commandAliases.bmcplayerprofilereload");
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("playerprofiles.admin") && !sender.hasPermission("playerprofiles.reload")) {
            sender.sendMessage(Utils.component(ConfigValue.NO_PERMISSION
                    .replace("{prefix}", ConfigValue.PREFIX)
                    .replace("{permission}", "playerprofiles.reload")));
            return true;
        }

        plugin.reloadAllThing();
        sender.sendMessage(Utils.component(ConfigValue.RELOAD
                .replace("{prefix}", ConfigValue.PREFIX)));
        return true;
    }

    @Nullable
    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        return Collections.emptyList();
    }
}
