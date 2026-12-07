package com.muhammaddaffa.playerprofiles;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.List;

public class ConfigValue {

    public static String PREFIX;

    // Auto Refresh
    public static boolean AUTO_REFRESH_ENABLED;
    public static int AUTO_REFRESH_TICK;

    // Distance Check
    public static boolean DISTANCE_CHECK_ENABLED;
    public static double MAXIMUM_DISTANCE;
    public static String DISTANCE_TOO_FAR;

    // Options
    public static boolean DISABLE_NPC_PROFILE;
    public static boolean MUST_SHIFT_CLICK;
    public static boolean DISABLE_IN_COMBAT_ENABLED;
    public static int DISABLE_IN_COMBAT_DURATION;
    public static boolean DISABLE_IN_COMBAT_PVP;
    public static boolean DISABLE_IN_COMBAT_PVE;
    public static boolean DISABLE_IN_COMBAT_CLOSE_ON_DAMAGE;
    public static boolean DISABLE_IN_COMBAT_CHECK_TARGET;
    public static String DISABLE_IN_COMBAT_MESSAGE;
    public static String DISABLE_IN_COMBAT_TARGET_MESSAGE;

    // zMenu
    public static boolean ZMENU_ENABLED;
    public static boolean ZMENU_FALLBACK_ON_DENY;
    public static String ZMENU_DENY_MESSAGE;
    public static boolean ZMENU_JAVA_ENABLED;
    public static String ZMENU_JAVA_PROFILE_MENU;
    public static String ZMENU_JAVA_COMMAND;
    public static boolean ZMENU_BEDROCK_ENABLED;
    public static String ZMENU_BEDROCK_PROFILE_MENU;
    public static String ZMENU_BEDROCK_COMMAND;

    // Bedrock Forms (Floodgate + Cumulus)
    public static boolean BEDROCK_FORMS_ENABLED;
    public static String BEDROCK_EQUIPMENT_MODE;
    public static String BEDROCK_EQUIPMENT_PREVIEW_TITLE;
    public static boolean BEDROCK_EQUIPMENT_INCLUDE_SLOTS;

    // Proxy (Velocity)
    public static boolean PROXY_ENABLED;
    public static String PROXY_MODE;
    public static String PROXY_PLAYERDATA_PATH;
    public static String PROXY_SECRET_FILE;
    public static int PROXY_TIMEOUT_MILLIS;
    public static boolean PROXY_FALLBACK_LOCAL;

    // Reports & Discord Webhook
    public static String REPORT_WEBHOOK_URL;
    public static boolean REPORT_NOTIFY_STAFF;
    public static String REPORT_STAFF_PERMISSION;
    public static String WEBHOOK_PROFILE_LOCK;

    // Web GUI Editor
    public static String WEB_EDITOR_URL;
    public static String WEB_EDITOR_MESSAGE;

    // Disabled worlds
    public static List<String> DISABLED_WORLDS;
    public static String DISABLED_WORLD_MESSAGE;

    // Disabled regions
    public static List<String> DISABLED_REGIONS;
    public static String PLAYER_DISABLED_REGIONS;
    public static String TARGET_DISABLED_REGIONS;

    // Interact Cooldown
    public static boolean COOLDOWN_ENABLED;
    public static int COOLDOWN_TIME;
    public static String COOLDOWN_MESSAGE;

    // Messages
    public static String NO_PERMISSION;
    public static String RELOAD;
    public static String INVALID_PLAYER;
    public static String LOCKED_PROFILE;
    public static String LOCK_PROFILE;
    public static String LOCK_PROFILE_OTHERS;
    public static String UNLOCK_PROFILE;
    public static String UNLOCK_PROFILE_OTHERS;
    public static String INVALID_GUI_NAME;
    public static String LIST_GUI;

    // Messages List
    public static List<String> HELP_MESSAGES;

    public static void initialize() {
        FileConfiguration config = PlayerProfiles.CONFIG_DEFAULT.getConfig();
        PREFIX = config.getString("messages.prefix", "&8[&6Profile&8]");

        AUTO_REFRESH_ENABLED = config.getBoolean("autoRefresh.enabled");
        AUTO_REFRESH_TICK = Math.max(1, config.getInt("autoRefresh.refreshEvery", 20));

        DISTANCE_CHECK_ENABLED = config.getBoolean("distanceCheck.enabled");
        MAXIMUM_DISTANCE = config.getDouble("distanceCheck.distance", 30);
        if (!Double.isFinite(MAXIMUM_DISTANCE) || MAXIMUM_DISTANCE < 0) MAXIMUM_DISTANCE = 30;
        DISTANCE_TOO_FAR = config.getString("distanceCheck.tooFarMessage", "{prefix} &e{player} &cis too far from you!");

        DISABLE_NPC_PROFILE = config.getBoolean("options.disableNPC");
        MUST_SHIFT_CLICK = config.getBoolean("options.shiftClick");
        DISABLE_IN_COMBAT_ENABLED = config.getBoolean("options.disableInCombat.enabled", true);
        DISABLE_IN_COMBAT_DURATION = Math.max(0, config.getInt("options.disableInCombat.duration", 30));
        DISABLE_IN_COMBAT_PVP = config.getBoolean("options.disableInCombat.pvp", true);
        DISABLE_IN_COMBAT_PVE = config.getBoolean("options.disableInCombat.pve", false);
        DISABLE_IN_COMBAT_CLOSE_ON_DAMAGE = config.getBoolean("options.disableInCombat.closeMenuOnDamage", true);
        DISABLE_IN_COMBAT_CHECK_TARGET = config.getBoolean("options.disableInCombat.checkTarget", false);
        DISABLE_IN_COMBAT_MESSAGE = config.getString("options.disableInCombat.message", "{prefix} &cYou are not allowed to open profile while in combat!");
        DISABLE_IN_COMBAT_TARGET_MESSAGE = config.getString("options.disableInCombat.targetMessage", "{prefix} &cYou cannot view {player}'s profile while they are in combat!");

        ZMENU_ENABLED = config.getBoolean("zmenu.enabled", false);
        ZMENU_FALLBACK_ON_DENY = config.getBoolean("zmenu.fallbackOnDeny", true);
        ZMENU_DENY_MESSAGE = config.getString("zmenu.denyMessage", "{prefix} &cRequested menu is currently unavailable.");
        ZMENU_JAVA_ENABLED = config.getBoolean("zmenu.java.enabled", true);
        ZMENU_JAVA_PROFILE_MENU = config.getString("zmenu.java.profileMenu", config.getString("zmenu.profileMenu", "profile"));
        ZMENU_JAVA_COMMAND = config.getString("zmenu.java.command", "zmenu open {menu} {player} false target:{target}");
        ZMENU_BEDROCK_ENABLED = config.getBoolean("zmenu.bedrock.enabled", false);
        ZMENU_BEDROCK_PROFILE_MENU = config.getString("zmenu.bedrock.profileMenu", "profile_bedrock");
        ZMENU_BEDROCK_COMMAND = config.getString("zmenu.bedrock.command", "zmenu open {menu} {player} false target:{target}");

        BEDROCK_FORMS_ENABLED = config.getBoolean("bedrockForms.enabled", true);
        BEDROCK_EQUIPMENT_MODE = config.getString("bedrockForms.equipment.mode", "HYBRID");
        BEDROCK_EQUIPMENT_PREVIEW_TITLE = config.getString("bedrockForms.equipment.visualPreviewTitle", "&8{target}'s Equipment");
        BEDROCK_EQUIPMENT_INCLUDE_SLOTS = config.getBoolean("bedrockForms.equipment.includeExtraSlotItems", true);

        PROXY_ENABLED = config.getBoolean("proxy.enabled", false);
        PROXY_MODE = config.getString("proxy.mode", "AUTO");
        PROXY_PLAYERDATA_PATH = config.getString("proxy.playerdataPath", "../proxy/playerdata");
        PROXY_SECRET_FILE = config.getString("proxy.secretFile", "secret.pem");
        PROXY_TIMEOUT_MILLIS = Math.max(500, config.getInt("proxy.timeoutMillis", 2000));
        PROXY_FALLBACK_LOCAL = config.getBoolean("proxy.fallbackToLocalServer", true);

        REPORT_WEBHOOK_URL = config.getString("reports.webhookUrl", "");
        REPORT_NOTIFY_STAFF = config.getBoolean("reports.notifyStaffInGame", true);
        REPORT_STAFF_PERMISSION = config.getString("reports.staffPermission", "playerprofiles.staff");
        WEBHOOK_PROFILE_LOCK = config.getString("webhooks.profileLockWebhook", "");

        WEB_EDITOR_URL = config.getString("webEditor.url", "");
        WEB_EDITOR_MESSAGE = config.getString("webEditor.message",
                "{prefix} &7Open Menu Studio & Validator: &b&n{url}");

        DISABLED_WORLDS = config.getStringList("disabledWorlds.worlds");
        DISABLED_WORLD_MESSAGE = config.getString("disabledWorlds.message", "{prefix} &cYou are not allowed to open profile in this world!");

        DISABLED_REGIONS = config.getStringList("disabledRegions.regions");
        PLAYER_DISABLED_REGIONS = config.getString("disabledRegions.playerInDisabledRegionMessage", "{prefix} &cYou are not allowed to open profile in this region!");
        TARGET_DISABLED_REGIONS = config.getString("disabledRegions.targetInDisabledRegionMessage", "{prefix} &cThe target is in disabled region area!");

        COOLDOWN_ENABLED = config.getBoolean("cooldown.enabled");
        COOLDOWN_TIME = Math.max(0, config.getInt("cooldown.duration"));
        COOLDOWN_MESSAGE = config.getString("cooldown.message", "{prefix} &cPlease wait for another {time} second(s)!");

        NO_PERMISSION = config.getString("messages.noPermission", "{prefix} &cYou are lacking permission '{permission}'");
        RELOAD = config.getString("messages.reload", "{prefix} &aYou have reloaded the configuration!");
        INVALID_PLAYER = config.getString("messages.invalidPlayer", "{prefix} &cThe player '{player}' is not online!");
        LOCKED_PROFILE = config.getString("messages.targetProfileLocked", "{prefix} &cThe target profile is locked!");
        LOCK_PROFILE = config.getString("messages.lockProfile", "{prefix} &7You have &clocked &7your profile.");
        LOCK_PROFILE_OTHERS = config.getString("messages.lockProfileOthers", "{prefix} &7You have &clocked &7{player}'s profile.");
        UNLOCK_PROFILE = config.getString("messages.unlockProfile", "{prefix} &7You have &aunlocked &7your profile.");
        UNLOCK_PROFILE_OTHERS = config.getString("messages.unlockProfileOthers", "{prefix} &7You have &aunlocked &7{player}'s profile.");
        INVALID_GUI_NAME = config.getString("messages.invalidGUIName", "{prefix} &cThere is no GUI with name '{gui}' &7(See /bmcplayerprofile listgui)");
        LIST_GUI = config.getString("messages.listGUI", "{prefix} &7List GUI: &a{gui}");

        HELP_MESSAGES = config.getStringList("messages.help");
    }

    public static String template() {
        return """
            #############################################################
            #                                                           #
            #                   Player Profiles - Template GUI
            #                        DO NOT DELETE THIS GUI!
            #############################################################
            
            title: "Default Menu"
            size: 27
            
            fillItems:
              enabled: true
              material: BLACK_STAINED_GLASS_PANE
              name: "&f"
              lore: []
            
            items:
              1:
                material: head;{target}
                name: "&6{target}'s Information"
                slots: [ 12 ]
                glowing: false
                hideAttributes: false
                customModelData: 0
                onlyVisitor: false
                onlyOwner: false
                usePermission: false
                permission: "custom.permission"
                priority: 0
                lore:
                  - ""
                  - " * &7Profile Status: {target_status}"
                  - " * &7Health: &c{target_health}"
                  - " * &7Level: &6{target_level}"
                  - " * &7Experience: &6{target_exp}"
                  - " * &7World: &6{target_world}"
                  - ""
                  - "&bMore with PlaceholderAPI"
                  - " * &7Is Flying: &6%player_is_flying%"
                  - " * &7Is Sneaking: &6%player_is_sneaking%"
                  - " * &7Is Sprinting: &6%player_is_sprinting%"
                  - " * &7Is OP: &6%player_is_op%"
                  - " * &7Ping: &a%player_ping%ms"
                leftClickCommands: []
                rightClickCommands: []
              2:
                material: DIRT
                name: "&6Complement {target}!"
                slots: [ 14 ]
                glowing: false
                hideAttributes: true
                customModelData: 0
                onlyVisitor: false
                onlyOwner: false
                lore:
                  - "&7Complement {target}!"
                leftClickCommands:
                  - "[PLAYER] msg {target} i like your hair :)"
                  - "[MESSAGE] &8[&6Profile&8] &aYou have been complemented by &e{player}"
            """;
    }
}
