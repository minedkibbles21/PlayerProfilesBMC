package com.muhammaddaffa.playerprofiles.commands;

import com.muhammaddaffa.playerprofiles.ConfigValue;
import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.inventory.InventoryManager;
import com.muhammaddaffa.playerprofiles.utils.CanvasLogger;
import com.muhammaddaffa.playerprofiles.utils.PlayerDataLoader;
import com.muhammaddaffa.playerprofiles.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class ProfileCommand implements CommandExecutor, TabCompleter {

    private static final String COMMAND_NAME = "vprofile";
    private final PlayerProfiles plugin;

    public ProfileCommand(PlayerProfiles plugin) {
        this.plugin = plugin;
    }

    public void registerThisCommand() {
        Utils.registerPluginCommand(plugin, COMMAND_NAME, this, this,
                "commandAliases.vprofile", "commandAliases.profile");
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        if (!(sender instanceof Player player)) {
            CanvasLogger.info("&cOnly players can execute /vprofile command");
            return true;
        }

        InventoryManager inventoryManager = plugin.getInventoryManager();
        if (args.length == 0) {
            if (!InventoryManager.hasOwnViewPermission(player)) {
                player.sendMessage(Utils.component(ConfigValue.NO_PERMISSION
                        .replace("{prefix}", ConfigValue.PREFIX)
                        .replace("{permission}", "playerprofiles.vp")));
                return true;
            }
            inventoryManager.openInventory(null, player, player);
            return true;
        }

        String targetQuery = args[0];
        if (targetQuery.equalsIgnoreCase("reload")) {
            player.sendMessage(Utils.component("&c/vprofile reload has been removed. Use &e/bmcplayerprofilereload &cto reload configuration files."));
            return true;
        }

        if (!InventoryManager.hasOthersViewPermission(player)) {
            player.sendMessage(Utils.component(ConfigValue.NO_PERMISSION
                    .replace("{prefix}", ConfigValue.PREFIX)
                    .replace("{permission}", "playerprofiles.vp.others")));
            return true;
        }

        Player onlineTarget = Bukkit.getPlayer(targetQuery);
        if (onlineTarget != null && onlineTarget.isOnline())
        {
            inventoryManager.openOnlineInventory(null, player, onlineTarget, false);
            return true;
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
            Utils.runOnEntityThread(player, () -> inventoryManager.openInventory(null, player, target));
        });
        return true;
    }

    @Nullable
    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1 && InventoryManager.hasOthersViewPermission(sender)) {
            return null;
        }
        return new ArrayList<>();
    }
}
