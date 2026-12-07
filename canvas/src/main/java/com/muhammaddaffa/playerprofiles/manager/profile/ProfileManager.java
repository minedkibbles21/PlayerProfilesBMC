package com.muhammaddaffa.playerprofiles.manager.profile;

import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.utils.CanvasLogger;
import com.muhammaddaffa.playerprofiles.utils.PluginConfig;
import com.muhammaddaffa.playerprofiles.utils.Utils;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class ProfileManager {

    private static final String PROFILE_KEY = "data";
    private final Map<String, Profile> profileMap = new ConcurrentHashMap<>();
    private final Object saveLock = new Object();
    private volatile boolean loaded;

    public Profile getOrCreate(Player player) {
        return getOrCreate(player.getUniqueId());
    }

    public Profile getOrCreate(UUID uuid) {
        return getOrCreate(uuid.toString());
    }

    public Profile getOrCreate(String uuid) {
        return profileMap.computeIfAbsent(uuid, key -> new Profile(key, false, this::saveProfileData));
    }

    public boolean isProfileLocked(Player player) {
        return getOrCreate(player).isLocked();
    }

    public boolean isProfileLocked(UUID uuid) {
        return getOrCreate(uuid).isLocked();
    }

    public void lockProfile(Player player) {
        getOrCreate(player).setLocked(true);
    }

    public void unlockProfile(Player player) {
        getOrCreate(player).setLocked(false);
    }

    public void loadProfileData()
    {
        synchronized (saveLock)
        {
            this.loaded = false;
            PluginConfig dataStore = PlayerProfiles.DATA_DEFAULT;
            if (dataStore == null)
            {
                return;
            }
            YamlConfiguration config = new YamlConfiguration();
            try
            {
                if (dataStore.getFile() != null && dataStore.getFile().exists())
                {
                    config.load(dataStore.getFile());
                }
                if (config.contains(PROFILE_KEY) && !config.isConfigurationSection(PROFILE_KEY))
                {
                    throw new IllegalArgumentException("Invalid profile section");
                }
                Map<String, Profile> restored = new HashMap<>();
                if (config.isConfigurationSection(PROFILE_KEY))
                {
                    for (String uuid : config.getConfigurationSection(PROFILE_KEY).getKeys(false))
                    {
                        if (!config.isBoolean(PROFILE_KEY + "." + uuid))
                        {
                            throw new IllegalArgumentException("Invalid lock state");
                        }
                        restored.put(uuid, new Profile(uuid, config.getBoolean(PROFILE_KEY + "." + uuid), this::saveProfileData));
                    }
                }
                dataStore.getConfig().loadFromString(config.saveToString());
                profileMap.clear();
                profileMap.putAll(restored);
                this.loaded = true;
            }
            catch (Exception ex)
            {
                throw new IllegalStateException("Cannot load file; the original file has been preserved.");
            }
        }
    }

    public void saveProfileData()
    {
        PluginConfig dataStore = PlayerProfiles.DATA_DEFAULT;
        if (!this.loaded || dataStore == null)
        {
            return;
        }
        String serializedYaml;
        Map<String, Object> previous;
        Path file;
        synchronized (saveLock)
        {
            FileConfiguration config = dataStore.getConfig();
            previous = config.isConfigurationSection(PROFILE_KEY)
                    ? new HashMap<>(config.getConfigurationSection(PROFILE_KEY).getValues(false)) : null;
            for (Profile profile : profileMap.values())
            {
                config.set(PROFILE_KEY + "." + profile.getUUID(), profile.isLocked());
            }
            serializedYaml = config.saveToString();
            file = dataStore.getFile() != null ? dataStore.getFile().toPath() : null;
        }
        if (file == null)
        {
            return;
        }
        PlayerProfiles pluginInstance = PlayerProfiles.getInstance();
        if (Bukkit.getServer() != null && pluginInstance != null && pluginInstance.isEnabled())
        {
            Utils.runAsync(() ->
            {
                synchronized (saveLock)
                {
                    try
                    {
                        atomicWriteFile(file, serializedYaml);
                    }
                    catch (IOException ex)
                    {
                        CanvasLogger.severe("Unable to save profile locks asynchronously (" + ex.getClass().getSimpleName() + ").");
                    }
                }
            });
            return;
        }
        synchronized (saveLock)
        {
            try
            {
                atomicWriteFile(file, serializedYaml);
            }
            catch (IOException ex)
            {
                FileConfiguration config = dataStore.getConfig();
                config.set(PROFILE_KEY, null);
                if (previous != null)
                {
                    config.createSection(PROFILE_KEY, previous);
                }
                throw new IllegalStateException("Unable to save profile locks; state was not changed.");
            }
        }
    }

    private void atomicWriteFile(Path targetFile, String content) throws IOException {
        Path stagingFile = Files.createTempFile(targetFile.toAbsolutePath().getParent(), ".profiles-", ".part");
        try {
            if (stagingFile != null) {
                Files.writeString(stagingFile, content, StandardCharsets.UTF_8);
                try {
                    if (Files.exists(stagingFile)) {
                        Files.move(stagingFile, targetFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                    }
                } catch (AtomicMoveNotSupportedException ex) {
                    Files.move(stagingFile, targetFile, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        } finally {
            try {
                if (stagingFile != null) {
                    Files.deleteIfExists(stagingFile);
                }
            } catch (IOException ignored) { }
        }
    }
}
