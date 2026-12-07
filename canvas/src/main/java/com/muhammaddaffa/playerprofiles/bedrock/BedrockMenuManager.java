package com.muhammaddaffa.playerprofiles.bedrock;

import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.utils.CanvasLogger;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class BedrockMenuManager {

    private final Map<String, BedrockMenu> menuMap = new ConcurrentHashMap<>();
    private final PlayerProfiles plugin;
    private volatile @Nullable BedrockMenu mainBedrockMenu;

    public BedrockMenuManager(PlayerProfiles plugin) {
        this.plugin = plugin;
    }

    public void loadMenus() {
        loadAll(menuMap);
    }

    public void reloadMenus() {
        Map<String, BedrockMenu> reloaded = new HashMap<>();
        loadAll(reloaded);
        menuMap.clear();
        menuMap.putAll(reloaded);
    }

    @Nullable
    public BedrockMenu getMenu(@Nullable String name) {
        if (name == null || name.isBlank()) {
            return null;
        }
        String clean = name.trim();
        if (clean.startsWith("bedrock_menus/")) {
            clean = clean.substring("bedrock_menus/".length());
        }
        if ("gui_bedrock.yml".equalsIgnoreCase(clean) && mainBedrockMenu != null) {
            return mainBedrockMenu;
        }
        BedrockMenu found = menuMap.get(clean.toLowerCase(Locale.ROOT));
        if (found == null && !clean.toLowerCase(Locale.ROOT).endsWith(".yml")) {
            found = menuMap.get((clean + ".yml").toLowerCase(Locale.ROOT));
        }
        return found;
    }

    @Nullable
    public BedrockMenu getMainBedrockMenu() {
        return mainBedrockMenu;
    }

    private void loadAll(Map<String, BedrockMenu> destination) {
        if (PlayerProfiles.GUI_BEDROCK != null && PlayerProfiles.GUI_BEDROCK.getConfig() != null) {
            try {
                this.mainBedrockMenu = BedrockMenu.parse("gui_bedrock.yml", PlayerProfiles.GUI_BEDROCK.getConfig());
                destination.put("gui_bedrock.yml", this.mainBedrockMenu);
            } catch (Exception ex) {
                CanvasLogger.severe("Cannot parse gui_bedrock.yml (" + ex.getClass().getSimpleName() + ").");
                this.mainBedrockMenu = null;
            }
        } else {
            this.mainBedrockMenu = null;
        }

        File directory = getBedrockMenusDirectory();
        if (!directory.isDirectory() && !directory.mkdirs()) {
            CanvasLogger.severe("Cannot create the bedrock_menus directory.");
            return;
        }
        File[] files = directory.listFiles();
        if (files == null) {
            CanvasLogger.severe("Cannot read the bedrock_menus directory.");
            return;
        }
        if (files.length == 0) {
            plugin.saveResource("bedrock_menus/punish-bedrock.yml", false);
            files = directory.listFiles();
            if (files == null) {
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
                BedrockMenu parsed = BedrockMenu.parse(file.getName(), yaml);
                destination.put(file.getName().toLowerCase(Locale.ROOT), parsed);
            } catch (Exception ex) {
                CanvasLogger.severe("Skipping invalid bedrock menu " + file.getName() + " (" + ex.getClass().getSimpleName() + ").");
            }
        }
    }

    private File getBedrockMenusDirectory() {
        return new File(plugin.getDataFolder(), "bedrock_menus");
    }
}
