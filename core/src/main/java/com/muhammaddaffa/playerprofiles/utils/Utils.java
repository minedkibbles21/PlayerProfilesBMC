package com.muhammaddaffa.playerprofiles.utils;

import com.muhammaddaffa.mdlib.MDLib;
import com.muhammaddaffa.mdlib.utils.Common;
import com.muhammaddaffa.mdlib.utils.Executor;
import com.muhammaddaffa.mdlib.utils.Logger;
import com.muhammaddaffa.mdlib.xseries.XSound;
import com.muhammaddaffa.playerprofiles.ConfigValue;
import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.inventory.ProfileTarget;
import com.muhammaddaffa.playerprofiles.manager.DependencyManager;
import com.muhammaddaffa.playerprofiles.manager.combat.CombatManager;
import com.muhammaddaffa.playerprofiles.manager.profile.ProfileManager;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class Utils {

    private static final java.util.regex.Pattern BRACKET_HEX_PATTERN =
            java.util.regex.Pattern.compile("\\{([#][0-9a-fA-F]{6})\\}");

    public static boolean isOwnedByCurrentRegion(Entity targetEntity)
    {
        if (targetEntity == null || Bukkit.getServer() == null)
        {
            return true;
        }
        try
        {
            return Bukkit.isOwnedByCurrentRegion(targetEntity);
        }
        catch (NoSuchMethodError | UnsupportedOperationException ignored)
        {
            return true;
        }
    }

    public static void runOnEntityThread(Entity targetEntity, Runnable entityAction)
    {
        runOnEntityThread(targetEntity, entityAction, null);
    }

    public static void runOnEntityThread(Entity targetEntity, Runnable entityAction, Runnable retiredAction)
    {
        if (targetEntity == null || entityAction == null)
        {
            return;
        }
        if (Bukkit.getServer() == null || isOwnedByCurrentRegion(targetEntity))
        {
            entityAction.run();
            return;
        }
        try
        {
            PlayerProfiles pluginInstance = PlayerProfiles.getInstance();
            if (pluginInstance != null && pluginInstance.isEnabled())
            {
                if (retiredAction != null)
                {
                    targetEntity.getScheduler().run(pluginInstance, scheduledTask -> entityAction.run(), retiredAction);
                }
                else
                {
                    Executor.entity(targetEntity, entityAction);
                }
            }
        }
        catch (Throwable ignored)
        {
            if (retiredAction != null)
            {
                retiredAction.run();
            }
        }
    }

    public static void runOnGlobalThread(Runnable globalAction)
    {
        if (globalAction == null)
        {
            return;
        }
        if (Bukkit.getServer() == null)
        {
            globalAction.run();
            return;
        }
        boolean alreadyGlobal = false;
        try
        {
            alreadyGlobal = MDLib.isFolia() ? Bukkit.isGlobalTickThread() : Bukkit.isPrimaryThread();
        }
        catch (NoSuchMethodError | UnsupportedOperationException ignored)
        {
            alreadyGlobal = Bukkit.isPrimaryThread();
        }
        if (alreadyGlobal)
        {
            globalAction.run();
            return;
        }
        try
        {
            PlayerProfiles pluginInstance = PlayerProfiles.getInstance();
            if (pluginInstance != null && pluginInstance.isEnabled())
            {
                Executor.sync(globalAction);
            }
        }
        catch (Throwable ignored)
        {
        }
    }

    public static void sendOnOwnerThread(CommandSender recipient, String formattedText)
    {
        if (recipient == null || formattedText == null)
        {
            return;
        }
        if (recipient instanceof Player targetPlayer)
        {
            runOnEntityThread(targetPlayer, () ->
            {
                if (targetPlayer.isOnline())
                {
                    targetPlayer.sendMessage(color(formattedText));
                }
            });
            return;
        }
        runOnGlobalThread(() -> recipient.sendMessage(color(formattedText)));
    }

    public static String color(String message) {
        if (message == null) return null;
        if (message.isEmpty()) return "";
        if (message.indexOf("{") != -1 && message.indexOf("#") != -1) {
            message = BRACKET_HEX_PATTERN.matcher(message).replaceAll("<$1>");
        }
        return Common.color(message);
    }

    public static List<String> color(List<String> messages) {
        if (messages == null) return null;
        return messages.stream().map(Utils::color).collect(Collectors.toList());
    }

    public static String tryParsePAPI(@NotNull String message, Player player, ProfileTarget target){
        ProfileManager profileManager = PlayerProfiles.getInstance().getProfileManager();
        boolean pLocked = profileManager.isProfileLocked(player);
        boolean tLocked = target.isProfileLocked();
        String playerStatus = pLocked ? "&cLocked" : "&aUnlocked";
        String targetStatus = target.isOnline() ? (tLocked ? "&cLocked" : "&aUnlocked") : (tLocked ? "&cLocked" : "&7Offline");
        String playerStatusPlain = pLocked ? "Locked" : "Unlocked";
        String targetStatusPlain = target.isOnline() ? (tLocked ? "Locked" : "Unlocked") : (tLocked ? "Locked" : "Offline");
        String playerSymbol = pLocked ? "🔒" : "🔓";
        String targetSymbol = tLocked ? "🔒" : (target.isOnline() ? "🔓" : "⚪");

        String papiApplied = message;
        Map<String, String> snapshotPlaceholders = target.getCapturedPlaceholders();
        if (snapshotPlaceholders != null && !snapshotPlaceholders.isEmpty())
        {
            for (Map.Entry<String, String> entry : snapshotPlaceholders.entrySet())
            {
                papiApplied = papiApplied.replace(entry.getKey(), entry.getValue());
            }
        }
        if (target.isOnline() && target.getPlayer() != null && isOwnedByCurrentRegion(target.getPlayer()))
        {
            papiApplied = Common.papi(target.getPlayer(), papiApplied);
        }
        else if (DependencyManager.PLACEHOLDER_API)
        {
            try
            {
                papiApplied = me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(target.getOfflinePlayer(), papiApplied);
            }
            catch (Throwable ignored)
            {
            }
        }

        Player onlineTarget = target.getPlayer();
        boolean sameRegionOnline = target.isOnline() && onlineTarget != null && !target.isCrossRegionSnapshot() && isOwnedByCurrentRegion(onlineTarget);
        boolean playerInCombat = CombatManager.isInCombat(player);
        boolean targetInCombat = sameRegionOnline
                ? CombatManager.isInCombat(onlineTarget)
                : target.isInCombat();
        long playerCombatTime = CombatManager.getRemainingSeconds(player);
        long targetCombatTime = sameRegionOnline
                ? CombatManager.getRemainingSeconds(onlineTarget)
                : target.getCombatRemainingSeconds();
        String targetHealth = sameRegionOnline
                ? String.valueOf(onlineTarget.getHealth())
                : (target.isOnline() ? String.valueOf(target.getHealth()) : "0");
        String targetExp = sameRegionOnline
                ? String.valueOf(onlineTarget.getExp())
                : (target.isOnline() ? String.valueOf(target.getExp()) : "0");
        String targetLevel = sameRegionOnline
                ? String.valueOf(onlineTarget.getLevel())
                : (target.isOnline() ? String.valueOf(target.getLevel()) : "0");
        String targetPing = sameRegionOnline
                ? String.valueOf(onlineTarget.getPing())
                : (target.isOnline() ? String.valueOf(target.getPing()) : "0");
        String targetGameMode = sameRegionOnline
                ? onlineTarget.getGameMode().name()
                : (target.isOnline() ? target.getGameModeName() : "OFFLINE");
        String targetWorld = sameRegionOnline
                ? onlineTarget.getWorld().getName()
                : (target.isOnline() ? target.getWorldName() : "None");

        return papiApplied
                .replace("{player}", player.getName())
                .replace("{target}", target.getName())
                .replace("{player_displayname}", player.getDisplayName())
                .replace("{target_displayname}", target.getDisplayName())
                .replace("{player_status}", playerStatus)
                .replace("{target_status}", targetStatus)
                .replace("{player_status_plain}", playerStatusPlain)
                .replace("{target_status_plain}", targetStatusPlain)
                .replace("{player_status_symbol}", playerSymbol)
                .replace("{target_status_symbol}", targetSymbol)
                .replace("{player_in_combat}", String.valueOf(playerInCombat))
                .replace("{target_in_combat}", String.valueOf(targetInCombat))
                .replace("{player_combat_time}", String.valueOf(playerCombatTime))
                .replace("{target_combat_time}", String.valueOf(targetCombatTime))
                .replace("{target_is_bedrock}", String.valueOf(target.isBedrock()))
                .replace("{player_health}", String.valueOf(player.getHealth()))
                .replace("{target_health}", targetHealth)
                .replace("{player_exp}", String.valueOf(player.getExp()))
                .replace("{target_exp}", targetExp)
                .replace("{player_level}", String.valueOf(player.getLevel()))
                .replace("{target_level}", targetLevel)
                .replace("{player_ping}", String.valueOf(player.getPing()))
                .replace("{target_ping}", targetPing)
                .replace("{player_gamemode}", player.getGameMode().name())
                .replace("{target_gamemode}", targetGameMode)
                .replace("{player_uuid}", player.getUniqueId().toString())
                .replace("{target_uuid}", target.getUniqueId().toString())
                .replace("{player_world}", player.getWorld().getName())
                .replace("{target_world}", targetWorld);
    }

    public static List<String> tryParsePAPI(@NotNull List<String> messages, Player player, ProfileTarget target){
        return messages.stream().map(message -> tryParsePAPI(message, player, target)).collect(Collectors.toList());
    }

    public static void playSound(Player player, String soundPath) {
        if (player == null || !player.isOnline()) return;
        FileConfiguration config = PlayerProfiles.CONFIG_DEFAULT.getConfig();
        String path = "sounds." + soundPath;
        if (!config.getBoolean(path + ".enabled")) return;

        Optional<XSound> optionalSound = XSound.matchXSound(config.getString(path + ".sound"));
        if (optionalSound.isEmpty()) return;

        Sound sound = optionalSound.get().parseSound();
        if (sound == null) return;

        float volume = (float) config.getDouble(path + ".volume", 1.0);
        float pitch = (float) config.getDouble(path + ".pitch", 1.0);
        runOnEntityThread(player, () ->
        {
            if (player.isOnline())
            {
                player.playSound(player.getLocation(), sound, volume, pitch);
            }
        });
    }

    public static void registerPluginCommand(PlayerProfiles plugin, String commandName, CommandExecutor executor,
                                             TabCompleter tabCompleter, String... aliasConfigKeys) {
        PluginCommand command = plugin.getCommand(commandName);
        if (command == null) return;
        command.setExecutor(executor);
        command.setTabCompleter(tabCompleter);

        FileConfiguration configuration = PlayerProfiles.CONFIG_DEFAULT.getConfig();
        for (String configKey : aliasConfigKeys) {
            List<String> aliasEntries = configuration.getStringList(configKey);
            if (!aliasEntries.isEmpty()) {
                for (String aliasName : aliasEntries) {
                    if (!command.getAliases().contains(aliasName)) {
                        command.getAliases().add(aliasName);
                    }
                }
                break;
            }
        }

        try {
            CommandMap serverCommandMap = null;
            try {
                serverCommandMap = Bukkit.getCommandMap();
            } catch (Throwable ignored) {}
            if (serverCommandMap == null) {
                Field commandMapField = Bukkit.getServer().getClass().getDeclaredField("commandMap");
                commandMapField.setAccessible(true);
                serverCommandMap = (CommandMap) commandMapField.get(Bukkit.getServer());
            }
            if (serverCommandMap != null) {
                serverCommandMap.register(commandName, command);
            }
        } catch (Exception ex) {
            Logger.info("&cFailed to register /" + commandName + " command");
        }
    }

    public static void executeLockCommand(PlayerProfiles plugin, CommandSender sender, String[] args, boolean lockState) {
        String actionPermission = lockState ? "playerprofiles.lockprofile.others" : "playerprofiles.unlockprofile.others";
        if (!sender.hasPermission("playerprofiles.admin") && !sender.hasPermission(actionPermission)) {
            sender.sendMessage(color(ConfigValue.NO_PERMISSION
                    .replace("{prefix}", ConfigValue.PREFIX)
                    .replace("{permission}", "playerprofiles.admin")));
            return;
        }
        if (args.length == 0) {
            sender.sendMessage(color(lockState ? "&cUsage: /lockprofile <player>" : "&cUsage: /unlockprofile <player>"));
            return;
        }

        String targetName = args[0];
        String successTemplate = lockState ? ConfigValue.LOCK_PROFILE_OTHERS : ConfigValue.UNLOCK_PROFILE_OTHERS;
        Player targetPlayer = Bukkit.getPlayer(targetName);
        if (targetPlayer != null && targetPlayer.isOnline()) {
            if (lockState) {
                plugin.getProfileManager().lockProfile(targetPlayer);
            } else {
                plugin.getProfileManager().unlockProfile(targetPlayer);
            }
            sender.sendMessage(color(successTemplate
                    .replace("{prefix}", ConfigValue.PREFIX)
                    .replace("{player}", targetPlayer.getName())));
            return;
        }

        OfflinePlayer offlineTarget = PlayerDataLoader.resolveOfflinePlayer(targetName);
        if (offlineTarget != null) {
            plugin.getProfileManager().getOrCreate(offlineTarget.getUniqueId()).setLocked(lockState);
            String resolvedName = offlineTarget.getName() != null ? offlineTarget.getName() : targetName;
            sender.sendMessage(color(successTemplate
                    .replace("{prefix}", ConfigValue.PREFIX)
                    .replace("{player}", resolvedName)));
            return;
        }

        sender.sendMessage(color(ConfigValue.INVALID_PLAYER
                .replace("{prefix}", ConfigValue.PREFIX)
                .replace("{player}", targetName)));
    }

}
