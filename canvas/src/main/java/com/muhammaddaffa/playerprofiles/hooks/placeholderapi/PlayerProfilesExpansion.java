package com.muhammaddaffa.playerprofiles.hooks.placeholderapi;

import com.muhammaddaffa.playerprofiles.PlayerProfiles;
import com.muhammaddaffa.playerprofiles.inventory.ProfileTarget;
import com.muhammaddaffa.playerprofiles.manager.combat.CombatManager;
import com.muhammaddaffa.playerprofiles.utils.PlayerDataLoader;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Locale;

public class PlayerProfilesExpansion extends PlaceholderExpansion {

    private final PlayerProfiles plugin;
    private final String identifier;

    public PlayerProfilesExpansion(PlayerProfiles plugin, String identifier) {
        this.plugin = plugin;
        this.identifier = identifier;
    }

    @Override
    public @NotNull String getIdentifier() {
        return identifier;
    }

    @Override
    public @NotNull String getAuthor() {
        return "MinedKibbles21";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        String lower = params.toLowerCase(Locale.ROOT);
        if (lower.equals("locked")) {
            if (player == null) return "false";
            return String.valueOf(plugin.getProfileManager().isProfileLocked(player.getUniqueId()));
        }
        if (lower.equals("is_locked")) {
            if (player == null) return "no";
            return plugin.getProfileManager().isProfileLocked(player.getUniqueId()) ? "yes" : "no";
        }
        if (lower.equals("status")) {
            if (player == null) return "&aUnlocked";
            return plugin.getProfileManager().isProfileLocked(player.getUniqueId()) ? "&cLocked" : "&aUnlocked";
        }
        if (lower.equals("status_plain")) {
            if (player == null) return "Unlocked";
            return plugin.getProfileManager().isProfileLocked(player.getUniqueId()) ? "Locked" : "Unlocked";
        }
        if (lower.equals("symbol") || lower.equals("lock_symbol")) {
            if (player == null) return "🔓";
            return plugin.getProfileManager().isProfileLocked(player.getUniqueId()) ? "🔒" : "🔓";
        }
        if (lower.equals("in_combat")) {
            if (player instanceof Player onlinePlayer) {
                return CombatManager.isInCombat(onlinePlayer) ? "true" : "false";
            }
            return "false";
        }
        if (lower.equals("combat_time")) {
            if (player instanceof Player onlinePlayer) {
                return String.valueOf(CombatManager.getRemainingSeconds(onlinePlayer));
            }
            return "0";
        }
        if (lower.startsWith("locked_")) {
            OfflinePlayer target = resolveTarget(params.substring("locked_".length()));
            if (target != null) {
                return String.valueOf(plugin.getProfileManager().isProfileLocked(target.getUniqueId()));
            }
        }
        if (lower.startsWith("is_locked_")) {
            OfflinePlayer target = resolveTarget(params.substring("is_locked_".length()));
            if (target != null) {
                return plugin.getProfileManager().isProfileLocked(target.getUniqueId()) ? "yes" : "no";
            }
        }
        if (lower.startsWith("status_plain_")) {
            OfflinePlayer target = resolveTarget(params.substring("status_plain_".length()));
            if (target != null) {
                return plugin.getProfileManager().isProfileLocked(target.getUniqueId()) ? "Locked" : "Unlocked";
            }
        }
        if (lower.startsWith("status_")) {
            OfflinePlayer target = resolveTarget(params.substring("status_".length()));
            if (target != null) {
                return plugin.getProfileManager().isProfileLocked(target.getUniqueId()) ? "&cLocked" : "&aUnlocked";
            }
        }
        if (lower.startsWith("lock_symbol_")) {
            OfflinePlayer target = resolveTarget(params.substring("lock_symbol_".length()));
            if (target != null) {
                return plugin.getProfileManager().isProfileLocked(target.getUniqueId()) ? "🔒" : "🔓";
            }
        }
        if (lower.startsWith("symbol_")) {
            OfflinePlayer target = resolveTarget(params.substring("symbol_".length()));
            if (target != null) {
                return plugin.getProfileManager().isProfileLocked(target.getUniqueId()) ? "🔒" : "🔓";
            }
        }
        if (lower.startsWith("can_view_")) {
            OfflinePlayer target = resolveTarget(params.substring("can_view_".length()));
            if (target != null && player instanceof Player onlineViewer) {
                return String.valueOf(plugin.getInventoryManager().canView(onlineViewer, ProfileTarget.of(target)));
            }
            return "false";
        }
        return null;
    }

    private OfflinePlayer resolveTarget(String targetName) {
        Player online = Bukkit.getPlayerExact(targetName);
        if (online != null) return online;
        return PlayerDataLoader.resolveOfflinePlayer(targetName);
    }
}
