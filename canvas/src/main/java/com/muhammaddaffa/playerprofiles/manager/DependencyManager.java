package com.muhammaddaffa.playerprofiles.manager;

import com.muhammaddaffa.playerprofiles.utils.CanvasLogger;
import nl.marido.deluxecombat.api.DeluxeCombatAPI;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

public class DependencyManager {

    public static boolean PLACEHOLDER_API;
    public static boolean COMBAT_LOG_X;

    public static boolean DELUXE_COMBAT;
    private static DeluxeCombatAPI deluxeAPI;

    public static boolean WORLD_GUARD;
    public static boolean ZMENU;
    public static boolean FLOODGATE;

    public static void checkDependency() {
        PluginManager pm = Bukkit.getPluginManager();

        PLACEHOLDER_API = pm.isPluginEnabled("PlaceholderAPI");
        COMBAT_LOG_X = pm.isPluginEnabled("CombatLogX");
        DELUXE_COMBAT = pm.isPluginEnabled("DeluxeCombat");
        WORLD_GUARD = pm.isPluginEnabled("WorldGuard");
        ZMENU = pm.isPluginEnabled("zMenu");
        FLOODGATE = pm.isPluginEnabled("floodgate");

        deluxeAPI = DELUXE_COMBAT ? new DeluxeCombatAPI() : null;
        int worldGuardVersion = 0;
        if (WORLD_GUARD) {
            Plugin plugin = pm.getPlugin("WorldGuard");
            if (plugin != null && plugin.getPluginMeta().getVersion().startsWith("6")) {
                worldGuardVersion = 6;
            } else if (plugin != null && plugin.getPluginMeta().getVersion().startsWith("7")) {
                worldGuardVersion = 7;
            }
            if (worldGuardVersion != 0) {
                CanvasLogger.info("Found WorldGuard! Using WorldGuard API version " + worldGuardVersion);
            } else {
                WORLD_GUARD = false;
                CanvasLogger.severe("Unsupported WorldGuard API version; region integration is unavailable.");
            }
        }
    }

    public static DeluxeCombatAPI getDeluxeAPI() {
        return deluxeAPI;
    }
}
