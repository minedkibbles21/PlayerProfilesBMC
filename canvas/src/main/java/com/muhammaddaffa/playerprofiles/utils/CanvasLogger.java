package com.muhammaddaffa.playerprofiles.utils;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;

import java.util.logging.Logger;

public final class CanvasLogger {

    private static final Logger FALLBACK_LOGGER = Logger.getLogger("BMCPlayerProfiles");

    private CanvasLogger() {
    }

    public static void info(String message) {
        if (Bukkit.getServer() != null) {
            Component rendered = Utils.component(message);
            Bukkit.getConsoleSender().sendMessage(rendered);
            return;
        }
        FALLBACK_LOGGER.info(stripColors(message));
    }

    public static void warning(String message) {
        if (Bukkit.getServer() != null) {
            Bukkit.getConsoleSender().sendMessage(Utils.component("&e" + message));
            return;
        }
        FALLBACK_LOGGER.warning(stripColors(message));
    }

    public static void severe(String message) {
        if (Bukkit.getServer() != null) {
            Bukkit.getConsoleSender().sendMessage(Utils.component("&c" + message));
            return;
        }
        FALLBACK_LOGGER.severe(stripColors(message));
    }

    private static String stripColors(String input) {
        return input == null ? "" : input.replaceAll("(?i)[&§][0-9a-fk-orx]", "");
    }
}
