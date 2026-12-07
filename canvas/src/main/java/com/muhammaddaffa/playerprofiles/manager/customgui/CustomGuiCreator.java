package com.muhammaddaffa.playerprofiles.manager.customgui;

import com.muhammaddaffa.playerprofiles.ConfigValue;
import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.utils.CanvasLogger;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.StandardOpenOption;

public class CustomGuiCreator {

    private final PlayerProfiles plugin;

    public CustomGuiCreator(PlayerProfiles plugin) {
        this.plugin = plugin;
    }

    public void createCustomGui() {
        FileConfiguration config = PlayerProfiles.GUI_CREATOR.getConfig();
        if (!config.isConfigurationSection("menu")) return;
        File directory = new File(plugin.getDataFolder(), "custom-gui");
        if (!directory.isDirectory() && !directory.mkdirs()) {
            CanvasLogger.severe("Cannot create the custom-gui directory.");
            return;
        }
        for (String section : config.getConfigurationSection("menu").getKeys(false)) {
            String name = config.getString("menu." + section + ".fileName");
            if (name == null || !name.endsWith(".yml") || name.contains("/") || name.contains("\\") || name.equals(".yml")) {
                CanvasLogger.severe("Custom GUI file names must be plain .yml file names.");
                continue;
            }
            File file = new File(directory, name);
            try {
                if (!file.getCanonicalFile().getParentFile().equals(directory.getCanonicalFile())) {
                    CanvasLogger.severe("Custom GUI file must remain inside the custom-gui directory.");
                    continue;
                }
                if (Files.exists(file.toPath(), LinkOption.NOFOLLOW_LINKS)) continue;
                Files.writeString(file.toPath(), ConfigValue.template(), StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
                CanvasLogger.info("Created a custom GUI.");
            } catch (IOException ex) {
                CanvasLogger.severe("Failed to create a custom GUI (" + ex.getClass().getSimpleName() + ").");
            }
        }
    }
}
