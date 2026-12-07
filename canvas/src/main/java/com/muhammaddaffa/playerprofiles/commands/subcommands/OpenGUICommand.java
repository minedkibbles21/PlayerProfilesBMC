package com.muhammaddaffa.playerprofiles.commands.subcommands;

import com.muhammaddaffa.playerprofiles.ConfigValue;
import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.commands.abstraction.SubCommand;
import com.muhammaddaffa.playerprofiles.manager.customgui.CustomGUI;
import com.muhammaddaffa.playerprofiles.manager.customgui.CustomGUIManager;
import com.muhammaddaffa.playerprofiles.utils.PlayerDataLoader;
import com.muhammaddaffa.playerprofiles.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class OpenGUICommand extends SubCommand {

    @Override
    public @Nullable String getPermission() {
        return "playerprofiles.opengui";
    }

    @Override
    public List<String> parseTabCompletion(PlayerProfiles plugin, CommandSender sender, String[] args) {
        if (args.length == 2 || args.length == 3) {
            return null;
        }
        if (args.length == 4) {
            return plugin.getCustomGUIManager().getListName();
        }
        return new ArrayList<>();
    }

    @Override
    public void execute(PlayerProfiles plugin, CommandSender sender, String[] args) {
        if (args.length < 4) {
            sender.sendMessage(Utils.component("&cUsage: /bmcplayerprofile opengui (player) (target) (gui-name)"));
            return;
        }
        Player player = Bukkit.getPlayer(args[1]);
        if (player == null) {
            sender.sendMessage(Utils.component(ConfigValue.INVALID_PLAYER
                    .replace("{prefix}", ConfigValue.PREFIX)
                    .replace("{player}", args[1])));
            return;
        }
        CustomGUIManager customGUIManager = plugin.getCustomGUIManager();
        CustomGUI customGUI = customGUIManager.getByName(args[3]);
        if (customGUI == null) {
            sender.sendMessage(Utils.component(ConfigValue.INVALID_GUI_NAME
                    .replace("{prefix}", ConfigValue.PREFIX)
                    .replace("{gui}", args[3])));
            return;
        }

        String targetQuery = args[2];
        Player onlineTarget = Bukkit.getPlayer(targetQuery);
        if (onlineTarget != null && onlineTarget.isOnline())
        {
            plugin.getInventoryManager().openOnlineInventory(customGUI, player, onlineTarget, true);
            return;
        }

        PlayerDataLoader.loadTargetAsync(targetQuery, target ->
        {
            if (target == null)
            {
                Utils.sendOnOwnerThread(sender, ConfigValue.INVALID_PLAYER
                        .replace("{prefix}", ConfigValue.PREFIX)
                        .replace("{player}", targetQuery));
                return;
            }
            Utils.runOnEntityThread(player, () ->
                    plugin.getInventoryManager().openInventory(customGUI, player, target, true));
        });
    }
}
