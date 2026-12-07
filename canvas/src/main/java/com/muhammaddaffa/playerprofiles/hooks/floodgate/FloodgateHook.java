package com.muhammaddaffa.playerprofiles.hooks.floodgate;

import org.bukkit.Bukkit;

import java.lang.reflect.Method;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public class FloodgateHook {

    private static Boolean enabled = null;
    private static Boolean formApiAvailable = null;
    private static Object floodgateApiInstance = null;
    private static Method isFloodgatePlayerMethod = null;
    private static Method isFloodgateIdMethod = null;
    private static Method getPlayerPrefixMethod = null;
    private static Method getUuidForMethod = null;

    public static boolean isEnabled() {
        if (enabled == null) {
            init();
        }
        return enabled;
    }

    public static boolean isFormApiAvailable() {
        if (!isEnabled()) {
            return false;
        }
        if (formApiAvailable == null) {
            try {
                Class.forName("org.geysermc.cumulus.form.Form");
                Class.forName("org.geysermc.floodgate.api.FloodgateApi");
                formApiAvailable = true;
            } catch (Throwable ignored) {
                formApiAvailable = false;
            }
        }
        return formApiAvailable;
    }

    private static synchronized void init() {
        if (enabled != null) return;
        try {
            if (Bukkit.getPluginManager() != null && Bukkit.getPluginManager().isPluginEnabled("floodgate")) {
                Class<?> apiClass = Class.forName("org.geysermc.floodgate.api.FloodgateApi");
                Method getInstance = apiClass.getMethod("getInstance");
                floodgateApiInstance = getInstance.invoke(null);
                if (floodgateApiInstance != null) {
                    try { isFloodgatePlayerMethod = apiClass.getMethod("isFloodgatePlayer", UUID.class); } catch (Exception ignored) {}
                    try { isFloodgateIdMethod = apiClass.getMethod("isFloodgateId", UUID.class); } catch (Exception ignored) {}
                    try { getPlayerPrefixMethod = apiClass.getMethod("getPlayerPrefix"); } catch (Exception ignored) {}
                    try { getUuidForMethod = apiClass.getMethod("getUuidFor", String.class); } catch (Exception ignored) {}
                    enabled = true;
                    return;
                }
            }
        } catch (Throwable ignored) {}
        enabled = false;
    }

    public static boolean isBedrockPlayer(UUID uuid) {
        if (uuid == null) return false;
        if (uuid.getMostSignificantBits() == 0L) return true;
        if (isEnabled() && floodgateApiInstance != null) {
            try {
                if (isFloodgatePlayerMethod != null) {
                    return (boolean) isFloodgatePlayerMethod.invoke(floodgateApiInstance, uuid);
                }
                if (isFloodgateIdMethod != null) {
                    return (boolean) isFloodgateIdMethod.invoke(floodgateApiInstance, uuid);
                }
            } catch (Exception ignored) {}
        }
        return false;
    }

    public static String getPrefix() {
        if (isEnabled() && floodgateApiInstance != null && getPlayerPrefixMethod != null) {
            try {
                String prefix = (String) getPlayerPrefixMethod.invoke(floodgateApiInstance);
                if (prefix != null && !prefix.isEmpty()) return prefix;
            } catch (Exception ignored) {}
        }
        return ".";
    }

    public static UUID getUuidFor(String username) {
        if (username == null || username.isBlank()) return null;
        if (isEnabled() && floodgateApiInstance != null && getUuidForMethod != null) {
            try {
                Object queryResponse = getUuidForMethod.invoke(floodgateApiInstance, username);
                if (queryResponse instanceof CompletableFuture<?> future) {
                    Object resolvedUuid = future.get(500, TimeUnit.MILLISECONDS);
                    if (resolvedUuid instanceof UUID bedrockId) return bedrockId;
                }
            } catch (Exception ignored) {}
        }
        return null;
    }
}
