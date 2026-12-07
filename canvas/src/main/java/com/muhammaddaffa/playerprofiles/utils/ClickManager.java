package com.muhammaddaffa.playerprofiles.utils;

import com.muhammaddaffa.playerprofiles.ConfigValue;
import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.bedrock.BedrockFormRenderer;
import com.muhammaddaffa.playerprofiles.bedrock.BedrockMenu;
import com.muhammaddaffa.playerprofiles.hooks.floodgate.FloodgateHook;
import com.muhammaddaffa.playerprofiles.inventory.ProfileTarget;
import com.muhammaddaffa.playerprofiles.inventory.items.GUIItem;
import com.muhammaddaffa.playerprofiles.manager.DependencyManager;
import com.muhammaddaffa.playerprofiles.manager.customgui.CustomGUI;
import com.muhammaddaffa.playerprofiles.manager.customgui.CustomGUIManager;
import com.muhammaddaffa.playerprofiles.webhook.DiscordWebhookService;
import com.muhammaddaffa.playerprofiles.webhook.WebhookConfig;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

public class ClickManager {

    private static final Pattern TAG_SPLIT_PATTERN = Pattern.compile("(?<=\\[CONSOLE\\] |\\[PLAYER\\] |\\[SOUND\\] |\\[MESSAGE\\] |\\[MESSAGEPLAYER\\] |\\[MESSAGETARGET\\] |\\[OPENGUIMENU\\] |\\[BEDROCKMENU\\] |\\[BEDROCKFORM\\] |\\[ZMENU\\] |\\[ZM\\] |\\[WEBHOOK\\] |\\[CLOSE\\])");
    private static final Pattern COLOR_STRIP_PATTERN = Pattern.compile("(?i)&[0-9a-fk-or]|§[0-9a-fk-or]|<#[0-9a-fA-F]{6}>|\\{#[0-9a-fA-F]{6}\\}");

    public static void handleInventoryClick(GUIItem targetItem, Player player, ProfileTarget target, InventoryClickEvent event, boolean forced) {
        event.setCancelled(true);
        if (event.getClick() == ClickType.LEFT) {
            handleInventoryLeftClick(targetItem, player, target, forced);
        } else if (event.getClick() == ClickType.RIGHT) {
            handleInventoryRightClick(targetItem, player, target, forced);
        }
    }

    private static void handleInventoryLeftClick(GUIItem targetItem, Player player, ProfileTarget target, boolean forced) {
        targetItem.leftCommands().forEach(command -> handleTask(command, player, target, forced));
    }

    private static void handleInventoryRightClick(GUIItem targetItem, Player player, ProfileTarget target, boolean forced) {
        targetItem.rightCommands().forEach(command -> handleTask(command, player, target, forced));
    }

    public static void executeActions(List<String> actions, Player player, ProfileTarget target, boolean forced,
                                      @Nullable Map<String, String> extraTokens) {
        if (actions == null || actions.isEmpty()) {
            return;
        }
        for (String command : actions) {
            handleTask(command, player, target, forced, extraTokens);
        }
    }

    private static void handleTask(String command, Player player, ProfileTarget target, boolean forced) {
        handleTask(command, player, target, forced, null);
    }

    private static void handleTask(String command, Player player, ProfileTarget target, boolean forced,
                                   @Nullable Map<String, String> extraTokens) {
        if (command == null || command.isBlank()) {
            return;
        }
        boolean isBedrockViewer = FloodgateHook.isBedrockPlayer(player.getUniqueId());
        String routedCommand = resolvePlatformCommand(command, isBedrockViewer);
        if (routedCommand == null) {
            return;
        }

        String[] segments = TAG_SPLIT_PATTERN.split(routedCommand);
        String actionTag = segments[0];
        List<String> argumentTokens = new ArrayList<>(Arrays.asList(segments).subList(1, segments.length));
        String rawTask = segments.length > 1 ? String.join(" ", argumentTokens) : "";
        if (extraTokens != null && !extraTokens.isEmpty()) {
            for (Map.Entry<String, String> entry : extraTokens.entrySet()) {
                rawTask = rawTask.replace("{" + entry.getKey() + "}", entry.getValue());
            }
        }
        String parsedTask = Utils.tryParsePAPI(rawTask, player, target)
                .replace("{player}", player.getName())
                .replace("{target}", target.getName());
        if (extraTokens != null && !extraTokens.isEmpty()) {
            for (Map.Entry<String, String> entry : extraTokens.entrySet()) {
                parsedTask = parsedTask.replace("{" + entry.getKey() + "}", entry.getValue());
            }
        }

        if (actionTag.equalsIgnoreCase("[CONSOLE] "))
        {
            String plainCommand = stripColors(parsedTask).trim();
            String normalizedCommand = ensureZMenuPlayerScope(plainCommand, player.getName());
            String finalConsoleCommand = normalizedCommand.startsWith("/") ? normalizedCommand.substring(1) : normalizedCommand;
            if (isZMenuCommand(finalConsoleCommand) && !DependencyManager.ZMENU)
            {
                handleMissingZMenuFallback(player, target, forced, extractZMenuTargetName(finalConsoleCommand));
                return;
            }
            Utils.runOnGlobalThread(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), finalConsoleCommand));
            return;
        }

        if (actionTag.equalsIgnoreCase("[PLAYER] "))
        {
            String plainCommand = stripColors(parsedTask).trim();
            String finalPlayerCommand = plainCommand.startsWith("/") ? plainCommand.substring(1) : plainCommand;
            Utils.runOnEntityThread(player, () ->
            {
                if (player.isOnline())
                {
                    player.performCommand(finalPlayerCommand);
                }
            });
            return;
        }

        if (actionTag.equalsIgnoreCase("[SOUND] "))
        {
            Sound sound = Utils.resolveSound(stripColors(parsedTask).trim());
            if (sound != null)
            {
                Utils.runOnEntityThread(player, () ->
                {
                    if (player.isOnline())
                    {
                        player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
                    }
                });
            }
            return;
        }

        if (actionTag.equalsIgnoreCase("[MESSAGE] "))
        {
            Utils.sendOnOwnerThread(player, parsedTask);
            if (target.isOnline() && target.getPlayer() != null)
            {
                Utils.sendOnOwnerThread(target.getPlayer(), parsedTask);
            }
            return;
        }

        if (actionTag.equalsIgnoreCase("[MESSAGEPLAYER] "))
        {
            Utils.sendOnOwnerThread(player, parsedTask);
            return;
        }

        if (actionTag.equalsIgnoreCase("[MESSAGETARGET] "))
        {
            if (target.isOnline() && target.getPlayer() != null)
            {
                Utils.sendOnOwnerThread(target.getPlayer(), parsedTask);
            }
            return;
        }

        if (actionTag.equalsIgnoreCase("[OPENGUIMENU] "))
        {
            String menuKey = stripColors(parsedTask).trim();
            CustomGUIManager guiManager = PlayerProfiles.getInstance().getCustomGUIManager();
            CustomGUI targetGui = guiManager.getByName(menuKey);
            if (targetGui == null)
            {
                CanvasLogger.info("&c" + player.getName() + " attempted to open unknown GUI: " + menuKey);
                return;
            }
            if (target.isOnline() && target.getPlayer() != null)
            {
                PlayerProfiles.getInstance().getInventoryManager().openOnlineInventory(targetGui, player, target.getPlayer(), forced);
            }
            else
            {
                PlayerProfiles.getInstance().getInventoryManager().openInventory(targetGui, player, target, forced);
            }
            return;
        }

        if (actionTag.equalsIgnoreCase("[BEDROCKMENU] "))
        {
            if (!FloodgateHook.isFormApiAvailable())
            {
                return;
            }
            String menuKey = stripColors(parsedTask).trim();
            BedrockMenu menu = PlayerProfiles.getInstance().getBedrockMenuManager().getMenu(menuKey);
            if (menu == null)
            {
                CanvasLogger.info("&c" + player.getName() + " attempted to open unknown Bedrock menu: " + menuKey);
                return;
            }
            BedrockFormRenderer.openConfiguredForm(player, menu, target, forced, null);
            return;
        }

        if (actionTag.equalsIgnoreCase("[BEDROCKFORM] "))
        {
            if (FloodgateHook.isFormApiAvailable())
            {
                BedrockFormRenderer.openBuiltInForm(player, stripColors(parsedTask).trim(), target, forced);
            }
            return;
        }

        if (actionTag.equalsIgnoreCase("[ZMENU] ") || actionTag.equalsIgnoreCase("[ZM] "))
        {
            Utils.runOnEntityThread(player, () ->
            {
                if (player.isOnline())
                {
                    player.closeInventory();
                }
            });
            String plainTask = stripColors(parsedTask).trim();
            String commandLine = plainTask.startsWith("zmenu open ") || plainTask.startsWith("zm open ")
                    ? plainTask
                    : "zmenu open " + plainTask;
            String normalizedCommand = ensureZMenuPlayerScope(commandLine, player.getName());
            String finalCommand = normalizedCommand.startsWith("/") ? normalizedCommand.substring(1) : normalizedCommand;
            if (!DependencyManager.ZMENU)
            {
                handleMissingZMenuFallback(player, target, forced, extractZMenuTargetName(finalCommand));
                return;
            }
            Utils.runOnGlobalThreadLater(1L, () -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), finalCommand));
            return;
        }

        if (actionTag.equalsIgnoreCase("[WEBHOOK] "))
        {
            dispatchWebhookAction(stripColors(parsedTask).trim(), player, target);
            return;
        }

        if (actionTag.equalsIgnoreCase("[CLOSE]"))
        {
            Utils.runOnEntityThread(player, () ->
            {
                if (player.isOnline())
                {
                    player.closeInventory();
                }
            });
        }
    }

    public static String ensureZMenuPlayerScope(String commandLine, String playerName) {
        if (commandLine == null || commandLine.isEmpty()) return "";
        if (playerName == null || playerName.isEmpty()) return commandLine;

        String trimmedText = commandLine.trim();
        String prefixSymbol = trimmedText.startsWith("/") ? "/" : "";
        String bodyText = trimmedText.startsWith("/") ? trimmedText.substring(1).trim() : trimmedText;

        String[] commandTokens = bodyText.split("\\s+");
        if (commandTokens.length >= 3 && (commandTokens[0].equalsIgnoreCase("zmenu") || commandTokens[0].equalsIgnoreCase("zm")) && commandTokens[1].equalsIgnoreCase("open")) {
            String inventoryTitle = commandTokens[2];
            String resolvedPlayer = playerName;
            String forceBoolean = "false";
            int argumentStartIndex = 3;

            if (commandTokens.length > 3) {
                String candidatePlayer = commandTokens[3];
                boolean isArgument = candidatePlayer.contains(":") || candidatePlayer.startsWith("-");
                boolean isBoolean = candidatePlayer.equalsIgnoreCase("true") || candidatePlayer.equalsIgnoreCase("false");

                if (!isArgument && !isBoolean) {
                    resolvedPlayer = candidatePlayer;
                    argumentStartIndex = 4;
                }
            }

            if (commandTokens.length > argumentStartIndex) {
                String candidateBoolean = commandTokens[argumentStartIndex];
                if (candidateBoolean.equalsIgnoreCase("true") || candidateBoolean.equalsIgnoreCase("false")) {
                    forceBoolean = candidateBoolean.toLowerCase(Locale.ROOT);
                    argumentStartIndex++;
                }
            }

            String remainingArgs = "";
            if (commandTokens.length > argumentStartIndex) {
                remainingArgs = " " + String.join(" ", Arrays.copyOfRange(commandTokens, argumentStartIndex, commandTokens.length));
            }

            return prefixSymbol + commandTokens[0] + " open " + inventoryTitle + " " + resolvedPlayer + " " + forceBoolean + remainingArgs;
        }
        return commandLine;
    }

    @Nullable
    public static String resolvePlatformCommand(String command, boolean isBedrockViewer)
    {
        if (command == null || command.isBlank())
        {
            return null;
        }
        String trimmed = command.trim();
        if (trimmed.regionMatches(true, 0, "[JAVA] ", 0, 7))
        {
            return isBedrockViewer ? null : trimmed.substring(7).trim();
        }
        if (trimmed.regionMatches(true, 0, "[BEDROCK] ", 0, 10))
        {
            return isBedrockViewer ? trimmed.substring(10).trim() : null;
        }
        return command;
    }

    public static boolean isZMenuCommand(String commandLine)
    {
        if (commandLine == null || commandLine.isBlank())
        {
            return false;
        }
        String body = commandLine.trim();
        if (body.startsWith("/"))
        {
            body = body.substring(1).trim();
        }
        String[] tokens = body.split("\\s+");
        return tokens.length >= 1 && (tokens[0].equalsIgnoreCase("zmenu") || tokens[0].equalsIgnoreCase("zm"));
    }

    @Nullable
    private static String extractZMenuTargetName(String commandLine)
    {
        String body = commandLine == null ? "" : commandLine.trim();
        if (body.startsWith("/"))
        {
            body = body.substring(1).trim();
        }
        String[] tokens = body.split("\\s+");
        if (tokens.length >= 3 && tokens[1].equalsIgnoreCase("open"))
        {
            return tokens[2];
        }
        return null;
    }

    public static String[] parseWebhookAction(String rawArguments)
    {
        if (rawArguments == null || rawArguments.isBlank())
        {
            return new String[]{"", ""};
        }
        String trimmed = rawArguments.trim();
        int spaceIndex = trimmed.indexOf(' ');
        if (spaceIndex < 0)
        {
            return new String[]{trimmed, ""};
        }
        return new String[]{trimmed.substring(0, spaceIndex).trim(), trimmed.substring(spaceIndex + 1).trim()};
    }

    private static void dispatchWebhookAction(String rawArguments, Player player, ProfileTarget target)
    {
        PlayerProfiles plugin = PlayerProfiles.getInstance();
        if (plugin == null)
        {
            return;
        }
        String[] parsed = parseWebhookAction(rawArguments);
        String presetName = parsed[0];
        String actionArgs = parsed[1];
        if (presetName.isEmpty())
        {
            return;
        }
        WebhookConfig webhook = plugin.getWebhookManager().getByName(presetName);
        if (webhook == null)
        {
            CanvasLogger.warning("[Webhooks] Unknown webhook preset '" + presetName + "' triggered by " + player.getName());
            return;
        }
        java.util.Map<String, String> tokens = new java.util.HashMap<>();
        tokens.put("player", player.getName());
        tokens.put("target", target.getName());
        tokens.put("player_uuid", player.getUniqueId().toString());
        tokens.put("target_uuid", target.getUniqueId().toString());
        tokens.put("target_world", target.getWorldName());
        tokens.put("target_health", String.valueOf(target.getHealth()));
        tokens.put("target_level", String.valueOf(target.getLevel()));
        tokens.put("target_status", target.isProfileLocked() ? "Locked" : "Unlocked");
        tokens.put("args", actionArgs);
        tokens.put("reason", actionArgs);
        String fallbackUrl = "reports".equalsIgnoreCase(webhook.name()) ? ConfigValue.REPORT_WEBHOOK_URL : null;
        DiscordWebhookService.dispatch(webhook, fallbackUrl, tokens);
    }

    private static void handleMissingZMenuFallback(Player player, ProfileTarget target, boolean forced, @Nullable String menuName)
    {
        PlayerProfiles plugin = PlayerProfiles.getInstance();
        if (ConfigValue.ZMENU_FALLBACK_ON_DENY && plugin != null && menuName != null && !menuName.isBlank())
        {
            CustomGUIManager guiManager = plugin.getCustomGUIManager();
            CustomGUI fallbackGui = guiManager.getByName(menuName.endsWith(".yml") ? menuName : menuName + ".yml");
            if (fallbackGui == null)
            {
                fallbackGui = guiManager.getByName(menuName);
            }
            if (fallbackGui != null)
            {
                if (target.isOnline() && target.getPlayer() != null)
                {
                    plugin.getInventoryManager().openOnlineInventory(fallbackGui, player, target.getPlayer(), forced);
                }
                else
                {
                    plugin.getInventoryManager().openInventory(fallbackGui, player, target, forced);
                }
                return;
            }
        }
        Utils.sendOnOwnerThread(player, ConfigValue.ZMENU_DENY_MESSAGE.replace("{prefix}", ConfigValue.PREFIX));
    }

    private static String stripColors(String input) {
        if (input == null || input.isEmpty()) return "";
        return COLOR_STRIP_PATTERN.matcher(input).replaceAll("");
    }
}
