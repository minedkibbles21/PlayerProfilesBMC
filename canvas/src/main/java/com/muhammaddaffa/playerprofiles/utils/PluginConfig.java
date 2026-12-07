package com.muhammaddaffa.playerprofiles.utils;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class PluginConfig {

    private static final List<PluginConfig> REGISTERED = new CopyOnWriteArrayList<>();

    private final JavaPlugin plugin;
    private final String resourcePath;
    private final boolean updateDefaults;
    private final File file;
    private FileConfiguration config;

    public PluginConfig(JavaPlugin plugin, String resourcePath, boolean updateDefaults) {
        this.plugin = plugin;
        this.resourcePath = resourcePath;
        this.updateDefaults = updateDefaults;
        this.file = new File(plugin.getDataFolder(), resourcePath);
        ensureFileExists();
        reload();
        REGISTERED.add(this);
    }

    private void ensureFileExists() {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }
        if (file.exists()) {
            return;
        }
        if (plugin.getResource(resourcePath) != null) {
            plugin.saveResource(resourcePath, false);
        } else {
            try {
                file.createNewFile();
            } catch (IOException ex) {
                CanvasLogger.severe("Failed to create config file " + resourcePath + ": " + ex.getMessage());
            }
        }
    }

    public void reload() {
        ensureFileExists();
        YamlConfiguration loaded = YamlConfiguration.loadConfiguration(file);
        if (updateDefaults) {
            try (InputStream stream = plugin.getResource(resourcePath)) {
                if (stream != null) {
                    YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                            new InputStreamReader(stream, StandardCharsets.UTF_8));
                    boolean updated = false;
                    for (String key : defaults.getKeys(true)) {
                        if (!defaults.isConfigurationSection(key) && !loaded.contains(key)) {
                            loaded.set(key, defaults.get(key));
                            updated = true;
                        }
                    }
                    if (updated) {
                        loaded.save(file);
                    }
                }
            } catch (IOException ex) {
                CanvasLogger.warning("Failed updating defaults for " + resourcePath + ": " + ex.getMessage());
            }
        }
        this.config = loaded;
    }

    public void saveConfig() {
        if (config == null) {
            return;
        }
        try {
            config.save(file);
        } catch (IOException ex) {
            CanvasLogger.severe("Failed saving config " + resourcePath + ": " + ex.getMessage());
        }
    }

    public FileConfiguration getConfig() {
        return config;
    }

    public File getFile() {
        return file;
    }

    public static void reloadAll() {
        for (PluginConfig entry : REGISTERED) {
            entry.reload();
        }
    }

    public static void clearRegistry() {
        REGISTERED.clear();
    }
}
