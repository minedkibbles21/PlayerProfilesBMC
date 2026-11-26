package com.muhammaddaffa.playerprofiles.utils;

import com.muhammaddaffa.mdlib.utils.Executor;
import com.muhammaddaffa.mdlib.utils.Logger;
import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.inventory.ProfileTarget;
import com.muhammaddaffa.playerprofiles.inventory.items.GUIItem;
import com.muhammaddaffa.playerprofiles.manager.customgui.CustomGUI;
import com.muhammaddaffa.playerprofiles.manager.customgui.CustomGUIManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

public class ClickManager {

    private static final Pattern TAG_SPLIT_PATTERN = Pattern.compile("(?<=\\[CONSOLE\\] |\\[PLAYER\\] |\\[SOUND\\] |\\[MESSAGE\\] |\\[MESSAGEPLAYER\\] |\\[MESSAGETARGET\\] |\\[OPENGUIMENU\\] |\\[ZMENU\\] |\\[ZM\\] |\\[CLOSE\\])");
    private static final Pattern COLOR_STRIP_PATTERN = Pattern.compile("(?i)&[0-9a-fk-or]|§[0-9a-fk-or]|<#[0-9a-fA-F]{6}>|\\{#[0-9a-fA-F]{6}\\}");

    public static void handleInventoryClick(GUIItem targetItem, Player player, Player target, InventoryClickEvent event) {
        handleInventoryClick(targetItem, player, ProfileTarget.of(target), event, false);
    }

    public static void handleInventoryClick(GUIItem targetItem, Player player, Player target, InventoryClickEvent event, boolean forced) {
        handleInventoryClick(targetItem, player, ProfileTarget.of(target), event, forced);
    }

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

    private static void handleTask(String command, Player player, ProfileTarget target, boolean forced) {
        String[] segments = TAG_SPLIT_PATTERN.split(command);
        String actionTag = segments[0];
        List<String> argumentTokens = new ArrayList<>(Arrays.asList(segments).subList(1, segments.length));
        String rawTask = segments.length > 1 ? String.join(" ", argumentTokens) : "";
        String parsedTask = Utils.tryParsePAPI(rawTask, player, target)
                .replace("{player}", player.getName())
                .replace("{target}", target.getName());

        if (actionTag.equalsIgnoreCase("[CONSOLE] "))
        {
            String plainCommand = stripColors(parsedTask).trim();
            String normalizedCommand = ensureZMenuPlayerScope(plainCommand, player.getName());
            String finalConsoleCommand = normalizedCommand.startsWith("/") ? normalizedCommand.substring(1) : normalizedCommand;
            Utils.runOnGlobalThread(() -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), finalConsoleCommand));
            return;
        }

        if (actionTag.equalsIgnoreCase("[PLAYER] ")) {
            String plainCommand = stripColors(parsedTask);
            player.performCommand(plainCommand);
            return;
        }

        if (actionTag.equalsIgnoreCase("[MESSAGE] "))
        {
            player.sendMessage(Utils.color(parsedTask));
            if (target.isOnline() && target.getPlayer() != null)
            {
                Utils.sendOnOwnerThread(target.getPlayer(), parsedTask);
            }
            return;
        }

        if (actionTag.equalsIgnoreCase("[MESSAGEPLAYER] ")) {
            player.sendMessage(Utils.color(parsedTask));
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
                Logger.info("&c" + player.getName() + " attempted to open unknown GUI: " + menuKey);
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

        if (actionTag.equalsIgnoreCase("[ZMENU] ") || actionTag.equalsIgnoreCase("[ZM] "))
        {
            player.closeInventory();
            String plainTask = stripColors(parsedTask).trim();
            String commandLine = plainTask.startsWith("zmenu open ") || plainTask.startsWith("zm open ")
                    ? plainTask
                    : "zmenu open " + plainTask;
            String normalizedCommand = ensureZMenuPlayerScope(commandLine, player.getName());
            String finalCommand = normalizedCommand.startsWith("/") ? normalizedCommand.substring(1) : normalizedCommand;
            Executor.syncLater(1L, () -> Bukkit.dispatchCommand(Bukkit.getConsoleSender(), finalCommand));
            return;
        }

        if (actionTag.equalsIgnoreCase("[CLOSE]")) {
            player.closeInventory();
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
                    forceBoolean = candidateBoolean.toLowerCase(java.util.Locale.ROOT);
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

    private static String stripColors(String input) {
        if (input == null || input.isEmpty()) return "";
        return COLOR_STRIP_PATTERN.matcher(input).replaceAll("");
    }
}
