package com.muhammaddaffa.playerprofiles.commands;

import com.muhammaddaffa.playerprofiles.ConfigValue;
import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.manager.profile.Profile;
import com.muhammaddaffa.playerprofiles.utils.PlayerDataLoader;
import com.muhammaddaffa.playerprofiles.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class ToggleCommand implements CommandExecutor, TabCompleter {

    private static final String COMMAND_NAME = "toggleprofile";
    private final PlayerProfiles plugin;

    public ToggleCommand(PlayerProfiles plugin) {
        this.plugin = plugin;
    }

    public void registerThisCommand() {
        Utils.registerPluginCommand(plugin, COMMAND_NAME, this, this,
                "commandAliases.toggleprofile", "commandAliases.toggleProfile");
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        if (!sender.hasPermission("playerprofiles.admin") && !sender.hasPermission("playerprofiles.toggleprofile.others")) {
            sender.sendMessage(Utils.component(ConfigValue.NO_PERMISSION
                    .replace("{prefix}", ConfigValue.PREFIX)
                    .replace("{permission}", "playerprofiles.toggleprofile.others")));
            return true;
        }
        if (args.length == 0) {
            sender.sendMessage(Utils.component("&cUsage: /toggleprofile <player>"));
            return true;
        }

        String targetName = args[0];
        Player targetPlayer = Bukkit.getPlayer(targetName);
        if (targetPlayer != null && targetPlayer.isOnline()) {
            if (plugin.getProfileManager().getOrCreate(targetPlayer).isLocked()) {
                plugin.getProfileManager().unlockProfile(targetPlayer);
                sender.sendMessage(Utils.component(ConfigValue.UNLOCK_PROFILE_OTHERS
                        .replace("{prefix}", ConfigValue.PREFIX)
                        .replace("{player}", targetPlayer.getName())));
                com.muhammaddaffa.playerprofiles.webhook.DiscordWebhookService.dispatchLockAudit(
                        plugin, sender.getName(), targetPlayer.getName(), false);
            } else {
                plugin.getProfileManager().lockProfile(targetPlayer);
                sender.sendMessage(Utils.component(ConfigValue.LOCK_PROFILE_OTHERS
                        .replace("{prefix}", ConfigValue.PREFIX)
                        .replace("{player}", targetPlayer.getName())));
                com.muhammaddaffa.playerprofiles.webhook.DiscordWebhookService.dispatchLockAudit(
                        plugin, sender.getName(), targetPlayer.getName(), true);
            }
            return true;
        }

        OfflinePlayer offlineTarget = PlayerDataLoader.resolveOfflinePlayer(targetName);
        if (offlineTarget != null) {
            Profile profile = plugin.getProfileManager().getOrCreate(offlineTarget.getUniqueId());
            boolean wasLocked = profile.isLocked();
            profile.setLocked(!wasLocked);
            String resolvedName = offlineTarget.getName() != null ? offlineTarget.getName() : targetName;
            String statusNotice = wasLocked ? ConfigValue.UNLOCK_PROFILE_OTHERS : ConfigValue.LOCK_PROFILE_OTHERS;
            sender.sendMessage(Utils.component(statusNotice
                    .replace("{prefix}", ConfigValue.PREFIX)
                    .replace("{player}", resolvedName)));
            com.muhammaddaffa.playerprofiles.webhook.DiscordWebhookService.dispatchLockAudit(
                    plugin, sender.getName(), resolvedName, !wasLocked);
            return true;
        }

        sender.sendMessage(Utils.component(ConfigValue.INVALID_PLAYER
                .replace("{prefix}", ConfigValue.PREFIX)
                .replace("{player}", targetName)));
        return true;
    }

    @Nullable
    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command cmd, @NotNull String label, @NotNull String[] args) {
        if (args.length == 1 && (sender.hasPermission("playerprofiles.admin") || sender.hasPermission("playerprofiles.toggleprofile.others"))) {
            return null;
        }
        return new ArrayList<>();
    }
}
