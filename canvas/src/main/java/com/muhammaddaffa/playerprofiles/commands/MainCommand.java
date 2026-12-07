package com.muhammaddaffa.playerprofiles.commands;

import com.muhammaddaffa.playerprofiles.ConfigValue;
import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.commands.abstraction.SubCommand;
import com.muhammaddaffa.playerprofiles.commands.subcommands.ListGUICommand;
import com.muhammaddaffa.playerprofiles.commands.subcommands.OpenGUICommand;
import com.muhammaddaffa.playerprofiles.commands.subcommands.OpenProfileCommand;
import com.muhammaddaffa.playerprofiles.commands.subcommands.ReloadCommand;
import com.muhammaddaffa.playerprofiles.commands.subcommands.ReportWebhookCommand;
import com.muhammaddaffa.playerprofiles.commands.subcommands.SetCombatTimerCommand;
import com.muhammaddaffa.playerprofiles.utils.Utils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MainCommand implements CommandExecutor, TabCompleter {

    private static final String COMMAND_NAME = "bmcplayerprofile";

    private final Map<String, SubCommand> subCommandMap = new HashMap<>();
    private final PlayerProfiles plugin;

    public MainCommand(PlayerProfiles plugin) {
        this.plugin = plugin;

        this.subCommandMap.put("reload", new ReloadCommand());
        this.subCommandMap.put("opengui", new OpenGUICommand());
        this.subCommandMap.put("listgui", new ListGUICommand());
        this.subCommandMap.put("openprofile", new OpenProfileCommand());
        SetCombatTimerCommand combatTimerCmd = new SetCombatTimerCommand();
        this.subCommandMap.put("setcombattimer", combatTimerCmd);
        this.subCommandMap.put("combattimer", combatTimerCmd);
        this.subCommandMap.put("reportwebhook", new ReportWebhookCommand());
    }

    public void registerThisCommand() {
        Utils.registerPluginCommand(plugin, COMMAND_NAME, this, this,
                "commandAliases.bmcplayerprofile", "commandAliases.playerProfiles");
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            this.sendHelpMessages(sender);
            return true;
        }

        SubCommand subCommand = this.subCommandMap.get(args[0].toLowerCase());
        if (subCommand == null) {
            this.sendHelpMessages(sender);
            return true;
        }

        if (!subCommand.isPermitted(sender)) {
            sender.sendMessage(Utils.component(ConfigValue.NO_PERMISSION
                    .replace("{prefix}", ConfigValue.PREFIX)
                    .replace("{permission}", String.valueOf(subCommand.getPermission()))));
            return true;
        }

        subCommand.execute(plugin, sender, args);
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, String[] args) {
        if (args.length == 1) {
            List<String> completionOptions = new ArrayList<>();
            for (Map.Entry<String, SubCommand> entry : this.subCommandMap.entrySet()) {
                if (entry.getValue().isPermitted(sender)) {
                    completionOptions.add(entry.getKey());
                }
            }
            if (!completionOptions.contains("help")) {
                completionOptions.add("help");
            }
            return completionOptions;
        }

        if (args.length >= 2) {
            SubCommand subCommand = this.subCommandMap.get(args[0].toLowerCase());
            if (subCommand == null) return null;

            if (subCommand.isPermitted(sender)) {
                return subCommand.parseTabCompletion(plugin, sender, args);
            }
            return new ArrayList<>();
        }
        return new ArrayList<>();
    }

    private void sendHelpMessages(CommandSender sender) {
        ConfigValue.HELP_MESSAGES.forEach(message ->
                sender.sendMessage(Utils.component(message)));
    }
}
