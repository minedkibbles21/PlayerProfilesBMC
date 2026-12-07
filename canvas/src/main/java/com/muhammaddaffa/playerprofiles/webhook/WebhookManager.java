package com.muhammaddaffa.playerprofiles.webhook;

import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.utils.CanvasLogger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class WebhookManager {

    private final Map<String, WebhookConfig> webhookMap = new ConcurrentHashMap<>();
    private final PlayerProfiles plugin;

    public WebhookManager(PlayerProfiles plugin) {
        this.plugin = plugin;
    }

    public void loadWebhooks() {
        loadIntoMap(webhookMap);
    }

    public void reloadWebhooks() {
        Map<String, WebhookConfig> reloaded = new HashMap<>();
        loadIntoMap(reloaded);
        webhookMap.clear();
        webhookMap.putAll(reloaded);
    }

    @Nullable
    public WebhookConfig getByName(@Nullable String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String key = normalizeName(name);
        return webhookMap.get(key);
    }

    public List<String> getNames() {
        return new ArrayList<>(webhookMap.keySet());
    }

    public static String normalizeName(String rawName) {
        String clean = rawName.trim().toLowerCase(Locale.ROOT);
        if (clean.endsWith(".yml")) {
            clean = clean.substring(0, clean.length() - 4);
        }
        return clean;
    }

    private void loadIntoMap(Map<String, WebhookConfig> destination) {
        File directory = getWebhooksDirectory();
        if (!directory.isDirectory() && !directory.mkdirs()) {
            CanvasLogger.severe("Cannot create the webhooks directory.");
            return;
        }
        File[] files = directory.listFiles();
        if (files == null) {
            CanvasLogger.severe("Cannot read the webhooks directory.");
            return;
        }
        if (files.length == 0) {
            plugin.saveResource("webhooks/reports.yml", false);
            plugin.saveResource("webhooks/punishments.yml", false);
            files = directory.listFiles();
            if (files == null) {
                CanvasLogger.severe("Cannot read the webhooks directory.");
                return;
            }
        }
        for (File file : files) {
            if (!file.isFile() || !file.getName().toLowerCase(Locale.ROOT).endsWith(".yml")) {
                continue;
            }
            try {
                YamlConfiguration yaml = new YamlConfiguration();
                yaml.load(file);
                String presetName = normalizeName(file.getName());
                destination.put(presetName, WebhookConfig.parse(presetName, yaml));
            } catch (Exception ex) {
                CanvasLogger.severe("Skipping invalid webhook file " + file.getName() + " (" + ex.getClass().getSimpleName() + ").");
            }
        }
    }

    private File getWebhooksDirectory() {
        return new File(plugin.getDataFolder(), "webhooks");
    }
}
