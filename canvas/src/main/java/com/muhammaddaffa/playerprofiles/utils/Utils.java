package com.muhammaddaffa.playerprofiles.utils;

import com.muhammaddaffa.playerprofiles.ConfigValue;
import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.inventory.ProfileTarget;
import com.muhammaddaffa.playerprofiles.manager.DependencyManager;
import com.muhammaddaffa.playerprofiles.manager.combat.CombatManager;
import com.muhammaddaffa.playerprofiles.manager.profile.ProfileManager;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Registry;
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
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class Utils {

    private static final Pattern BRACKET_HEX_PATTERN = Pattern.compile("\\{(#[0-9a-fA-F]{6})}");
    private static final Pattern AMPERSAND_HEX_PATTERN = Pattern.compile("&#([0-9a-fA-F]{6})");
    private static final Pattern MINIMESSAGE_TAG_PATTERN = Pattern.compile("<[a-zA-Z0-9_#/:!-]+>");
    private static final Pattern LEGACY_CODE_PATTERN = Pattern.compile("[&§]([0-9a-fA-Fk-orK-OR])");

    private static final LegacyComponentSerializer LEGACY_AMPERSAND_SERIALIZER = LegacyComponentSerializer.legacyAmpersand()
            .toBuilder()
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private static final LegacyComponentSerializer LEGACY_SECTION_SERIALIZER = LegacyComponentSerializer.legacySection()
            .toBuilder()
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private static final Map<Character, String> LEGACY_TO_MINIMESSAGE = Map.ofEntries(
            Map.entry('0', "<black>"),
            Map.entry('1', "<dark_blue>"),
            Map.entry('2', "<dark_green>"),
            Map.entry('3', "<dark_aqua>"),
            Map.entry('4', "<dark_red>"),
            Map.entry('5', "<dark_purple>"),
            Map.entry('6', "<gold>"),
            Map.entry('7', "<gray>"),
            Map.entry('8', "<dark_gray>"),
            Map.entry('9', "<blue>"),
            Map.entry('a', "<green>"),
            Map.entry('b', "<aqua>"),
            Map.entry('c', "<red>"),
            Map.entry('d', "<light_purple>"),
            Map.entry('e', "<yellow>"),
            Map.entry('f', "<white>"),
            Map.entry('k', "<obfuscated>"),
            Map.entry('l', "<bold>"),
            Map.entry('m', "<strikethrough>"),
            Map.entry('n', "<underlined>"),
            Map.entry('o', "<italic>"),
            Map.entry('r', "<reset>")
    );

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

    public static boolean isLocationOwnedByCurrentRegion(Location targetLocation)
    {
        if (targetLocation == null || Bukkit.getServer() == null)
        {
            return true;
        }
        try
        {
            return Bukkit.isOwnedByCurrentRegion(targetLocation);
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

    public static void runOnEntityThread(Entity targetEntity, Runnable entityAction, @Nullable Runnable retiredAction)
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
        PlayerProfiles pluginInstance = PlayerProfiles.getInstance();
        if (pluginInstance == null || !pluginInstance.isEnabled())
        {
            return;
        }
        try
        {
            ScheduledTask scheduled = targetEntity.getScheduler().run(
                    pluginInstance,
                    task -> entityAction.run(),
                    retiredAction
            );
            if (scheduled == null && retiredAction != null)
            {
                retiredAction.run();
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

    @Nullable
    public static ScheduledTask runEntityTimer(Entity targetEntity, long initialDelayTicks, long periodTicks, Runnable entityAction)
    {
        if (targetEntity == null || entityAction == null || Bukkit.getServer() == null)
        {
            return null;
        }
        PlayerProfiles pluginInstance = PlayerProfiles.getInstance();
        if (pluginInstance == null || !pluginInstance.isEnabled())
        {
            return null;
        }
        long safeDelay = Math.max(1L, initialDelayTicks);
        long safePeriod = Math.max(1L, periodTicks);
        try
        {
            return targetEntity.getScheduler().runAtFixedRate(
                    pluginInstance,
                    task -> entityAction.run(),
                    null,
                    safeDelay,
                    safePeriod
            );
        }
        catch (Throwable ignored)
        {
            return null;
        }
    }

    public static void runOnRegionThread(Location targetLocation, Runnable regionAction)
    {
        if (targetLocation == null || regionAction == null)
        {
            return;
        }
        if (Bukkit.getServer() == null || isLocationOwnedByCurrentRegion(targetLocation))
        {
            regionAction.run();
            return;
        }
        PlayerProfiles pluginInstance = PlayerProfiles.getInstance();
        if (pluginInstance == null || !pluginInstance.isEnabled())
        {
            return;
        }
        Bukkit.getRegionScheduler().execute(pluginInstance, targetLocation, regionAction);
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
        boolean alreadyGlobal;
        try
        {
            alreadyGlobal = Bukkit.isGlobalTickThread();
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
        PlayerProfiles pluginInstance = PlayerProfiles.getInstance();
        if (pluginInstance != null && pluginInstance.isEnabled())
        {
            Bukkit.getGlobalRegionScheduler().run(pluginInstance, task -> globalAction.run());
        }
    }

    public static void runOnGlobalThreadLater(long delayTicks, Runnable globalAction)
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
        PlayerProfiles pluginInstance = PlayerProfiles.getInstance();
        if (pluginInstance != null && pluginInstance.isEnabled())
        {
            long safeDelay = Math.max(1L, delayTicks);
            Bukkit.getGlobalRegionScheduler().runDelayed(pluginInstance, task -> globalAction.run(), safeDelay);
        }
    }

    public static void runAsync(Runnable asyncAction)
    {
        if (asyncAction == null)
        {
            return;
        }
        if (Bukkit.getServer() == null)
        {
            asyncAction.run();
            return;
        }
        PlayerProfiles pluginInstance = PlayerProfiles.getInstance();
        if (pluginInstance != null && pluginInstance.isEnabled())
        {
            Bukkit.getAsyncScheduler().runNow(pluginInstance, task -> asyncAction.run());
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
                    targetPlayer.sendMessage(component(formattedText));
                }
            });
            return;
        }
        runOnGlobalThread(() -> recipient.sendMessage(component(formattedText)));
    }

    public static Component component(String message) {
        if (message == null || message.isEmpty()) {
            return Component.empty();
        }
        String normalized = BRACKET_HEX_PATTERN.matcher(message).replaceAll("<$1>");
        if (MINIMESSAGE_TAG_PATTERN.matcher(normalized).find()) {
            String mini = AMPERSAND_HEX_PATTERN.matcher(normalized).replaceAll("<#$1>");
            mini = LEGACY_CODE_PATTERN.matcher(mini).replaceAll(match -> {
                char code = Character.toLowerCase(match.group(1).charAt(0));
                return LEGACY_TO_MINIMESSAGE.getOrDefault(code, match.group());
            });
            return MiniMessage.miniMessage().deserialize(mini);
        }
        String legacyHex = normalized.replaceAll("<(#[0-9a-fA-F]{6})>", "&$1").replace('§', '&');
        return LEGACY_AMPERSAND_SERIALIZER.deserialize(legacyHex);
    }

    public static Component guiComponent(String message) {
        return component(message).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static String color(String message) {
        if (message == null) return null;
        if (message.isEmpty()) return "";
        return LEGACY_SECTION_SERIALIZER.serialize(component(message));
    }

    public static List<String> color(List<String> messages) {
        if (messages == null) return null;
        return messages.stream().map(Utils::color).collect(Collectors.toList());
    }

    public static String papi(OfflinePlayer target, String text) {
        if (text == null || !DependencyManager.PLACEHOLDER_API) {
            return text;
        }
        try {
            return me.clip.placeholderapi.PlaceholderAPI.setPlaceholders(target, text);
        } catch (Throwable ignored) {
            return text;
        }
    }

    public static String tryParsePAPI(@NotNull String message, Player player, ProfileTarget target) {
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
            papiApplied = papi(target.getPlayer(), papiApplied);
        }
        else if (DependencyManager.PLACEHOLDER_API)
        {
            papiApplied = papi(target.getOfflinePlayer(), papiApplied);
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

        String viewerDisplayName = LEGACY_SECTION_SERIALIZER.serialize(player.displayName());
        return papiApplied
                .replace("{player}", player.getName())
                .replace("{target}", target.getName())
                .replace("{player_displayname}", viewerDisplayName)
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

    public static List<String> tryParsePAPI(@NotNull List<String> messages, Player player, ProfileTarget target) {
        return messages.stream().map(message -> tryParsePAPI(message, player, target)).collect(Collectors.toList());
    }

    @Nullable
    public static Sound resolveSound(@Nullable String rawName) {
        if (rawName == null || rawName.isBlank()) {
            return null;
        }
        String normalizedKey = rawName.trim().toLowerCase(Locale.ROOT).replace('_', '.');
        NamespacedKey key = NamespacedKey.fromString(normalizedKey);
        if (key != null) {
            Sound fromRegistry = Registry.SOUNDS.get(key);
            if (fromRegistry != null) {
                return fromRegistry;
            }
        }
        // Also try exact namespaced form (e.g. minecraft:block_lava_pop or block.lava.pop)
        NamespacedKey rawKey = NamespacedKey.fromString(rawName.trim().toLowerCase(Locale.ROOT));
        if (rawKey != null) {
            return Registry.SOUNDS.get(rawKey);
        }
        return null;
    }

    public static void playSound(Player player, String soundPath) {
        if (player == null || !player.isOnline()) return;
        FileConfiguration config = PlayerProfiles.CONFIG_DEFAULT.getConfig();
        String path = "sounds." + soundPath;
        if (!config.getBoolean(path + ".enabled")) return;

        Sound sound = resolveSound(config.getString(path + ".sound"));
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
                for (String aliasEntry : command.getAliases()) {
                    serverCommandMap.register(plugin.getName().toLowerCase(Locale.ROOT), command);
                    serverCommandMap.register(aliasEntry.toLowerCase(Locale.ROOT), plugin.getName().toLowerCase(Locale.ROOT), command);
                }
            }
        } catch (Exception ignored) { }
    }

    public static void executeLockCommand(PlayerProfiles plugin, CommandSender sender, String[] args, boolean lockState) {
        String actionPermission = lockState ? "playerprofiles.lockprofile.others" : "playerprofiles.unlockprofile.others";
        if (!sender.hasPermission("playerprofiles.admin") && !sender.hasPermission(actionPermission)) {
            sender.sendMessage(component(ConfigValue.NO_PERMISSION
                    .replace("{prefix}", ConfigValue.PREFIX)
                    .replace("{permission}", actionPermission)));
            return;
        }
        if (args.length == 0) {
            sender.sendMessage(component(lockState ? "&cUsage: /lockprofile <player>" : "&cUsage: /unlockprofile <player>"));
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
            sender.sendMessage(component(successTemplate
                    .replace("{prefix}", ConfigValue.PREFIX)
                    .replace("{player}", targetPlayer.getName())));
            com.muhammaddaffa.playerprofiles.webhook.DiscordWebhookService.dispatchLockAudit(
                    plugin, sender.getName(), targetPlayer.getName(), lockState);
            return;
        }

        OfflinePlayer offlineTarget = PlayerDataLoader.resolveOfflinePlayer(targetName);
        if (offlineTarget != null) {
            plugin.getProfileManager().getOrCreate(offlineTarget.getUniqueId()).setLocked(lockState);
            String resolvedName = offlineTarget.getName() != null ? offlineTarget.getName() : targetName;
            sender.sendMessage(component(successTemplate
                    .replace("{prefix}", ConfigValue.PREFIX)
                    .replace("{player}", resolvedName)));
            com.muhammaddaffa.playerprofiles.webhook.DiscordWebhookService.dispatchLockAudit(
                    plugin, sender.getName(), resolvedName, lockState);
            return;
        }

        sender.sendMessage(component(ConfigValue.INVALID_PLAYER
                .replace("{prefix}", ConfigValue.PREFIX)
                .replace("{player}", targetName)));
    }
}
