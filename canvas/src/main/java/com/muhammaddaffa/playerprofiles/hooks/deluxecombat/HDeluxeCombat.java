package com.muhammaddaffa.playerprofiles.hooks.deluxecombat;

import com.muhammaddaffa.playerprofiles.manager.DependencyManager;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class HDeluxeCombat {

    public static boolean isInCombat(Player player) {
        return Bukkit.getPluginManager().isPluginEnabled("DeluxeCombat")
                && DependencyManager.getDeluxeAPI() != null
                && DependencyManager.getDeluxeAPI().isInCombat(player);
    }
}
